package ma.dentalPro.repository;

import ma.dentalPro.domain.Medicament;

import java.util.List;
import java.util.Optional;

public interface MedicamentRepository {
    Medicament save(Medicament medicament);
    void update(Medicament medicament);
    void deleteById(Long id);
    Optional<Medicament> findById(Long id);
    List<Medicament> findAll();
    List<Medicament> findByFournisseurId(Long fournisseurId);
}