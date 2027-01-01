package ma.dentalPro.repository.api;

import java.util.List;
import ma.dentalPro.domain.ConsultationHistoriqueDTO;

public interface ConsultationLectureRepo {
    /** Retourne l'historique ; si inclureObservationsCliniques est false, notes et diagnostic sont null. */
    List<ConsultationHistoriqueDTO> findByPatientId(Long idPatient, boolean inclureObservationsCliniques);
}