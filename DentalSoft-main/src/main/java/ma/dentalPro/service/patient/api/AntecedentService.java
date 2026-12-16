package ma.dentalPro.service.patient.api;

import java.util.List;
import ma.dentalPro.domain.enums.TypeAntecedent;
import ma.dentalPro.domain.patient.Antecedent;
import ma.dentalPro.dto.patient.request.DossierAntecedentAddRequest;
import ma.dentalPro.dto.patient.request.DossierAntecedentUpdateRequest;
import ma.dentalPro.dto.patient.response.AntecedentDto;
import ma.dentalPro.dto.patient.response.DossierAntecedentDto;

/** Cas d'utilisation du référentiel et des associations d'antécédents. */
public interface AntecedentService {

    List<AntecedentDto> findAll();
    List<AntecedentDto> findAvailable();
    List<AntecedentDto> findByType(TypeAntecedent type);
    AntecedentDto save(AntecedentDto antecedent);
    boolean update(AntecedentDto antecedent);
    boolean deleteById(Long idAntecedent);
    List<AntecedentDto> findByPatientId(Long idPatient);
    List<Antecedent> resolveActive(List<Long> antecedentIds);
    void replaceForPatient(Long idPatient, List<Antecedent> antecedents);

    /** BF-13 : antécédents du dossier du patient avec niveau de risque et commentaire. */
    List<DossierAntecedentDto> findDossierAntecedents(Long idPatient);

    boolean updateDossierAntecedent(DossierAntecedentUpdateRequest request);

    /** Ajoute un antécédent du référentiel au dossier médical du patient. */
    boolean addDossierAntecedent(DossierAntecedentAddRequest request);
}