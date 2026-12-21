package ma.dentalPro.service.consultation.impl;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import ma.dentalPro.domain.consultation.Acte;
import ma.dentalPro.domain.consultation.Consultation;
import ma.dentalPro.domain.consultation.Intervention;
import ma.dentalPro.domain.enums.StatutConsultation;
import ma.dentalPro.repository.api.consultation.ActeRepo;
import ma.dentalPro.repository.api.consultation.ConsultationRepo;
import ma.dentalPro.repository.api.consultation.InterventionRepo;
import ma.dentalPro.service.consultation.api.ConsultationService;
import ma.dentalPro.service.shared.exception.ServiceException;public class ConsultationServiceImpl implements ConsultationService {

    private final ConsultationRepo consultationRepo;
    private final InterventionRepo interventionRepo;
    private final ActeRepo acteRepo;

    public ConsultationServiceImpl(
            ConsultationRepo consultationRepo,
            InterventionRepo interventionRepo,
            ActeRepo acteRepo
    ) {
        this.consultationRepo = Objects.requireNonNull(consultationRepo, "ConsultationRepo est obligatoire");
        this.interventionRepo = Objects.requireNonNull(interventionRepo, "InterventionRepo est obligatoire");
        this.acteRepo = Objects.requireNonNull(acteRepo, "ActeRepo est obligatoire");
    }

    @Override
    public Consultation creerConsultation(
            Long idDossier,
            Long idMedecin,
            Long idRdv,
            LocalDateTime dateConsultation,
            String motif,
            String observationClinique,
            String diagnostic
    ) {
        verifierDroitsCliniques();
        if (idDossier == null) {
            throw new ServiceException("Le dossier médical est obligatoire pour créer une consultation");
        }
        if (idMedecin == null) {
            throw new ServiceException("Le médecin est obligatoire pour créer une consultation");
        }
        if (idRdv != null && consultationRepo.findByRdvId(idRdv) != null) {
            throw new ServiceException("Une consultation existe déjà pour ce rendez-vous");
        }

        Consultation consultation = Consultation.builder()
                .idDossier(idDossier)
                .idMedecin(idMedecin)
                .idRdv(idRdv)
                .dateConsultation(dateConsultation != null ? dateConsultation : LocalDateTime.now())
                .motif(motif != null ? motif.trim() : null)
                .observationClinique(observationClinique)
                .diagnostic(diagnostic)
                .statut(StatutConsultation.EN_COURS)
                .build();

        return consultationRepo.save(consultation);
    }

    @Override
    public Consultation trouverParId(Long idConsultation) {
        verifierDroitsCliniques();
        if (idConsultation == null) {
            throw new ServiceException("L'identifiant de la consultation est obligatoire");
        }
        return consultationRepo.findById(idConsultation);
    }

    @Override
    public Consultation trouverParRdvId(Long idRdv) {
        verifierDroitsCliniques();
        if (idRdv == null) {
            throw new ServiceException("L'identifiant du rendez-vous est obligatoire");
        }
        return consultationRepo.findByRdvId(idRdv);
    }

    @Override
    public List<Consultation> listerParDossierId(Long idDossier) {
        verifierDroitsCliniques();
        if (idDossier == null) {
            return List.of();
        }
        return consultationRepo.findByDossierId(idDossier);
    }

    @Override
    public List<Consultation> listerParMedecinId(Long idMedecin) {
        verifierDroitsCliniques();
        if (idMedecin == null) {
            return List.of();
        }
        return consultationRepo.findByMedecinId(idMedecin);
    }

    @Override
    public List<Consultation> listerParStatut(StatutConsultation statut) {
        verifierDroitsCliniques();
        if (statut == null) {
            return consultationRepo.findAll();
        }
        return consultationRepo.findByStatut(statut);
    }

    @Override
    public Consultation modifierConsultationEnCours(
            Long idConsultation,
            String motif,
            String observationClinique,
            String diagnostic,
            boolean autorisationSpecialeCloturee
    ) {
        verifierDroitsCliniques();
        Consultation consultation = exigerConsultationExistante(idConsultation);

        if (consultation.estCloturee() && !autorisationSpecialeCloturee) {
            throw new ServiceException("Cette consultation est clôturée et ne peut plus être modifiée");
        }

        if (motif != null) {
            consultation.setMotif(motif.trim());
        }
        if (observationClinique != null) {
            consultation.setObservationClinique(observationClinique);
        }
        if (diagnostic != null) {
            consultation.setDiagnostic(diagnostic);
        }

        boolean maj = consultationRepo.update(consultation);
        if (!maj) {
            throw new ServiceException("Impossible de mettre à jour la consultation");
        }
        return consultationRepo.findById(idConsultation);
    }

    @Override
    public Consultation cloturerConsultation(Long idConsultation) {
        verifierDroitsCliniques();
        Consultation consultation = exigerConsultationExistante(idConsultation);

        if (consultation.estCloturee()) {
            return consultation;
        }

        consultation.setStatut(StatutConsultation.CLOTUREE);
        consultation.setDateCloture(LocalDateTime.now());

        boolean maj = consultationRepo.update(consultation);
        if (!maj) {
            throw new ServiceException("Impossible de clôturer la consultation");
        }
        return consultationRepo.findById(idConsultation);
    }

    @Override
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
        verifierDroitsCliniques();
        Consultation consultation = exigerConsultationExistante(idConsultation);
        if (consultation.estCloturee()) {
            throw new ServiceException("Impossible d'ajouter une intervention sur une consultation clôturée");
        }

        if (idActe == null) {
            throw new ServiceException("L'acte est obligatoire");
        }
        Acte acte = acteRepo.findById(idActe);
        if (acte == null) {
            throw new ServiceException("Acte introuvable : " + idActe);
        }
        if (!acte.isActif()) {
            throw new ServiceException("Cet acte est inactif et ne peut pas être sélectionné");
        }

        if (quantite == null || quantite <= 0) {
            throw new ServiceException("La quantité doit être strictement positive");
        }

        if (!acte.isActeGlobal() && numeroDent == null && (zoneDentaire == null || zoneDentaire.isBlank())) {
            throw new ServiceException("Veuillez indiquer un numéro de dent ou une zone dentaire pour cet acte");
        }

        BigDecimal prix = (prixApplique != null ? prixApplique : acte.getTarifBase()).setScale(2, RoundingMode.HALF_UP);
        BigDecimal rem = (remise != null ? remise : BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP);

        if (prix.compareTo(BigDecimal.ZERO) < 0) {
            throw new ServiceException("Le prix appliqué ne peut pas être négatif");
        }
        if (rem.compareTo(BigDecimal.ZERO) < 0) {
            throw new ServiceException("La remise ne peut pas être négative");
        }

        BigDecimal brut = prix.multiply(BigDecimal.valueOf(quantite)).setScale(2, RoundingMode.HALF_UP);
        BigDecimal totalLigne = brut.subtract(rem);
        if (totalLigne.compareTo(BigDecimal.ZERO) < 0) {
            throw new ServiceException("La remise est trop élevée : le total de l'intervention ne peut pas être négatif");
        }

        Intervention intervention = Intervention.builder()
                .idConsultation(idConsultation)
                .idActe(idActe)
                .numeroDent(numeroDent)
                .zoneDentaire(zoneDentaire != null && !zoneDentaire.isBlank() ? zoneDentaire.trim() : null)
                .quantite(quantite)
                .prixApplique(prix)
                .remise(rem)
                .totalLigne(totalLigne)
                .note(note != null ? note.trim() : null)
                .build();

        return interventionRepo.save(intervention);
    }

    @Override
    public List<Intervention> listerInterventions(Long idConsultation) {
        verifierDroitsCliniques();
        if (idConsultation == null) {
            return List.of();
        }
        return interventionRepo.findByConsultationId(idConsultation);
    }

    @Override
    public boolean supprimerIntervention(Long idIntervention) {
        verifierDroitsCliniques();
        if (idIntervention == null) {
            throw new ServiceException("L'identifiant de l'intervention est obligatoire");
        }
        Intervention intervention = interventionRepo.findById(idIntervention);
        if (intervention == null) {
            return false;
        }
        Consultation consultation = exigerConsultationExistante(intervention.getIdConsultation());
        if (consultation.estCloturee()) {
            throw new ServiceException("Impossible de supprimer une intervention d'une consultation clôturée");
        }
        return interventionRepo.deleteById(idIntervention);
    }

    @Override
    public BigDecimal calculerTotalConsultation(Long idConsultation) {
        verifierDroitsCliniques();
        if (idConsultation == null) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        return interventionRepo.findByConsultationId(idConsultation).stream()
                .map(Intervention::getTotalLigne)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);
    }

    private Consultation exigerConsultationExistante(Long idConsultation) {
        if (idConsultation == null) {
            throw new ServiceException("L'identifiant de la consultation est obligatoire");
        }
        Consultation consultation = consultationRepo.findById(idConsultation);
        if (consultation == null) {
            throw new ServiceException("Consultation introuvable : " + idConsultation);
        }
        return consultation;
    }

    private void verifierDroitsCliniques() {
        // À brancher sur le service d'authentification/autorisation de l'équipe (BNF-01 / RG-02 / RG-03)
    }
}