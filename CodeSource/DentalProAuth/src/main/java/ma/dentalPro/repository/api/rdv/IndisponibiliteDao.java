package ma.dentalPro.repository.api.rdv;

import java.time.LocalDateTime;
import java.util.List;
import ma.dentalPro.domain.rdv.Indisponibilite;

public interface IndisponibiliteDao {
    List<Indisponibilite> findByMedecinAndPeriod(Long idMedecin, LocalDateTime debut, LocalDateTime fin);
    boolean existsOverlapping(Long idMedecin, LocalDateTime debut, LocalDateTime fin);
    Indisponibilite save(Indisponibilite indisponibilite);
    boolean deleteById(Long idIndispo);
}