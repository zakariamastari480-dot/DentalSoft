package ma.dentalPro.repository.api.patient;

import java.util.Collection;
import java.util.List;
import ma.dentalPro.domain.enums.NiveauRisque;
import ma.dentalPro.domain.enums.TypeAntecedent;
import ma.dentalPro.domain.patient.Antecedent;
import ma.dentalPro.domain.patient.DossierAntecedent;
import ma.dentalPro.repository.api.CrudRepo;

/** Accès au référentiel des antécédents et aux choix des patients. */
public interface AntecedentRepo extends CrudRepo<Antecedent, Long> {

    List<Antecedent> findActifs();

    List<Antecedent> findByType(TypeAntecedent type);

    List<Antecedent> findByPatientId(Long patientId);

    void replaceForPatient(Long patientId, Collection<Antecedent> antecedents);

    /**
     * Aligne dossier_antecedents sur les antécédents cochés du patient : ajoute les
     * lignes manquantes (niveau initial déduit de la priorité), supprime celles qui
     * ne sont plus cochées et conserve niveau et commentaire des lignes existantes.
     */
    void syncDossierWithPatient(Long patientId);

    /** Antécédents du dossier du patient, avec niveau de risque et commentaire. */
    List<DossierAntecedent> findDossierAntecedentsByPatientId(Long patientId);

    /**
     * Ajoute un antécédent au patient (patient_antecedents), crée la ligne correspondante
     * dans dossier_antecedents puis y enregistre le niveau de risque et le commentaire.
     * Le tout dans une seule transaction. Retourne false si le patient n'a pas de dossier.
     */
    boolean addToDossier(Long patientId, Long antecedentId, NiveauRisque niveauRisque,
                         String commentairePatient);

    /** Met à jour niveau de risque et commentaire d'une ligne dossier_antecedents. */
    boolean updateDossierAntecedent(Long idDossierAntecedent, NiveauRisque niveauRisque,
                                    String commentairePatient);

    /** Patient propriétaire d'une ligne dossier_antecedents, ou null si la ligne n'existe pas. */
    Long findPatientIdByDossierAntecedent(Long idDossierAntecedent);

    /** Vrai si le patient est archivé ; faux s'il est actif ou introuvable. */
    boolean isPatientArchived(Long idPatient);
}