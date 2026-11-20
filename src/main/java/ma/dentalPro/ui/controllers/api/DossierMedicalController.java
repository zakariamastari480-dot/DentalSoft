package ma.dentalPro.ui.controllers.api;

import java.io.File;
import ma.dentalPro.domain.Antecedent;
import ma.dentalPro.domain.Document;
import ma.dentalPro.domain.TypeAntecedent;
import ma.dentalPro.domain.TypeDocument;

/**
 * Contrat des opérations exposées par le contrôleur du dossier médical (toutes basées sur l'id du patient).
 */
public interface DossierMedicalController {

    /** Cas d'utilisation « Consulter le dossier médical ». */
    void consulterDossier(Long idPatient);

    boolean modifierMedecinTraitant(Long idPatient, String medecinTraitant);

    Antecedent ajouterAntecedent(Long idPatient, TypeAntecedent type, String description);

    boolean supprimerAntecedent(Long idAntecedent);

    Document ajouterDocument(Long idPatient, TypeDocument type, File fichier);

    boolean supprimerDocument(Long idDocument);
}
