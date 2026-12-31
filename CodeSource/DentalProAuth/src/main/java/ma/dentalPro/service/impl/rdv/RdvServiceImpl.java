package ma.dentalPro.service.impl.rdv;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;
import ma.dentalPro.domain.enums.RoleType;
import ma.dentalPro.domain.enums.StatutRDV;
import ma.dentalPro.domain.rdv.Indisponibilite;
import ma.dentalPro.domain.rdv.RDV;
import ma.dentalPro.dto.security.authentication.UserPrincipal;
import ma.dentalPro.repository.api.rdv.IndisponibiliteDao;
import ma.dentalPro.repository.api.rdv.RdvDao;
import ma.dentalPro.service.api.rdv.RdvService;
import ma.dentalPro.service.security.authentication.api.AuthService;
import ma.dentalPro.service.security.authorization.api.AccessControlService;

public class RdvServiceImpl implements RdvService {

    private static final int DUREE_RDV_MINUTES = 30;
    private static final DateTimeFormatter CONFLICT_FMT = DateTimeFormatter.ofPattern("dd/MM HH:mm");
    private static final Object BOOKING_LOCK = new Object();

    private final RdvDao rdvDao;
    private final IndisponibiliteDao indisponibiliteDao;
    private final AuthService authService;
    private final AccessControlService accessControlService;

    public RdvServiceImpl(RdvDao rdvDao, IndisponibiliteDao indisponibiliteDao) {
        this(rdvDao, indisponibiliteDao, null, null);
    }

    public RdvServiceImpl(
            RdvDao rdvDao,
            IndisponibiliteDao indisponibiliteDao,
            AuthService authService,
            AccessControlService accessControlService
    ) {
        this.rdvDao = Objects.requireNonNull(rdvDao, "rdvDao est obligatoire");
        this.indisponibiliteDao = Objects.requireNonNull(indisponibiliteDao, "indisponibiliteDao est obligatoire");
        this.authService = authService;
        this.accessControlService = accessControlService;
    }

    private void verifierAccesRdv() {
        if (authService != null && accessControlService != null) {
            UserPrincipal actor = authService.getCurrentPrincipal();
            accessControlService.checkRole(actor, RoleType.SECRETAIRE, RoleType.MEDECIN, RoleType.ADMIN);
        }
    }

    private void verifierAccesIndisponibilite() {
        if (authService != null && accessControlService != null) {
            UserPrincipal actor = authService.getCurrentPrincipal();
            // Secrétaire refusée sur les indisponibilités (Matrice Page 2)
            accessControlService.checkRole(actor, RoleType.MEDECIN, RoleType.ADMIN);
        }
    }

    @Override
    public RDV planifierRdv(Long idPatient, Long idMedecin, LocalDateTime dateHeure) {
        Objects.requireNonNull(dateHeure, "La date et l'heure sont obligatoires");
        return planifierRdv(idPatient, idMedecin, dateHeure, dateHeure.plusMinutes(DUREE_RDV_MINUTES));
    }

    @Override
    public RDV planifierRdv(Long idPatient, Long idMedecin, LocalDateTime dateHeureDebut, LocalDateTime dateHeureFin) {
        return planifierRdv(idPatient, idMedecin, dateHeureDebut, dateHeureFin, null);
    }

    @Override
    public RDV planifierRdv(Long idPatient, Long idMedecin, LocalDateTime dateHeureDebut, LocalDateTime dateHeureFin, String motif) {
        verifierAccesRdv();
        Objects.requireNonNull(idPatient, "L'identifiant du patient est obligatoire");
        Objects.requireNonNull(idMedecin, "L'identifiant du médecin est obligatoire");
        Objects.requireNonNull(dateHeureDebut, "La date/heure de début est obligatoire");
        Objects.requireNonNull(dateHeureFin, "La date/heure de fin est obligatoire");

        // Interdire les dates passées
        if (dateHeureDebut.toLocalDate().isBefore(LocalDate.now())) {
            throw new IllegalArgumentException("Impossible de planifier un rendez-vous sur une date passée.");
        }

        // RG-05 / BF-17 : fin strictement postérieure au début
        if (!dateHeureFin.isAfter(dateHeureDebut)) {
            throw new IllegalArgumentException("L'heure de fin doit être strictement postérieure à l'heure de début.");
        }

        // BF-10 / CA-10 : vérifier que le patient existe et n'est pas archivé
        if (!rdvDao.patientExists(idPatient)) {
            throw new IllegalArgumentException("Patient introuvable avec l'ID : #" + idPatient);
        }
        if (rdvDao.isPatientArchived(idPatient)) {
            throw new IllegalStateException("Action refusée (BF-10) : impossible de planifier un RDV pour un patient archivé (#" + idPatient + ").");
        }

        // BF-18 / CA-18 : section critique pour empêcher tout chevauchement simultané
        synchronized (BOOKING_LOCK) {
            verifierDisponibiliteMedecin(idMedecin, dateHeureDebut, dateHeureFin, null);
            RDV nouveauRdv = new RDV(null, dateHeureDebut, dateHeureFin, StatutRDV.PLANIFIE, idPatient, idMedecin);
            nouveauRdv.setMotif(motif != null && !motif.isBlank() ? motif.trim() : null);
            return rdvDao.save(nouveauRdv);
        }
    }

    @Override
    public RDV replanifierRdv(Long idRdv, LocalDateTime nouvelleDateHeure) {
        Objects.requireNonNull(nouvelleDateHeure, "La nouvelle date et heure sont obligatoires");
        return replanifierRdv(idRdv, nouvelleDateHeure, nouvelleDateHeure.plusMinutes(DUREE_RDV_MINUTES));
    }

    @Override
    public RDV replanifierRdv(Long idRdv, LocalDateTime nouvelleDateDebut, LocalDateTime nouvelleDateFin) {
        verifierAccesRdv();
        Objects.requireNonNull(idRdv, "L'identifiant du rendez-vous est obligatoire");
        Objects.requireNonNull(nouvelleDateDebut, "La nouvelle date/heure de début est obligatoire");
        Objects.requireNonNull(nouvelleDateFin, "La nouvelle date/heure de fin est obligatoire");

        if (nouvelleDateDebut.toLocalDate().isBefore(LocalDate.now())) {
            throw new IllegalArgumentException("Impossible de replanifier un rendez-vous sur une date passée.");
        }
        if (!nouvelleDateFin.isAfter(nouvelleDateDebut)) {
            throw new IllegalArgumentException("L'heure de fin doit être strictement postérieure à l'heure de début.");
        }

        synchronized (BOOKING_LOCK) {
            RDV rdv = rdvDao.findById(idRdv)
                    .orElseThrow(() -> new IllegalArgumentException("Rendez-vous introuvable avec l'ID : " + idRdv));

            if (!rdv.estActif()) {
                throw new IllegalStateException("Impossible de replanifier un rendez-vous annulé ou absent");
            }

            verifierDisponibiliteMedecin(rdv.getIdMedecin(), nouvelleDateDebut, nouvelleDateFin, idRdv);

            rdv.setDateHeure(nouvelleDateDebut);
            rdv.setDateHeureFin(nouvelleDateFin);
            rdv.setStatut(StatutRDV.PLANIFIE);
            return rdvDao.update(rdv);
        }
    }

    @Override
    public List<RDV> consulterAgendaMedecinParJour(Long idMedecin, LocalDate date) {
        verifierAccesRdv();
        Objects.requireNonNull(idMedecin, "L'identifiant du médecin est obligatoire");
        Objects.requireNonNull(date, "La date est obligatoire");

        LocalDateTime debutJour = date.atStartOfDay();
        LocalDateTime finJour = date.plusDays(1).atStartOfDay();
        return rdvDao.findByMedecinAndPeriod(idMedecin, debutJour, finJour);
    }

    @Override
    public List<RDV> consulterFileAttente(LocalDate date) {
        verifierAccesRdv();
        Objects.requireNonNull(date, "La date est obligatoire");

        LocalDateTime debutJour = date.atStartOfDay();
        LocalDateTime finJour = date.plusDays(1).atStartOfDay();
        return rdvDao.findFileAttenteByDate(debutJour, finJour);
    }

    @Override
    public List<RDV> consulterRdvAttendusJour(LocalDate date) {
        verifierAccesRdv();
        Objects.requireNonNull(date, "La date est obligatoire");

        LocalDateTime debutJour = date.atStartOfDay();
        LocalDateTime finJour = date.plusDays(1).atStartOfDay();
        return rdvDao.findAttendusByDate(debutJour, finJour);
    }

    @Override
    public List<RDV> consulterEnCoursJour(LocalDate date) {
        verifierAccesRdv();
        Objects.requireNonNull(date, "La date est obligatoire");

        LocalDateTime debutJour = date.atStartOfDay();
        LocalDateTime finJour = date.plusDays(1).atStartOfDay();
        return rdvDao.findEnCoursByDate(debutJour, finJour);
    }

    @Override
    public List<RDV> consulterSuiviFileJour(LocalDate date) {
        verifierAccesRdv();
        Objects.requireNonNull(date, "La date est obligatoire");

        LocalDateTime debutJour = date.atStartOfDay();
        LocalDateTime finJour = date.plusDays(1).atStartOfDay();
        return rdvDao.findSuiviJourByDate(debutJour, finJour);
    }

    @Override
    public List<RDV> consulterRdvParPatient(Long idPatient) {
        verifierAccesRdv();
        if (idPatient == null) {
            return List.of();
        }
        return rdvDao.findByPatientId(idPatient).stream()
                .sorted(Comparator.comparing(
                        RDV::getDateHeure,
                        Comparator.nullsLast(Comparator.naturalOrder())
                ))
                .toList();
    }

    @Override
    public boolean marquerArrive(Long idRdv) {
        return changerStatut(idRdv, StatutRDV.ARRIVE);
    }

    @Override
    public boolean changerStatut(Long idRdv, StatutRDV nouveauStatut) {
        verifierAccesRdv();
        Objects.requireNonNull(idRdv, "L'identifiant du rendez-vous est obligatoire");
        Objects.requireNonNull(nouveauStatut, "Le nouveau statut est obligatoire");

        RDV rdv = rdvDao.findById(idRdv)
                .orElseThrow(() -> new IllegalArgumentException("Rendez-vous introuvable avec l'ID : " + idRdv));

        if (rdv.getStatut() == StatutRDV.ANNULE && nouveauStatut != StatutRDV.ANNULE) {
            throw new IllegalStateException("Impossible de modifier le statut d'un rendez-vous déjà annulé");
        }

        return rdvDao.updateStatut(idRdv, nouveauStatut);
    }

    @Override
    public boolean annulerRdv(Long idRdv) {
        return changerStatut(idRdv, StatutRDV.ANNULE);
    }

    @Override
    public Indisponibilite declarerIndisponibilite(Long idMedecin, LocalDateTime debut, LocalDateTime fin, String motif) {
        verifierAccesIndisponibilite();
        Objects.requireNonNull(idMedecin, "L'identifiant du médecin est obligatoire");
        Objects.requireNonNull(debut, "La date de début est obligatoire");
        Objects.requireNonNull(fin, "La date de fin est obligatoire");

        if (debut.toLocalDate().isBefore(LocalDate.now())) {
            throw new IllegalArgumentException("Impossible de déclarer une indisponibilité sur une date passée.");
        }
        if (!fin.isAfter(debut)) {
            throw new IllegalArgumentException("La date de fin doit être postérieure à la date de début.");
        }
        if (motif == null || motif.isBlank()) {
            throw new IllegalArgumentException("Le motif d'indisponibilité est obligatoire.");
        }

        synchronized (BOOKING_LOCK) {
            // Éviter les doublons ou indisponibilités superposées
            if (indisponibiliteDao.existsOverlapping(idMedecin, debut, fin)) {
                throw new IllegalStateException("Une indisponibilité existe déjà sur tout ou partie de cette période.");
            }

            // CA-16 : signaler explicitement les RDV existants à déplacer
            List<RDV> rdvsConflits = rdvDao.findByMedecinAndPeriod(idMedecin, debut, fin).stream()
                    .filter(RDV::estActif)
                    .toList();
            if (!rdvsConflits.isEmpty()) {
                String details = rdvsConflits.stream()
                        .map(r -> "RDV #" + r.getIdRdv() + " (Patient #" + r.getIdPatient()
                                + " à " + (r.getDateHeure() != null ? r.getDateHeure().format(CONFLICT_FMT) : "?") + ")")
                        .collect(Collectors.joining(", "));
                throw new IllegalStateException(
                        "Déclaration bloquée (CA-16) — RDV actifs à déplacer sur cette période : " + details);
            }

            Indisponibilite indispo = new Indisponibilite(null, idMedecin, debut, fin, motif.trim());
            return indisponibiliteDao.save(indispo);
        }
    }

    @Override
    public List<Indisponibilite> consulterIndisponibilites(Long idMedecin, LocalDate date) {
        verifierAccesRdv();
        Objects.requireNonNull(idMedecin, "L'identifiant du médecin est obligatoire");
        Objects.requireNonNull(date, "La date est obligatoire");

        LocalDateTime debutJour = date.atStartOfDay();
        LocalDateTime finJour = date.plusDays(1).atStartOfDay();
        return indisponibiliteDao.findByMedecinAndPeriod(idMedecin, debutJour, finJour);
    }

    @Override
    public boolean supprimerIndisponibilite(Long idIndispo) {
        verifierAccesIndisponibilite();
        Objects.requireNonNull(idIndispo, "L'identifiant de l'indisponibilité est obligatoire");
        return indisponibiliteDao.deleteById(idIndispo);
    }

    private void verifierDisponibiliteMedecin(
            Long idMedecin,
            LocalDateTime debut,
            LocalDateTime fin,
            Long excludeRdvId
    ) {
        if (rdvDao.existsOverlapping(idMedecin, debut, fin, excludeRdvId)) {
            throw new IllegalStateException("Ce créneau chevauche déjà un rendez-vous actif pour ce médecin (RG-05 / BF-18).");
        }
        if (indisponibiliteDao.existsOverlapping(idMedecin, debut, fin)) {
            throw new IllegalStateException("Le médecin est indisponible sur ce créneau (BF-16).");
        }
    }
}
