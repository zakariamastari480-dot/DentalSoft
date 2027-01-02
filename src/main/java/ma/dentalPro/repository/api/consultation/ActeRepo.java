package ma.dentalPro.repository.api.consultation;

import java.util.List;
import ma.dentalPro.domain.consultation.Acte;
import ma.dentalPro.repository.api.CrudRepo;

public interface ActeRepo extends CrudRepo<Acte, Long> {
    Acte findByCode(String code);
    List<Acte> findActifs();
    List<Acte> searchByLibelleOrCategorie(String motCle);
}