package ma.dentalPro.service.consultation.api;

import java.math.BigDecimal;
import java.util.List;
import ma.dentalPro.domain.consultation.Acte;

public interface ActeService {
    List<Acte> listerTousLesActes();
    List<Acte> listerActesActifs();
    List<Acte> rechercherActes(String motCle);
    Acte trouverActeParId(Long idActe);
    Acte creerActe(String code, String libelle, String categorie, BigDecimal tarifBase, boolean acteGlobal);
    Acte modifierActe(Acte acte);
    boolean activerOuDesactiverActe(Long idActe, boolean actif);
}