package ma.dentalPro.repository.api.consultation;

import java.util.List;
import ma.dentalPro.domain.consultation.Intervention;
import ma.dentalPro.repository.api.CrudRepo;

public interface InterventionRepo extends CrudRepo<Intervention, Long> {
    List<Intervention> findByConsultationId(Long idConsultation);
    List<Intervention> findByActeId(Long idActe);
}