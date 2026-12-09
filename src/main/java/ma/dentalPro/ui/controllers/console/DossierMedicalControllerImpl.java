package ma.dentalPro.ui.controllers.console;

import java.io.File;
import lombok.AllArgsConstructor;
import lombok.Data;
import ma.dentalPro.domain.Antecedent;
import ma.dentalPro.domain.Document;
import ma.dentalPro.domain.NiveauRisque;
import ma.dentalPro.domain.TypeAntecedent;
import ma.dentalPro.domain.TypeDocument;
import ma.dentalPro.service.api.DossierMedicalService;
import ma.dentalPro.service.api.PatientService;
import ma.dentalPro.shared.ValidationException;
import ma.dentalPro.ui.controllers.api.DossierMedicalController;

@Data
@AllArgsConstructor
public class DossierMedicalControllerImpl implements DossierMedicalController {

    private final DossierMedicalService dossierService;
    private final PatientService patientService;

    @Override
    public void consulterDossier(Long idPatient) {
        var patient = patientService.findById(idPatient);
        if (patient == null) {
            throw new ValidationException("Patient introuvable : " + idPatient);
        }
        var dossier = dossierService.getDossierDuPatient(idPatient);

        System.out.println("==================== DOSSIER MÉDICAL ====================");
        System.out.println("Référence        : " + dossier.getNumeroDossier());
        System.out.println("Patient          : " + patient.getNomComplet() + " (" + patient.getAge() + " ans, " + patient.getSexe() + ")");
        System.out.println("Téléphone        : " + (patient.getTelephone() == null ? "—" : patient.getTelephone()));
        System.out.println("Email            : " + (patient.getEmail() == null ? "—" : patient.getEmail()));
        System.out.println("Mutuelle         : " + (patient.getMutuelle() == null ? "aucune" : patient.getMutuelle()));
        System.out.println("Dossier n°       : " + dossier.getIdDossier() + ", créé le " + dossier.getDateCreation());
        System.out.println("Médecin traitant : " + (dossier.getMedecinTraitant() == null ? "—" : dossier.getMedecinTraitant()));

        System.out.println("\n--- Antécédents ---");
        var antecedents = dossierService.listerAntecedentsDossier(dossier.getIdDossier());
        if (antecedents.isEmpty()) {
            System.out.println("(aucun)");
        }
        antecedents.forEach(a ->
                System.out.println("- [" + a.getIdDossierAntecedent() + "] " + a.getTypeAntecedent()
                        + " (" + a.getNiveauRisque() + ") : " + a.getDescriptionAntecedent()
                        + (a.getCommentaire() == null ? "" : " — " + a.getCommentaire())));

        System.out.println("\n--- Documents et radios ---");
        var documents = dossierService.listerDocuments(dossier.getIdDossier());
        if (documents.isEmpty()) {
            System.out.println("(aucun)");
        }
        documents.forEach(d ->
                System.out.println("- [" + d.getIdDocument() + "] " + d.getType() + " : " + d.getNomFichier()
                        + " (ajouté le " + d.getDateAjout() + ") -> " + d.getCheminFichier()));
        System.out.println("=========================================================");
    }

    @Override
    public boolean modifierMedecinTraitant(Long idPatient, String medecinTraitant) {
        return dossierService.modifierMedecinTraitant(idPatient, medecinTraitant);
    }

    @Override
    public Antecedent ajouterAntecedent(Long idPatient, TypeAntecedent type, String description) {
        var dossier = dossierService.getDossierDuPatient(idPatient);
        var assoc = dossierService.creerEtAssocierAntecedent(
                dossier.getIdDossier(), type, description, NiveauRisque.MODERE, null);
        return Antecedent.builder()
                .idAntecedent(assoc.getIdAntecedent())
                .idDossier(dossier.getIdDossier())
                .type(assoc.getTypeAntecedent())
                .libelle(assoc.getDescriptionAntecedent())
                .description(assoc.getDescriptionAntecedent())
                .build();
    }

    @Override
    public boolean supprimerAntecedent(Long idAntecedent) {
        return dossierService.supprimerDossierAntecedent(idAntecedent);
    }

    @Override
    public Document ajouterDocument(Long idPatient, TypeDocument type, File fichier) {
        var dossier = dossierService.getDossierDuPatient(idPatient);
        return dossierService.ajouterDocument(idPatient, dossier.getIdDossier(), type, fichier);
    }

    @Override
    public boolean supprimerDocument(Long idDocument) {
        return dossierService.supprimerDocument(idDocument);
    }
}