package ma.dentalPro.service;

import ma.dentalPro.domain.Medicament;
import ma.dentalPro.repository.MedicamentRepository;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

public class MedicamentServiceImpl implements MedicamentService {

    private final MedicamentRepository medicamentRepository;

    public MedicamentServiceImpl(MedicamentRepository medicamentRepository) {
        this.medicamentRepository = Objects.requireNonNull(medicamentRepository, "medicamentRepository must not be null");
    }

    @Override
    public Medicament createMedicament(Medicament medicament) {
        Objects.requireNonNull(medicament, "medicament must not be null");
        return medicamentRepository.save(medicament);
    }

    @Override
    public void updateMedicament(Medicament medicament) {
        Objects.requireNonNull(medicament, "medicament must not be null");
        medicamentRepository.update(medicament);
    }

    @Override
    public void deleteMedicament(Long id) {
        Objects.requireNonNull(id, "id must not be null");
        medicamentRepository.deleteById(id);
    }

    @Override
    public Optional<Medicament> getMedicamentById(Long id) {
        Objects.requireNonNull(id, "id must not be null");
        return medicamentRepository.findById(id);
    }

    @Override
    public List<Medicament> getAllMedicaments() {
        return medicamentRepository.findAll();
    }

    @Override
    public List<Medicament> getMedicamentsByFournisseur(Long fournisseurId) {
        Objects.requireNonNull(fournisseurId, "fournisseurId must not be null");
        return medicamentRepository.findByFournisseurId(fournisseurId);
    }
}