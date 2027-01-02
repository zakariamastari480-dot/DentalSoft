package ma.dentalPro.service.patient.impl;

import java.util.List;
import lombok.AllArgsConstructor;
import ma.dentalPro.domain.enums.TypeActionPatient;
import ma.dentalPro.domain.enums.TypeAntecedent;
import ma.dentalPro.domain.patient.Antecedent;
import ma.dentalPro.dto.patient.mapper.PatientDtoMapper;
import ma.dentalPro.dto.patient.request.DossierAntecedentAddRequest;
import ma.dentalPro.dto.patient.request.DossierAntecedentUpdateRequest;
import ma.dentalPro.dto.patient.response.AntecedentDto;
import ma.dentalPro.dto.patient.response.DossierAntecedentDto;
import ma.dentalPro.repository.api.patient.AntecedentRepo;
import ma.dentalPro.service.patient.api.AntecedentService;
import ma.dentalPro.service.patient.api.HistoriquePatientService;
import ma.dentalPro.service.shared.exception.ServiceException;
import ma.dentalPro.service.shared.security.AccessControl;
import ma.dentalPro.service.shared.transaction.JdbcTransactionManager;

@AllArgsConstructor
public class AntecedentServiceImpl implements AntecedentService {

    private final AntecedentRepo antecedentRepo;
    private final AccessControl accessControl;
    private final HistoriquePatientService historiqueService;
    private final JdbcTransactionManager transactionManager;

    @Override public List<AntecedentDto> findAll() {
        return antecedentRepo.findAll().stream().map(PatientDtoMapper::toAntecedent).toList();
    }

    @Override public List<AntecedentDto> findAvailable() {
        return antecedentRepo.findActifs().stream().map(PatientDtoMapper::toAntecedent).toList();
    }

    @Override public List<AntecedentDto> findByType(TypeAntecedent type) {
        if (type == null) throw new ServiceException("Le type d'antécédent est obligatoire");
        return antecedentRepo.findByType(type).stream().map(PatientDtoMapper::toAntecedent).toList();
    }

    @Override public AntecedentDto save(AntecedentDto dto) {
        accessControl.requireClinicalAccess("création d'un antécédent");
        if (dto == null) throw new ServiceException("L'antécédent est obligatoire");
        var antecedent = PatientDtoMapper.toAntecedent(dto);
        antecedent.setIdAntecedent(null);
        return PatientDtoMapper.toAntecedent(antecedentRepo.save(antecedent));
    }

    @Override public boolean update(AntecedentDto dto) {
        accessControl.requireClinicalAccess("modification d'un antécédent");
        if (dto == null || dto.id() == null) {
            throw new ServiceException("L'antécédent et son identifiant sont obligatoires");
        }
        return antecedentRepo.update(PatientDtoMapper.toAntecedent(dto));
    }

    @Override public boolean deleteById(Long id) {
        accessControl.requireClinicalAccess("suppression d'un antécédent");
        requireId(id, "L'identifiant de l'antécédent est obligatoire");
        return antecedentRepo.deleteById(id);
    }

    @Override public List<AntecedentDto> findByPatientId(Long patientId) {
        requireId(patientId, "L'identifiant du patient est obligatoire");
        if (!accessControl.canAccessClinicalData()) return List.of();
        return antecedentRepo.findByPatientId(patientId).stream()
                .map(PatientDtoMapper::toAntecedent).toList();
    }

    @Override public List<Antecedent> resolveActive(List<Long> ids) {
        if (ids == null || ids.isEmpty()) return List.of();
        return ids.stream().distinct().map(id -> {
            requireId(id, "Un identifiant d'antécédent est invalide");
            var antecedent = antecedentRepo.findById(id);
            if (antecedent == null || !antecedent.isActif()) {
                throw new ServiceException("Antécédent actif introuvable : " + id);
            }
            return antecedent;
        }).toList();
    }

    /**
     * Remplace les antécédents du patient. Sans droit clinique (secrétaire), la méthode ne
     * fait rien : la secrétaire peut modifier la fiche sans effacer les antécédents du dossier.
     */
    @Override public void replaceForPatient(Long patientId, List<Antecedent> antecedents) {
        requireId(patientId, "L'identifiant du patient est obligatoire");
        if (!accessControl.canAccessClinicalData()) return;
        antecedentRepo.replaceForPatient(patientId, antecedents == null ? List.of() : antecedents);
    }

    /** BF-13 : la secrétaire ne reçoit ni le niveau de risque ni le commentaire. */
    @Override public List<DossierAntecedentDto> findDossierAntecedents(Long patientId) {
        requireId(patientId, "L'identifiant du patient est obligatoire");
        antecedentRepo.syncDossierWithPatient(patientId);
        var items = antecedentRepo.findDossierAntecedentsByPatientId(patientId).stream()
                .map(PatientDtoMapper::toDossierAntecedent).toList();
        if (accessControl.canAccessClinicalData()) return items;
        return items.stream().map(this::sansDonneesCliniques).toList();
    }

    /** BF-13 + RG-04 : réservé au médecin, refusé si le patient est archivé. */
    @Override public boolean updateDossierAntecedent(DossierAntecedentUpdateRequest request) {
        accessControl.requireClinicalAccess("modification du niveau de risque et du commentaire");
        if (request == null || request.id() == null) {
            throw new ServiceException("L'antécédent du dossier est obligatoire");
        }
        if (request.niveauRisque() == null) {
            throw new ServiceException("Le niveau de risque est obligatoire");
        }
        var commentaire = request.commentairePatient() == null ? "" : request.commentairePatient().trim();
        if (commentaire.length() > 2000) {
            throw new ServiceException("Le commentaire ne doit pas dépasser 2000 caractères");
        }
        var patientId = antecedentRepo.findPatientIdByDossierAntecedent(request.id());
        if (patientId == null) {
            throw new ServiceException("Antécédent du dossier introuvable : " + request.id());
        }
        refuserSiArchive(patientId);
        return transactionManager.execute(() -> {
            var modifie = antecedentRepo.updateDossierAntecedent(
                    request.id(), request.niveauRisque(), commentaire.isEmpty() ? null : commentaire);
            if (modifie) {
                // aucune donnée clinique : la secrétaire peut lire l'historique
                historiqueService.enregistrer(patientId, TypeActionPatient.ANTECEDENT_MODIFIE,
                        "Antécédent du dossier médical modifié");
            }
            return modifie;
        });
    }

    /** BF-13 + RG-04 : réservé au médecin, refusé si le patient est archivé. */
    @Override public boolean addDossierAntecedent(DossierAntecedentAddRequest request) {
        accessControl.requireClinicalAccess("ajout d'un antécédent au dossier");
        if (request == null) throw new ServiceException("La demande d'ajout est obligatoire");
        requireId(request.idPatient(), "L'identifiant du patient est obligatoire");
        requireId(request.idAntecedent(), "L'antécédent est obligatoire");
        if (request.niveauRisque() == null) {
            throw new ServiceException("Le niveau de risque est obligatoire");
        }
        refuserSiArchive(request.idPatient());
        var antecedent = antecedentRepo.findById(request.idAntecedent());
        if (antecedent == null || !antecedent.isActif()) {
            throw new ServiceException("Antécédent actif introuvable : " + request.idAntecedent());
        }
        var commentaire = request.commentairePatient() == null
                ? "" : request.commentairePatient().trim();
        if (commentaire.length() > 2000) {
            throw new ServiceException("Le commentaire ne doit pas dépasser 2000 caractères");
        }
        return transactionManager.execute(() -> {
            var ajoute = antecedentRepo.addToDossier(request.idPatient(), request.idAntecedent(),
                    request.niveauRisque(), commentaire.isEmpty() ? null : commentaire);
            if (!ajoute) {
                throw new ServiceException("Impossible d'ajouter l'antécédent : "
                        + "le patient n'a pas de dossier médical");
            }
            historiqueService.enregistrer(request.idPatient(), TypeActionPatient.ANTECEDENT_AJOUTE,
                    "Antécédent ajouté au dossier médical");
            return true;
        });
    }

    private void refuserSiArchive(Long patientId) {
        if (antecedentRepo.isPatientArchived(patientId)) {
            throw new ServiceException(
                    "Ce patient est archivé : désarchivez-le avant de modifier ses antécédents");
        }
    }

    private DossierAntecedentDto sansDonneesCliniques(DossierAntecedentDto item) {
        return new DossierAntecedentDto(item.id(), item.idDossier(), item.antecedent(),
                null, null, item.dateAjout());
    }

    private void requireId(Long id, String message) {
        if (id == null || id <= 0) throw new ServiceException(message);
    }
}
