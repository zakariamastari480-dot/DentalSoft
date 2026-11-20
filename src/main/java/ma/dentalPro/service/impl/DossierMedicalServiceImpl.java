package ma.dentalPro.service.impl;

import java.io.File;
import java.time.LocalDate;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Data;
import ma.dentalPro.domain.Antecedent;
import ma.dentalPro.domain.Document;
import ma.dentalPro.domain.DossierMedical;
import ma.dentalPro.domain.TypeAntecedent;
import ma.dentalPro.domain.TypeDocument;
import ma.dentalPro.repository.api.AntecedentRepo;
import ma.dentalPro.repository.api.DocumentRepo;
import ma.dentalPro.repository.api.DossierMedicalRepo;
import ma.dentalPro.service.api.DossierMedicalService;
import ma.dentalPro.shared.FileStorage;
import ma.dentalPro.shared.ValidationException;
import ma.dentalPro.shared.Validator;

@Data @AllArgsConstructor
public class DossierMedicalServiceImpl implements DossierMedicalService {

    private final DossierMedicalRepo dossierRepo;
    private final AntecedentRepo antecedentRepo;
    private final DocumentRepo documentRepo;

    // ---------------------------------------------------------------- dossier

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
        var dossier = getDossierDuPatient(idPatient);
        dossier.setMedecinTraitant(Validator.isBlank(medecinTraitant) ? null : medecinTraitant.trim());
        return dossierRepo.update(dossier);
    }

    // ---------------------------------------------------------------- antécédents

    private void valider(Antecedent antecedent) {
        if (antecedent.getType() == null) {
            throw new ValidationException("Le type d'antécédent est obligatoire.");
        }
        Validator.required(antecedent.getDescription(), "Description");
    }

    @Override
    public Antecedent ajouterAntecedent(Long idDossier, TypeAntecedent type, String description) {
        var antecedent = Antecedent.builder()
                .idDossier(idDossier)
                .type(type)
                .description(description == null ? null : description.trim())
                .build();
        valider(antecedent);
        return antecedentRepo.save(antecedent);
    }

    @Override
    public boolean modifierAntecedent(Antecedent antecedent) {
        valider(antecedent);
        return antecedentRepo.update(antecedent);
    }

    @Override
    public boolean supprimerAntecedent(Long idAntecedent) {
        return antecedentRepo.deleteById(idAntecedent);
    }

    @Override
    public List<Antecedent> listerAntecedents(Long idDossier) {
        return antecedentRepo.findByDossierId(idDossier);
    }

    // ---------------------------------------------------------------- documents / radios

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
            FileStorage.delete(chemin);   // pas de fichier orphelin si la base refuse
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
}
