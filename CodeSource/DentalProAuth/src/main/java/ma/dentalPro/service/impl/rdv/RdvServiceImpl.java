package ma.dentalPro.service.impl.rdv;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import ma.dentalPro.domain.enums.StatutRDV;
import ma.dentalPro.domain.rdv.Indisponibilite;
import ma.dentalPro.domain.rdv.RDV;
import ma.dentalPro.repository.api.rdv.IndisponibiliteDao;
import ma.dentalPro.repository.api.rdv.RdvDao;
import ma.dentalPro.service.api.rdv.RdvService;

public class RdvServiceImpl implements RdvService {

    private final RdvDao rdvDao;
    private final IndisponibiliteDao indisponibiliteDao;

    // المدة الافتراضية للموعد (مثلاً 30 دقيقة) باش نتحققو من عدم التوفر
    private static final int DUREE_RDV_MINUTES = 30;

    public RdvServiceImpl(RdvDao rdvDao, IndisponibiliteDao indisponibiliteDao) {
        this.rdvDao = Objects.requireNonNull(rdvDao, "rdvDao est obligatoire");
        this.indisponibiliteDao = Objects.requireNonNull(indisponibiliteDao, "indisponibiliteDao est obligatoire");
    }

    @Override
    public RDV planifierRdv(Long idPatient, Long idMedecin, LocalDateTime dateHeure) {
        Objects.requireNonNull(idPatient, "L'identifiant du patient est obligatoire");
        Objects.requireNonNull(idMedecin, "L'identifiant du médecin est obligatoire");
        Objects.requireNonNull(dateHeure, "La date et l'heure sont obligatoires");

        verifierDisponibiliteMedecin(idMedecin, dateHeure, null);

        RDV nouveauRdv = new RDV(null, dateHeure, StatutRDV.PLANIFIE, idPatient, idMedecin);
        return rdvDao.save(nouveauRdv);
    }

    @Override
    public RDV replanifierRdv(Long idRdv, LocalDateTime nouvelleDateHeure) {
        Objects.requireNonNull(idRdv, "L'identifiant du rendez-vous est obligatoire");
        Objects.requireNonNull(nouvelleDateHeure, "La nouvelle date et heure sont obligatoires");

        RDV rdv = rdvDao.findById(idRdv)
                .orElseThrow(() -> new IllegalArgumentException("Rendez-vous introuvable avec l'ID : " + idRdv));

        if (!rdv.estActif()) {
            throw new IllegalStateException("Impossible de replanifier un rendez-vous annulé ou absent");
        }

        verifierDisponibiliteMedecin(rdv.getIdMedecin(), nouvelleDateHeure, idRdv);

        rdv.setDateHeure(nouvelleDateHeure);
        rdv.setStatut(StatutRDV.PLANIFIE);
        return rdvDao.update(rdv);
    }

    @Override
    public List<RDV> consulterAgendaMedecinParJour(Long idMedecin, LocalDate date) {
        Objects.requireNonNull(idMedecin, "L'identifiant du médecin est obligatoire");
        Objects.requireNonNull(date, "La date est obligatoire");

        LocalDateTime debutJour = date.atStartOfDay();
        LocalDateTime finJour = date.plusDays(1).atStartOfDay();
        return rdvDao.findByMedecinAndPeriod(idMedecin, debutJour, finJour);
    }

    @Override
    public List<RDV> consulterFileAttente(LocalDate date) {
        Objects.requireNonNull(date, "La date est obligatoire");

        LocalDateTime debutJour = date.atStartOfDay();
        LocalDateTime finJour = date.plusDays(1).atStartOfDay();
        return rdvDao.findFileAttenteByDate(debutJour, finJour);
    }

    @Override
    public boolean marquerArrive(Long idRdv) {
        return changerStatut(idRdv, StatutRDV.ARRIVE);
    }

    @Override
    public boolean changerStatut(Long idRdv, StatutRDV nouveauStatut) {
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
        Objects.requireNonNull(idMedecin, "L'identifiant du médecin est obligatoire");
        Objects.requireNonNull(debut, "La date de début est obligatoire");
        Objects.requireNonNull(fin, "La date de fin est obligatoire");

        if (!fin.isAfter(debut)) {
            throw new IllegalArgumentException("La date de fin doit être postérieure à la date de début");
        }
        if (motif == null || motif.isBlank()) {
            throw new IllegalArgumentException("Le motif d'indisponibilité est obligatoire");
        }

        // التحقق واش كاين شي موعد نشيط ديجا فهاديك الفترة
        List<RDV> rdvsExistants = rdvDao.findByMedecinAndPeriod(idMedecin, debut, fin);
        boolean conflitRdv = rdvsExistants.stream().anyMatch(RDV::estActif);
        if (conflitRdv) {
            throw new IllegalStateException("Le médecin a déjà des rendez-vous actifs sur ce créneau");
        }

        Indisponibilite indispo = new Indisponibilite(null, idMedecin, debut, fin, motif.trim());
        return indisponibiliteDao.save(indispo);
    }

    @Override
    public List<Indisponibilite> consulterIndisponibilites(Long idMedecin, LocalDate date) {
        Objects.requireNonNull(idMedecin, "L'identifiant du médecin est obligatoire");
        Objects.requireNonNull(date, "La date est obligatoire");

        LocalDateTime debutJour = date.atStartOfDay();
        LocalDateTime finJour = date.plusDays(1).atStartOfDay();
        return indisponibiliteDao.findByMedecinAndPeriod(idMedecin, debutJour, finJour);
    }

    @Override
    public boolean supprimerIndisponibilite(Long idIndispo) {
        Objects.requireNonNull(idIndispo, "L'identifiant de l'indisponibilité est obligatoire");
        return indisponibiliteDao.deleteById(idIndispo);
    }

    private void verifierDisponibiliteMedecin(Long idMedecin, LocalDateTime dateHeure, Long excludeRdvId) {
        if (rdvDao.existsAtSameDateHeure(idMedecin, dateHeure, excludeRdvId)) {
            throw new IllegalStateException("Ce créneau est déjà réservé pour ce médecin");
        }

        LocalDateTime finRdv = dateHeure.plusMinutes(DUREE_RDV_MINUTES);
        if (indisponibiliteDao.existsOverlapping(idMedecin, dateHeure, finRdv)) {
            throw new IllegalStateException("Le médecin est indisponible sur ce créneau");
        }
    }
}