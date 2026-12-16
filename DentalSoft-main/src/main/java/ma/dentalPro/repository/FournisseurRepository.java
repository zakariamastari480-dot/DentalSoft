package ma.dentalPro.repository;

import ma.dentalPro.domain.Fournisseur;

import java.util.List;
import java.util.Optional;

public interface FournisseurRepository {
    Fournisseur save(Fournisseur fournisseur);
    void update(Fournisseur fournisseur);
    void deleteById(Long id);
    Optional<Fournisseur> findById(Long id);
    List<Fournisseur> findAll();
}