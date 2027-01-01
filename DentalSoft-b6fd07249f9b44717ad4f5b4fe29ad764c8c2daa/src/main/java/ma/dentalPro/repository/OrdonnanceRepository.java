package ma.dentalPro.repository;

import ma.dentalPro.domain.Ordonnance;
import java.util.List;
import java.util.Optional;

public interface OrdonnanceRepository {
    Ordonnance save(Ordonnance ordonnance);
    Optional<Ordonnance> findById(Long id);
    List<Ordonnance> findByPatientId(Long patientId);
    List<Ordonnance> findByConsultationId(Long consultationId);
    List<Ordonnance> findAll();
    void deleteById(Long id);
}