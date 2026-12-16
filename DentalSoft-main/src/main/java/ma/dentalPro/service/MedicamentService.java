package ma.dentalPro.service;

import ma.dentalPro.domain.Medicament;

import java.util.List;
import java.util.Optional;

public interface MedicamentService {

    Medicament createMedicament(Medicament medicament);

    void updateMedicament(Medicament medicament);

    void deleteMedicament(Long id);

    Optional<Medicament> getMedicamentById(Long id);

    List<Medicament> getAllMedicaments();

    List<Medicament> getMedicamentsByFournisseur(Long fournisseurId);
}