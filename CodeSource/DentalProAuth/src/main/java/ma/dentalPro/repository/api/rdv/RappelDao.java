package ma.dentalPro.repository.api.rdv;

import java.util.List;
import java.util.Optional;
import ma.dentalPro.domain.rdv.Rappel;

public interface RappelDao {
    Rappel save(Rappel rappel);
    Optional<Rappel> findById(Long idRappel);
    default List<Rappel> findAll() { return List.of(); }
    List<Rappel> findByRdvId(Long idRdv);
    boolean markAsSent(Long idRappel);
    boolean deleteById(Long idRappel);
}