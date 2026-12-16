package ma.dentalPro.service;

import ma.dentalPro.domain.Fournisseur;

import java.util.List;
import java.util.Optional;

public interface FournisseurService {

    Fournisseur createFournisseur(Fournisseur fournisseur);

    void updateFournisseur(Fournisseur fournisseur);

    void deleteFournisseur(Long id);

    Optional<Fournisseur> getFournisseurById(Long id);

    List<Fournisseur> getAllFournisseurs();
}