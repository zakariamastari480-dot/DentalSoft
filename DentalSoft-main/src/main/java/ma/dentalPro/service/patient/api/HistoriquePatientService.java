package ma.dentalPro.service.patient.api;

import java.util.List;
import ma.dentalPro.domain.enums.TypeActionPatient;
import ma.dentalPro.dto.patient.response.HistoriquePatientDto;

/** Historique administratif d'un patient (matrice : Patients — secrétaire et médecin). */
public interface HistoriquePatientService {

    /**
     * Ajoute un événement au journal du patient, au nom de l'utilisateur connecté.
     * S'exécute dans la transaction en cours : si l'action échoue, l'événement est annulé.
     * La description ne doit contenir aucune donnée clinique.
     */
    void enregistrer(Long idPatient, TypeActionPatient action, String description);

    /** Historique du patient, du plus récent au plus ancien. Réservé au médecin et à la secrétaire. */
    List<HistoriquePatientDto> findByPatientId(Long idPatient);
}
