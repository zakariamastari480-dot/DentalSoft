package ma.dentalPro.repository;

import ma.dentalPro.domain.Medicament;
import java.util.List;
import java.util.Optional;

public interface MedicamentRepository {
    Medicament save(Medicament medicament);
    Optional<Medicament> findById(Long id);
    List<Medicament> findAll();
    Medicament update(Medicament medicament);
    boolean deleteById(Long id);
}