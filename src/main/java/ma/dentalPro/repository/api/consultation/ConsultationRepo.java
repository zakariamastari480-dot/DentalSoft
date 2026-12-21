package ma.dentalPro.repository.api.consultation;

import java.util.List;
import ma.dentalPro.domain.consultation.Consultation;
import ma.dentalPro.domain.enums.StatutConsultation;
import ma.dentalPro.repository.api.CrudRepo;

public interface ConsultationRepo extends CrudRepo<Consultation, Long> {
    List<Consultation> findByDossierId(Long idDossier);
    List<Consultation> findByMedecinId(Long idMedecin);
    Consultation findByRdvId(Long idRdv);
    List<Consultation> findByStatut(StatutConsultation statut);
}