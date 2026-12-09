package ma.dentalPro.service.api;

import java.io.File;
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

public interface DossierMedicalService {

    DossierMedical getDossierDuPatient(Long idPatient);

    boolean modifierMedecinTraitant(Long idPatient, String medecinTraitant);

    // Antécédents avec niveau de risque et commentaire propre au dossier (BF-13)
    List<Antecedent> listerReferentielAntecedents();

    List<DossierAntecedent> listerAntecedentsDossier(Long idDossier);

    DossierAntecedent ajouterAntecedentAuDossier(Long idDossier, Long idAntecedent,
                                                 NiveauRisque niveauRisque, String commentaire);

    DossierAntecedent creerEtAssocierAntecedent(Long idDossier, TypeAntecedent type, String description,
                                                NiveauRisque niveauRisque, String commentaire);

    boolean modifierDossierAntecedent(DossierAntecedent item);

    boolean supprimerDossierAntecedent(Long idDossierAntecedent);

    // Documents et radios
    Document ajouterDocument(Long idPatient, Long idDossier, TypeDocument type, File fichier);

    boolean supprimerDocument(Long idDocument);

    List<Document> listerDocuments(Long idDossier);

    void supprimerFichiersDuPatient(Long idPatient);

    // Historique des consultations (lecture seule ; observations réservées au MEDECIN)
    List<ConsultationHistoriqueDTO> getHistoriqueConsultations(Long idPatient, RoleUtilisateur role);
}