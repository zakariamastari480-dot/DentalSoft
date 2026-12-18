package ma.dentalPro.service.api.rdv;

import java.time.LocalDateTime;
import java.util.List;
import ma.dentalPro.domain.rdv.Rappel;
import ma.dentalPro.dto.security.authentication.UserPrincipal;

public interface RappelService {
    Rappel programmerRappel(UserPrincipal actor, Long idRdv, String canal, LocalDateTime dateEnvoi, String message);
    Rappel envoyerRappelSimule(UserPrincipal actor, Long idRdv, String canal, String message);
    List<Rappel> consulterRappelsParRdv(UserPrincipal actor, Long idRdv);
    default List<Rappel> listerTousLesRappels(UserPrincipal actor) { return List.of(); }
    default boolean marquerEnvoye(UserPrincipal actor, Long idRappel) { return false; }
    boolean supprimerRappel(UserPrincipal actor, Long idRappel);
}