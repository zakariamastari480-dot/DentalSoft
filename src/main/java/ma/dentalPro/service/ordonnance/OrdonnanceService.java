package ma.dentalPro.service.ordonnance;

import ma.dentalPro.domain.ordonnances.Ordonnance;
import java.util.List;

public interface OrdonnanceService {
    void ajouter(Ordonnance ordonnance) throws Exception;
    void modifier(Ordonnance ordonnance) throws Exception;
    void supprimer(Long id) throws Exception;
    Ordonnance chercherParId(Long id) throws Exception;
    List<Ordonnance> listerTout() throws Exception;
}