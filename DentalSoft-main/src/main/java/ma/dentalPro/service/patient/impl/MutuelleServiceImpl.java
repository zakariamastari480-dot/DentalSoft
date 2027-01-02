package ma.dentalPro.service.patient.impl;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import lombok.AllArgsConstructor;
import ma.dentalPro.domain.patient.Mutuelle;
import ma.dentalPro.dto.patient.mapper.PatientDtoMapper;
import ma.dentalPro.dto.patient.response.MutuelleDto;
import ma.dentalPro.repository.api.patient.MutuelleRepo;
import ma.dentalPro.service.patient.api.MutuelleService;
import ma.dentalPro.service.shared.exception.ServiceException;
import ma.dentalPro.service.shared.transaction.JdbcTransactionManager;

/** Règles métier du référentiel des mutuelles. */
@AllArgsConstructor
public class MutuelleServiceImpl implements MutuelleService {

    private static final BigDecimal CENT = BigDecimal.valueOf(100);

    private final MutuelleRepo mutuelleRepo;
    private final JdbcTransactionManager transactionManager;
    private final ma.dentalPro.service.shared.security.AccessControl accessControl;

    @Override public List<MutuelleDto> findAll() {
        return mutuelleRepo.findAll().stream().map(PatientDtoMapper::toMutuelle).toList();
    }

    @Override public MutuelleDto findById(Long id) {
        requireId(id);
        var mutuelle = mutuelleRepo.findById(id);
        if (mutuelle == null) throw new ServiceException("Mutuelle introuvable : " + id);
        return PatientDtoMapper.toMutuelle(mutuelle);
    }

    @Override public MutuelleDto save(MutuelleDto dto) {
        accessControl.requirePatientAccess();
        var mutuelle = normalize(dto);
        return transactionManager.execute(() -> {
            requireCodeLibre(mutuelle.getCode(), null);
            mutuelle.setIdMutuelle(null);
            return PatientDtoMapper.toMutuelle(mutuelleRepo.save(mutuelle));
        });
    }

    @Override public boolean update(MutuelleDto dto) {
        accessControl.requirePatientAccess();
        if (dto == null || dto.id() == null) {
            throw new ServiceException("La mutuelle et son identifiant sont obligatoires");
        }
        var mutuelle = normalize(dto);
        return transactionManager.execute(() -> {
            requireCodeLibre(mutuelle.getCode(), mutuelle.getIdMutuelle());
            return mutuelleRepo.update(mutuelle);
        });
    }

    @Override public boolean deleteById(Long id) {
        accessControl.requirePatientAccess();
        requireId(id);
        return transactionManager.execute(() -> {
            var nombre = mutuelleRepo.countPatients(id);
            if (nombre > 0) {
                throw new ServiceException("Suppression impossible : " + nombre
                        + " patient(s) sont rattachés à cette mutuelle.");
            }
            return mutuelleRepo.deleteById(id);
        });
    }

    @Override public Mutuelle resolve(Long id) {
        if (id == null) return null;
        requireId(id);
        var mutuelle = mutuelleRepo.findById(id);
        if (mutuelle == null) throw new ServiceException("Mutuelle introuvable : " + id);
        return mutuelle;
    }

    private Mutuelle normalize(MutuelleDto dto) {
        if (dto == null) throw new ServiceException("La mutuelle est obligatoire");
        var nom = dto.nom() == null ? "" : dto.nom().trim();
        var code = dto.code() == null ? "" : dto.code().trim().toUpperCase();
        if (nom.isEmpty()) throw new ServiceException("Le nom de la mutuelle est obligatoire");
        if (nom.length() > 150) throw new ServiceException("Le nom ne doit pas dépasser 150 caractères");
        if (code.isEmpty()) throw new ServiceException("Le code de la mutuelle est obligatoire");
        if (code.length() > 50) throw new ServiceException("Le code ne doit pas dépasser 50 caractères");
        var taux = dto.tauxCouverture();
        if (taux == null) throw new ServiceException("Le taux de couverture est obligatoire");
        if (taux.compareTo(BigDecimal.ZERO) < 0 || taux.compareTo(CENT) > 0) {
            throw new ServiceException("Le taux de couverture doit être compris entre 0 et 100");
        }
        return Mutuelle.builder()
                .idMutuelle(dto.id())
                .nom(nom)
                .code(code)
                .tauxCouverture(taux.setScale(2, RoundingMode.HALF_UP))
                .build();
    }

    private void requireCodeLibre(String code, Long idCourant) {
        var existante = mutuelleRepo.findByCode(code);
        if (existante != null && !existante.getIdMutuelle().equals(idCourant)) {
            throw new ServiceException("Le code « " + code + " » est déjà utilisé par une autre mutuelle");
        }
    }

    private void requireId(Long id) {
        if (id == null || id <= 0) throw new ServiceException("L'identifiant de la mutuelle est obligatoire");
    }
}
