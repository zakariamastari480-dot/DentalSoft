package ma.dentalPro.ui.modules.consultation.controller;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import ma.dentalPro.domain.consultation.Acte;
import ma.dentalPro.domain.consultation.Consultation;
import ma.dentalPro.domain.consultation.Intervention;
import ma.dentalPro.domain.enums.StatutConsultation;
import ma.dentalPro.service.consultation.api.ActeService;
import ma.dentalPro.service.consultation.api.ConsultationService;

public class ConsultationController {

    private final ConsultationService consultationService;
    private final ActeService acteService;
    private final boolean medecinConnecte;

    public ConsultationController(
            ConsultationService consultationService,
            ActeService acteService,
            boolean medecinConnecte
    ) {
        this.consultationService = Objects.requireNonNull(consultationService);
        this.acteService = Objects.requireNonNull(acteService);
        this.medecinConnecte = medecinConnecte;
    }

    public boolean isMedecinConnecte() {
        return medecinConnecte;
    }

    public List<Consultation> chargerConsultations(StatutConsultation filtreStatut) {
        return consultationService.listerParStatut(filtreStatut);
    }

    public List<Acte> chargerActesActifs() {
        return acteService.listerActesActifs();
    }

    public List<Acte> chargerTousLesActes() {
        return acteService.listerTousLesActes();
    }

    public Consultation demarrerConsultation(
            Long idDossier,
            Long idMedecin,
            Long idRdv,
            String motif,
            String observationClinique,
            String diagnostic
    ) {
        return consultationService.creerConsultation(
                idDossier,
                idMedecin,
                idRdv,
                LocalDateTime.now(),
                motif,
                observationClinique,
                diagnostic
        );
    }

    public Consultation enregistrerModifications(
            Long idConsultation,
            String motif,
            String observationClinique,
            String diagnostic
    ) {
        return consultationService.modifierConsultationEnCours(
                idConsultation,
                motif,
                observationClinique,
                diagnostic,
                false
        );
    }

    public Consultation cloturer(Long idConsultation) {
        return consultationService.cloturerConsultation(idConsultation);
    }

    public Intervention ajouterIntervention(
            Long idConsultation,
            Long idActe,
            Integer numeroDent,
            String zoneDentaire,
            Integer quantite,
            BigDecimal prixApplique,
            BigDecimal remise,
            String note
    ) {
        return consultationService.ajouterIntervention(
                idConsultation,
                idActe,
                numeroDent,
                zoneDentaire,
                quantite,
                prixApplique,
                remise,
                note
        );
    }

    public List<Intervention> chargerInterventions(Long idConsultation) {
        return consultationService.listerInterventions(idConsultation);
    }

    public boolean supprimerIntervention(Long idIntervention) {
        return consultationService.supprimerIntervention(idIntervention);
    }

    public BigDecimal calculerTotal(Long idConsultation) {
        return consultationService.calculerTotalConsultation(idConsultation);
    }

    public Acte creerActe(String code, String libelle, String categorie, BigDecimal tarifBase, boolean acteGlobal) {
        return acteService.creerActe(code, libelle, categorie, tarifBase, acteGlobal);
    }
}