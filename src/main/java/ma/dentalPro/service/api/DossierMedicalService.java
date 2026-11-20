package ma.dentalPro.service.api;

import java.io.File;
import java.util.List;
import ma.dentalPro.domain.Antecedent;
import ma.dentalPro.domain.Document;
import ma.dentalPro.domain.DossierMedical;
import ma.dentalPro.domain.TypeAntecedent;
import ma.dentalPro.domain.TypeDocument;

public interface DossierMedicalService {

    /** Retourne le dossier du patient (créé automatiquement avec le patient). */
    DossierMedical getDossierDuPatient(Long idPatient);

    boolean modifierMedecinTraitant(Long idPatient, String medecinTraitant);

    // ---- antécédents ----
    Antecedent ajouterAntecedent(Long idDossier, TypeAntecedent type, String description);

    boolean modifierAntecedent(Antecedent antecedent);

    boolean supprimerAntecedent(Long idAntecedent);

    List<Antecedent> listerAntecedents(Long idDossier);

    // ---- documents et radios ----
    Document ajouterDocument(Long idPatient, Long idDossier, TypeDocument type, File fichier);

    boolean supprimerDocument(Long idDocument);

    List<Document> listerDocuments(Long idDossier);

    /** Supprime les fichiers physiques d'un patient (à appeler avant la suppression du patient). */
    void supprimerFichiersDuPatient(Long idPatient);
}
