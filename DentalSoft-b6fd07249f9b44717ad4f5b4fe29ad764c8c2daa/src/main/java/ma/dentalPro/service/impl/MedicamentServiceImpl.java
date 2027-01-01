package ma.dentalPro.service.impl;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import ma.dentalPro.domain.Medicament;
import ma.dentalPro.repository.MedicamentRepository;
import ma.dentalPro.service.MedicamentService;
import ma.dentalPro.shared.RoleGuard;

public class MedicamentServiceImpl implements MedicamentService {

    private final MedicamentRepository medicamentRepository;

    public MedicamentServiceImpl(MedicamentRepository medicamentRepository) {
        this.medicamentRepository = Objects.requireNonNull(
                medicamentRepository, "medicamentRepository ne doit pas être null");
    }

    private void requireMedecinRole(String action) {
        String role = RoleGuard.getCurrentRole();
        if (!RoleGuard.isMedecin(role)) {
            throw new SecurityException("Accès refusé : l'action '" + action + "' est strictement réservée au médecin.");
        }
    }

    @Override
    public Medicament creerMedicament(Medicament medicament) {
        requireMedecinRole("Création");
        validerMedicament(medicament);
        medicament.setIdMedicament(null);
        medicament.setActif(true);
        return medicamentRepository.save(medicament);
    }

    @Override
    public Medicament modifierMedicament(Long id, Medicament medicament) {
        requireMedecinRole("Modification");
        Objects.requireNonNull(id, "L'identifiant du médicament est obligatoire");
        validerMedicament(medicament);

        Medicament existant = medicamentRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Médicament introuvable : " + id));

        existant.setNomCommercial(medicament.getNomCommercial().trim());
        existant.setMolecule(medicament.getMolecule());
        existant.setDosage(medicament.getDosage());
        existant.setForme(medicament.getForme());
        existant.setActif(medicament.isActif());

        return medicamentRepository.update(existant);
    }

    @Override
    public Optional<Medicament> trouverParId(Long id) {
        if (id == null) {
            return Optional.empty();
        }
        return medicamentRepository.findById(id);
    }

    @Override
    public List<Medicament> listerTous() {
        return medicamentRepository.findAll();
    }

    @Override
    public List<Medicament> listerActifs() {
        return medicamentRepository.findAll().stream()
                .filter(Medicament::isActif)
                .toList();
    }

    @Override
    public void archiverMedicament(Long id) {
        requireMedecinRole("Archivage");
        Objects.requireNonNull(id, "L'identifiant du médicament est obligatoire");
        Medicament existant = medicamentRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Médicament introuvable : " + id));
        existant.setActif(false);
        medicamentRepository.update(existant);
        medicamentRepository.deleteById(id);
    }

    private void validerMedicament(Medicament medicament) {
        Objects.requireNonNull(medicament, "Le médicament ne doit pas être null");
        if (medicament.getNomCommercial() == null || medicament.getNomCommercial().isBlank()) {
            throw new IllegalArgumentException("Le nom commercial du médicament est obligatoire");
        }
    }
}