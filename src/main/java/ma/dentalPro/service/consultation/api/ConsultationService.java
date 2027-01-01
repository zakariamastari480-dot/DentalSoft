package ma.dentalPro.service.consultation.api;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import ma.dentalPro.domain.consultation.Consultation;
import ma.dentalPro.domain.consultation.Intervention;
import ma.dentalPro.domain.enums.StatutConsultation;

public interface ConsultationService {
    Consultation creerConsultation(
            Long idDossier,
            Long idMedecin,
            Long idRdv,
            LocalDateTime dateConsultation,
            String motif,
            String observationClinique,
            String diagnostic
    );

    Consultation trouverParId(Long idConsultation);
    Consultation trouverParRdvId(Long idRdv);
    List<Consultation> listerParDossierId(Long idDossier);
    List<Consultation> listerParMedecinId(Long idMedecin);
    List<Consultation> listerParStatut(StatutConsultation statut);

    Consultation modifierConsultationEnCours(
            Long idConsultation,
            String motif,
            String observationClinique,
            String diagnostic,
            boolean autorisationSpecialeCloturee
    );

    Consultation cloturerConsultation(Long idConsultation);

    Intervention ajouterIntervention(
            Long idConsultation,
            Long idActe,
            Integer numeroDent,
            String zoneDentaire,
            Integer quantite,
            BigDecimal prixApplique,
            BigDecimal remise,
            String note
    );

    List<Intervention> listerInterventions(Long idConsultation);
    boolean supprimerIntervention(Long idIntervention);
    BigDecimal calculerTotalConsultation(Long idConsultation);
}