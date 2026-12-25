package ma.dentalPro.repository.api;

import java.util.List;
import ma.dentalPro.domain.DossierAntecedent;

public interface DossierAntecedentRepo {
    List<DossierAntecedent> findByDossierId(Long idDossier);
    DossierAntecedent save(DossierAntecedent item);
    boolean update(DossierAntecedent item);
    boolean deleteById(Long idDossierAntecedent);
}