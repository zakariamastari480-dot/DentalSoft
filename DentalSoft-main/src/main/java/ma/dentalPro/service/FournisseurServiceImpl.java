package ma.dentalPro.service;

import ma.dentalPro.domain.Fournisseur;
import ma.dentalPro.repository.FournisseurRepository;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

public class FournisseurServiceImpl implements FournisseurService {

    private final FournisseurRepository fournisseurRepository;

    public FournisseurServiceImpl(FournisseurRepository fournisseurRepository) {
        this.fournisseurRepository = Objects.requireNonNull(fournisseurRepository, "fournisseurRepository must not be null");
    }

    @Override
    public Fournisseur createFournisseur(Fournisseur fournisseur) {
        Objects.requireNonNull(fournisseur, "fournisseur must not be null");
        return fournisseurRepository.save(fournisseur);
    }

    @Override
    public void updateFournisseur(Fournisseur fournisseur) {
        Objects.requireNonNull(fournisseur, "fournisseur must not be null");
        fournisseurRepository.update(fournisseur);
    }

    @Override
    public void deleteFournisseur(Long id) {
        Objects.requireNonNull(id, "id must not be null");
        fournisseurRepository.deleteById(id);
    }

    @Override
    public Optional<Fournisseur> getFournisseurById(Long id) {
        Objects.requireNonNull(id, "id must not be null");
        return fournisseurRepository.findById(id);
    }

    @Override
    public List<Fournisseur> getAllFournisseurs() {
        return fournisseurRepository.findAll();
    }
}