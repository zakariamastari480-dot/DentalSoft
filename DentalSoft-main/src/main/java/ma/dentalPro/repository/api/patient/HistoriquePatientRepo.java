package ma.dentalPro.repository.api.patient;

import java.util.List;
import ma.dentalPro.domain.patient.HistoriquePatient;

/**
 * Journal administratif des patients. Volontairement en ajout seul : aucune
 * modification ni suppression d'événement n'est exposée.
 */
public interface HistoriquePatientRepo {

    HistoriquePatient save(HistoriquePatient evenement);

    /** Événements d'un patient, du plus récent au plus ancien (limités à {@code limite}). */
    List<HistoriquePatient> findByPatientId(Long idPatient, int limite);
}
