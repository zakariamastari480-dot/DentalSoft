package ma.dentalPro.repository.api.rdv;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import ma.dentalPro.domain.enums.StatutRDV;
import ma.dentalPro.domain.rdv.RDV;

public interface RdvDao {
    Optional<RDV> findById(Long idRdv);
    List<RDV> findByMedecinAndPeriod(Long idMedecin, LocalDateTime debut, LocalDateTime fin);
    List<RDV> findFileAttenteByDate(LocalDateTime debutJour, LocalDateTime finJour);
    boolean existsAtSameDateHeure(Long idMedecin, LocalDateTime dateHeure, Long excludeRdvId);
    RDV save(RDV rdv);
    RDV update(RDV rdv);
    boolean updateStatut(Long idRdv, StatutRDV statut);
    boolean deleteById(Long idRdv);
}