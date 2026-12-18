package ma.dentalPro.service.impl.rdv;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import ma.dentalPro.domain.enums.RoleType;
import ma.dentalPro.domain.rdv.Rappel;
import ma.dentalPro.dto.security.authentication.UserPrincipal;
import ma.dentalPro.repository.api.rdv.RappelDao;
import ma.dentalPro.repository.api.rdv.RdvDao;
import ma.dentalPro.service.api.rdv.RappelService;
import ma.dentalPro.service.security.authorization.api.AccessControlService;
import ma.dentalPro.service.security.authorization.api.AccessDeniedException;

public class RappelServiceImpl implements RappelService {

    private static final Set<String> CANAUX_AUTORISES = Set.of("ECRAN", "EMAIL", "SMS");

    private final RappelDao rappelDao;
    private final RdvDao rdvDao;
    private final AccessControlService accessControlService;

    public RappelServiceImpl(
            RappelDao rappelDao,
            RdvDao rdvDao,
            AccessControlService accessControlService
    ) {
        this.rappelDao = Objects.requireNonNull(rappelDao, "rappelDao est obligatoire");
        this.rdvDao = Objects.requireNonNull(rdvDao, "rdvDao est obligatoire");
        this.accessControlService = Objects.requireNonNull(accessControlService, "accessControlService est obligatoire");
    }

    private void verifierAccesRdv(UserPrincipal actor) {
        if (actor == null) {
            throw new AccessDeniedException("Session non authentifiée");
        }
        accessControlService.checkRole(actor, RoleType.SECRETAIRE, RoleType.MEDECIN, RoleType.ADMIN);
    }

    @Override
    public Rappel programmerRappel(
            UserPrincipal actor,
            Long idRdv,
            String canal,
            LocalDateTime dateEnvoi,
            String message
    ) {
        verifierAccesRdv(actor);
        Objects.requireNonNull(idRdv, "L'identifiant du rendez-vous est obligatoire");
        Objects.requireNonNull(dateEnvoi, "La date d'envoi est obligatoire");

        rdvDao.findById(idRdv)
                .orElseThrow(() -> new IllegalArgumentException("Rendez-vous introuvable : " + idRdv));

        String canalNormalise = normaliserCanal(canal);
        String texte = (message == null || message.isBlank())
                ? "Rappel rendez-vous #" + idRdv
                : message.trim();

        Rappel rappel = new Rappel(null, idRdv, canalNormalise, dateEnvoi, false, texte);
        return rappelDao.save(rappel);
    }

    @Override
    public Rappel envoyerRappelSimule(UserPrincipal actor, Long idRdv, String canal, String message) {
        verifierAccesRdv(actor);
        Objects.requireNonNull(idRdv, "L'identifiant du rendez-vous est obligatoire");

        rdvDao.findById(idRdv)
                .orElseThrow(() -> new IllegalArgumentException("Rendez-vous introuvable : " + idRdv));

        String canalNormalise = normaliserCanal(canal);
        String texte = (message == null || message.isBlank())
                ? "Notification [" + canalNormalise + "] envoyée pour le RDV #" + idRdv
                : message.trim();

        Rappel rappel = new Rappel(null, idRdv, canalNormalise, LocalDateTime.now(), true, texte);
        return rappelDao.save(rappel);
    }

    @Override
    public List<Rappel> consulterRappelsParRdv(UserPrincipal actor, Long idRdv) {
        verifierAccesRdv(actor);
        Objects.requireNonNull(idRdv, "L'identifiant du rendez-vous est obligatoire");
        return rappelDao.findByRdvId(idRdv);
    }

    @Override
    public List<Rappel> listerTousLesRappels(UserPrincipal actor) {
        verifierAccesRdv(actor);
        return rappelDao.findAll();
    }

    @Override
    public boolean marquerEnvoye(UserPrincipal actor, Long idRappel) {
        verifierAccesRdv(actor);
        Objects.requireNonNull(idRappel, "L'identifiant du rappel est obligatoire");
        return rappelDao.markAsSent(idRappel);
    }

    @Override
    public boolean supprimerRappel(UserPrincipal actor, Long idRappel) {
        verifierAccesRdv(actor);
        Objects.requireNonNull(idRappel, "L'identifiant du rappel est obligatoire");
        return rappelDao.deleteById(idRappel);
    }

    private String normaliserCanal(String canal) {
        if (canal == null || canal.isBlank()) {
            throw new IllegalArgumentException("Le canal de rappel est obligatoire");
        }
        String upper = canal.trim().toUpperCase();
        if (!CANAUX_AUTORISES.contains(upper)) {
            throw new IllegalArgumentException("Canal non supporté : " + canal);
        }
        return upper;
    }
}