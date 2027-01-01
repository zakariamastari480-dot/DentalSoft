package ma.dentalPro.service.impl;

import java.io.File;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import ma.dentalPro.domain.Antecedent;
import ma.dentalPro.domain.ConsultationHistoriqueDTO;
import ma.dentalPro.domain.Document;
import ma.dentalPro.domain.DossierAntecedent;
import ma.dentalPro.domain.DossierMedical;
import ma.dentalPro.domain.NiveauRisque;
import ma.dentalPro.domain.RoleUtilisateur;
import ma.dentalPro.domain.TypeAntecedent;
import ma.dentalPro.domain.TypeDocument;
import ma.dentalPro.repository.api.AntecedentRepo;
import ma.dentalPro.repository.api.ConsultationLectureRepo;
import ma.dentalPro.repository.api.DocumentRepo;
import ma.dentalPro.repository.api.DossierAntecedentRepo;
import ma.dentalPro.repository.api.DossierMedicalRepo;
import ma.dentalPro.service.api.DossierMedicalService;
import ma.dentalPro.shared.FileStorage;
import ma.dentalPro.shared.ValidationException;
import ma.dentalPro.shared.Validator;

public class DossierMedicalServiceImpl implements DossierMedicalService {

    private final DossierMedicalRepo dossierRepo;
    private final AntecedentRepo antecedentRepo;
    private final DocumentRepo documentRepo;
    private final DossierAntecedentRepo dossierAntecedentRepo;
    private final ConsultationLectureRepo consultationLectureRepo;

    public DossierMedicalServiceImpl(DossierMedicalRepo dossierRepo,
                                     AntecedentRepo antecedentRepo,
                                     DocumentRepo documentRepo) {
        this(dossierRepo, antecedentRepo, documentRepo, null, null);
    }

    public DossierMedicalServiceImpl(DossierMedicalRepo dossierRepo,
                                     AntecedentRepo antecedentRepo,
                                     DocumentRepo documentRepo,
                                     DossierAntecedentRepo dossierAntecedentRepo,
                                     ConsultationLectureRepo consultationLectureRepo) {
        this.dossierRepo = dossierRepo;
        this.antecedentRepo = antecedentRepo;
        this.documentRepo = documentRepo;
        this.dossierAntecedentRepo = dossierAntecedentRepo;
        this.consultationLectureRepo = consultationLectureRepo;
    }

    @Override
    public DossierMedical getDossierDuPatient(Long idPatient) {
        var dossier = dossierRepo.findByPatientId(idPatient);
        if (dossier == null) {
            throw new ValidationException("Aucun dossier médical pour le patient " + idPatient + ".");
        }
        return dossier;
    }

    @Override
    public boolean modifierMedecinTraitant(Long idPatient, String medecinTraitant) {
        if (medecinTraitant != null && medecinTraitant.trim().length() > 100) {
            throw new ValidationException("Le nom du médecin traitant est trop long (100 caractères maximum).");
        }
        var dossier = getDossierDuPatient(idPatient);
        dossier.setMedecinTraitant(Validator.isBlank(medecinTraitant) ? null : medecinTraitant.trim());
        return dossierRepo.update(dossier);
    }

    @Override
    public List<Antecedent> listerReferentielAntecedents() {
        return antecedentRepo.findAll();
    }

    @Override
    public List<DossierAntecedent> listerAntecedentsDossier(Long idDossier) {
        if (dossierAntecedentRepo == null) {
            return List.of();
        }
        return dossierAntecedentRepo.findByDossierId(idDossier);
    }

    @Override
    public DossierAntecedent ajouterAntecedentAuDossier(Long idDossier, Long idAntecedent,
                                                        NiveauRisque niveauRisque, String commentaire) {
        if (idDossier == null) {
            throw new ValidationException("Le dossier médical est obligatoire.");
        }
        if (idAntecedent == null) {
            throw new ValidationException("Veuillez sélectionner un antécédent.");
        }
        if (dossierAntecedentRepo == null) {
            throw new ValidationException("Repository dossier_antecedent non configuré.");
        }
        Antecedent ref = antecedentRepo.findById(idAntecedent);
        if (ref == null) {
            throw new ValidationException("Antécédent introuvable : " + idAntecedent);
        }
        NiveauRisque risque = niveauRisque == null ? NiveauRisque.MODERE : niveauRisque;
        String comm = Validator.isBlank(commentaire) ? null : commentaire.trim();

        DossierAntecedent created = dossierAntecedentRepo.save(DossierAntecedent.builder()
                .idDossier(idDossier)
                .idAntecedent(idAntecedent)
                .niveauRisque(risque)
                .commentaire(comm)
                .dateAjout(LocalDateTime.now())
                .build());
        created.setTypeAntecedent(ref.getType());
        created.setDescriptionAntecedent(ref.getDescription());
        return created;
    }

    @Override
    public DossierAntecedent creerEtAssocierAntecedent(Long idDossier, TypeAntecedent type, String description,
                                                       NiveauRisque niveauRisque, String commentaire) {
        if (idDossier == null) {
            throw new ValidationException("Le dossier médical est obligatoire.");
        }
        if (type == null) {
            throw new ValidationException("Le type d'antécédent est obligatoire.");
        }
        Validator.required(description, "Description");

        Antecedent saved = antecedentRepo.save(Antecedent.builder()
                .idDossier(idDossier)
                .type(type)
                .description(description.trim())
                .build());

        return ajouterAntecedentAuDossier(idDossier, saved.getIdAntecedent(), niveauRisque, commentaire);
    }

    @Override
    public boolean modifierDossierAntecedent(DossierAntecedent item) {
        if (item == null || item.getIdDossierAntecedent() == null) {
            throw new ValidationException("Sélectionnez un antécédent du dossier à modifier.");
        }
        if (item.getNiveauRisque() == null) {
            throw new ValidationException("Le niveau de risque est obligatoire.");
        }
        if (item.getCommentaire() != null) {
            item.setCommentaire(item.getCommentaire().isBlank() ? null : item.getCommentaire().trim());
        }
        return dossierAntecedentRepo.update(item);
    }

    @Override
    public boolean supprimerDossierAntecedent(Long idDossierAntecedent) {
        if (dossierAntecedentRepo == null) {
            return false;
        }
        return dossierAntecedentRepo.deleteById(idDossierAntecedent);
    }

    @Override
    public Document ajouterDocument(Long idPatient, Long idDossier, TypeDocument type, File fichier) {
        if (type == null) {
            throw new ValidationException("Le type de document est obligatoire.");
        }
        var chemin = FileStorage.store(fichier, "patient_" + idPatient);
        var document = Document.builder()
                .idDossier(idDossier)
                .type(type)
                .nomFichier(fichier.getName())
                .cheminFichier(chemin)
                .dateAjout(LocalDate.now())
                .build();
        try {
            return documentRepo.save(document);
        } catch (RuntimeException e) {
            FileStorage.delete(chemin);
            throw e;
        }
    }

    @Override
    public boolean supprimerDocument(Long idDocument) {
        var document = documentRepo.findById(idDocument);
        if (document == null) {
            return false;
        }
        var supprime = documentRepo.deleteById(idDocument);
        if (supprime) {
            FileStorage.delete(document.getCheminFichier());
        }
        return supprime;
    }

    @Override
    public List<Document> listerDocuments(Long idDossier) {
        return documentRepo.findByDossierId(idDossier);
    }

    @Override
    public void supprimerFichiersDuPatient(Long idPatient) {
        var dossier = dossierRepo.findByPatientId(idPatient);
        if (dossier == null) {
            return;
        }
        documentRepo.findByDossierId(dossier.getIdDossier())
                .forEach(d -> FileStorage.delete(d.getCheminFichier()));
    }

    @Override
    public List<ConsultationHistoriqueDTO> getHistoriqueConsultations(Long idPatient, RoleUtilisateur role) {
        if (consultationLectureRepo == null || idPatient == null) {
            return List.of();
        }
        boolean estMedecin = role == RoleUtilisateur.MEDECIN || role == RoleUtilisateur.ADMIN;
        return consultationLectureRepo.findByPatientId(idPatient, estMedecin);
    }
}