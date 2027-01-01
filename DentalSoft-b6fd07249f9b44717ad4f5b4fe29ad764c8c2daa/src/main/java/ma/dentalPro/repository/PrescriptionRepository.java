package ma.dentalPro.repository;

import ma.dentalPro.domain.Prescription;
import java.util.List;
import java.util.Optional;

public interface PrescriptionRepository {
    Prescription save(Prescription prescription);
    Optional<Prescription> findById(Long id);
    List<Prescription> findByOrdonnanceId(Long ordonnanceId);
    void deleteById(Long id);
}