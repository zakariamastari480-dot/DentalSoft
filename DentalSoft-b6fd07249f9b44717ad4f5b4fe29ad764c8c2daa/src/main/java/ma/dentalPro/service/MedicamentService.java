package ma.dentalPro.service;

import ma.dentalPro.domain.Medicament;
import java.util.List;
import java.util.Optional;

public interface MedicamentService {
    Medicament creerMedicament(Medicament medicament);
    Medicament modifierMedicament(Long id, Medicament medicament);
    Optional<Medicament> trouverParId(Long id);
    List<Medicament> listerTous();
    List<Medicament> listerActifs();
    void archiverMedicament(Long id);
}