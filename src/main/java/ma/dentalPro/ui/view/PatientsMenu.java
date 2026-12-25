package ma.dentalPro.ui.view;

import java.io.File;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Scanner;
import ma.dentalPro.config.ApplicationContext;
import ma.dentalPro.domain.Mutuelle;
import ma.dentalPro.domain.Patient;
import ma.dentalPro.domain.Sexe;
import ma.dentalPro.domain.TypeAntecedent;
import ma.dentalPro.domain.TypeDocument;
import ma.dentalPro.shared.RepositoryException;
import ma.dentalPro.shared.ValidationException;
import ma.dentalPro.ui.controllers.api.DossierMedicalController;
import ma.dentalPro.ui.controllers.api.MutuelleController;
import ma.dentalPro.ui.controllers.api.PatientController;

/**
 * Menu console du module « Patients et dossier médical ».
 * Pour tester : exécuter la méthode main de cette classe.
 * Plus tard, ce menu sera branché dans le menu principal commun à toute l'équipe.
 */
public class PatientsMenu {

    private final PatientController patients;
    private final MutuelleController mutuelles;
    private final DossierMedicalController dossiers;
    private final Scanner in = new Scanner(System.in);

    public PatientsMenu() {
        var contexte = ApplicationContext.getInstance();
        this.patients = contexte.getBean(PatientController.class);
        this.mutuelles = contexte.getBean(MutuelleController.class);
        this.dossiers = contexte.getBean(DossierMedicalController.class);
    }

    public static void main(String[] args) {
        new PatientsMenu().demarrer();
    }

    public void demarrer() {
        var continuer = true;
        while (continuer) {
            System.out.println("""

                    ========== PATIENTS ET DOSSIER MÉDICAL ==========
                     1. Lister les patients
                     2. Rechercher un patient
                     3. Ajouter un patient (le dossier médical est créé automatiquement)
                     4. Modifier un patient
                     5. Supprimer un patient
                     6. Gérer les mutuelles
                     7. Rattacher / détacher une mutuelle à un patient
                     8. Définir la photo d'un patient
                     9. Consulter le dossier médical d'un patient
                    10. Gérer le dossier (médecin traitant, antécédents, documents)
                     0. Quitter
                    """);
            var choix = lireTexte("Votre choix");
            try {
                switch (choix) {
                    case "1" -> patients.getAllPatients();
                    case "2" -> patients.rechercher(lireTexte("Mot-clé (nom, prénom, téléphone, email)"));
                    case "3" -> ajouterPatient();
                    case "4" -> modifierPatient();
                    case "5" -> supprimerPatient();
                    case "6" -> menuMutuelles();
                    case "7" -> rattacherMutuelle();
                    case "8" -> definirPhoto();
                    case "9" -> dossiers.consulterDossier(lireId("Id du patient"));
                    case "10" -> menuDossier();
                    case "0" -> continuer = false;
                    default -> System.out.println("Choix invalide.");
                }
            } catch (ValidationException e) {
                System.err.println("[DONNÉE INVALIDE] " + e.getMessage());
            } catch (RepositoryException e) {
                System.err.println(e.getSummary());
            }
        }
        System.out.println("Au revoir.");
    }

    // ---------------------------------------------------------------- patients

    private void ajouterPatient() {
        var patient = new Patient();
        saisirPatient(patient);
        var cree = patients.save(patient);
        System.out.println("[SUCCÈS] Patient créé : id=" + cree.getIdPatient() + ", âge=" + cree.getAge()
                + " ans. Son dossier médical a été créé automatiquement.");
    }

    private void modifierPatient() {
        var patient = patients.findById(lireId("Id du patient à modifier"));
        if (patient == null) {
            System.out.println("Patient introuvable.");
            return;
        }
        System.out.println("(Appuyez sur Entrée pour garder la valeur actuelle)");
        saisirPatient(patient);
        System.out.println(patients.update(patient) ? "[SUCCÈS] Patient modifié." : "[ÉCHEC] Modification impossible.");
    }

    /** Saisie des champs ; si le patient existe déjà, Entrée garde l'ancienne valeur. */
    private void saisirPatient(Patient p) {
        p.setNom(lireOuGarder("Nom", p.getNom()));
        p.setPrenom(lireOuGarder("Prénom", p.getPrenom()));
        p.setDateNaissance(lireDate("Date de naissance (AAAA-MM-JJ)", p.getDateNaissance()));
        var sexe = lireOuGarder("Sexe (M/F)", p.getSexe() == null ? null : p.getSexe().name());
        p.setSexe(sexe == null || sexe.isBlank() ? null : parseSexe(sexe));
        p.setEmail(videEnNull(lireOuGarder("Email (facultatif)", p.getEmail())));
        p.setTelephone(videEnNull(lireOuGarder("Téléphone (facultatif)", p.getTelephone())));
    }

    private void supprimerPatient() {
        var id = lireId("Id du patient à supprimer");
        if (!confirmer("Supprimer ce patient ET son dossier médical, ses antécédents et ses documents ?")) {
            return;
        }
        System.out.println(patients.delete(id) ? "[SUCCÈS] Patient supprimé." : "[ÉCHEC] Patient introuvable.");
    }

    private void rattacherMutuelle() {
        var idPatient = lireId("Id du patient");
        System.out.println("Mutuelles disponibles :");
        mutuelles.afficherMutuelles();
        var saisie = lireTexte("Id de la mutuelle (vide = aucune mutuelle)");
        Long idMutuelle = saisie.isBlank() ? null : parseId(saisie);
        System.out.println(patients.rattacherMutuelle(idPatient, idMutuelle)
                ? "[SUCCÈS] Mutuelle mise à jour." : "[ÉCHEC] Patient introuvable.");
    }

    private void definirPhoto() {
        var id = lireId("Id du patient");
        var chemin = lireTexte("Chemin complet de la photo (ex : C:\\photos\\hind.jpg)");
        System.out.println(patients.definirPhoto(id, new File(chemin))
                ? "[SUCCÈS] Photo enregistrée." : "[ÉCHEC] Photo non enregistrée.");
    }

    // ---------------------------------------------------------------- mutuelles

    private void menuMutuelles() {
        mutuelles.afficherMutuelles();
        var choix = lireTexte("a = ajouter, m = modifier, s = supprimer, Entrée = retour");
        switch (choix.toLowerCase()) {
            case "a" -> {
                var m = mutuelles.save(Mutuelle.builder()
                        .nom(lireTexte("Nom"))
                        .tauxCouverture(lireTaux(null)).build());
                System.out.println("[SUCCÈS] Mutuelle créée : id=" + m.getIdMutuelle());
            }
            case "m" -> {
                var m = Mutuelle.builder()
                        .idMutuelle(lireId("Id de la mutuelle"))
                        .nom(lireTexte("Nouveau nom"))
                        .tauxCouverture(lireTaux(null)).build();
                System.out.println(mutuelles.update(m) ? "[SUCCÈS] Mutuelle modifiée." : "[ÉCHEC] Mutuelle introuvable.");
            }
            case "s" -> System.out.println(mutuelles.delete(lireId("Id de la mutuelle"))
                    ? "[SUCCÈS] Mutuelle supprimée." : "[ÉCHEC] Mutuelle introuvable.");
            default -> { }
        }
    }

    // ---------------------------------------------------------------- dossier médical

    private void menuDossier() {
        var idPatient = lireId("Id du patient");
        dossiers.consulterDossier(idPatient);
        var choix = lireTexte("1 = médecin traitant, 2 = ajouter antécédent, 3 = supprimer antécédent, "
                + "4 = ajouter document/radio, 5 = supprimer document, Entrée = retour");
        switch (choix) {
            case "1" -> System.out.println(dossiers.modifierMedecinTraitant(idPatient, lireTexte("Médecin traitant"))
                    ? "[SUCCÈS] Médecin traitant enregistré." : "[ÉCHEC]");
            case "2" -> {
                var type = lireEnum(TypeAntecedent.class, "Type");
                var a = dossiers.ajouterAntecedent(idPatient, type, lireTexte("Description"));
                System.out.println("[SUCCÈS] Antécédent ajouté : id=" + a.getIdAntecedent());
            }
            case "3" -> System.out.println(dossiers.supprimerAntecedent(lireId("Id de l'antécédent"))
                    ? "[SUCCÈS] Antécédent supprimé." : "[ÉCHEC] Antécédent introuvable.");
            case "4" -> {
                var type = lireEnum(TypeDocument.class, "Type");
                var fichier = new File(lireTexte("Chemin complet du fichier"));
                var d = dossiers.ajouterDocument(idPatient, type, fichier);
                System.out.println("[SUCCÈS] Document ajouté : id=" + d.getIdDocument() + " -> " + d.getCheminFichier());
            }
            case "5" -> System.out.println(dossiers.supprimerDocument(lireId("Id du document"))
                    ? "[SUCCÈS] Document supprimé." : "[ÉCHEC] Document introuvable.");
            default -> { }
        }
    }

    // ---------------------------------------------------------------- saisie

    private String lireTexte(String question) {
        System.out.print(question + " : ");
        return in.nextLine().trim();
    }

    /** Si le champ est déjà rempli, Entrée le conserve. */
    private String lireOuGarder(String question, String actuelle) {
        var invite = actuelle == null ? question : question + " [" + actuelle + "]";
        var saisie = lireTexte(invite);
        return saisie.isEmpty() ? actuelle : saisie;
    }

    private static String videEnNull(String s) {
        return s == null || s.isBlank() ? null : s;
    }

    private Long lireId(String question) {
        return parseId(lireTexte(question));
    }

    private static Long parseId(String texte) {
        try {
            return Long.parseLong(texte.trim());
        } catch (NumberFormatException e) {
            throw new ValidationException("Identifiant invalide : « " + texte + " » (un nombre est attendu).");
        }
    }

    private Double lireTaux(Double actuel) {
        var texte = lireTexte("Taux de couverture en % (0 à 100)");
        try {
            return Double.parseDouble(texte.replace(',', '.'));
        } catch (NumberFormatException e) {
            throw new ValidationException("Le taux doit être un nombre (ex : 70).");
        }
    }

    private LocalDate lireDate(String question, LocalDate actuelle) {
        var saisie = lireTexte(actuelle == null ? question : question + " [" + actuelle + "]");
        if (saisie.isEmpty()) {
            return actuelle;
        }
        try {
            return LocalDate.parse(saisie);
        } catch (DateTimeParseException e) {
            throw new ValidationException("Date invalide : utilisez le format AAAA-MM-JJ (ex : 2001-05-20).");
        }
    }

    private static Sexe parseSexe(String texte) {
        try {
            return Sexe.valueOf(texte.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new ValidationException("Sexe invalide : tapez M ou F.");
        }
    }

    private <E extends Enum<E>> E lireEnum(Class<E> classe, String question) {
        var valeurs = java.util.Arrays.toString(classe.getEnumConstants());
        var saisie = lireTexte(question + " " + valeurs);
        try {
            return Enum.valueOf(classe, saisie.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new ValidationException("Valeur invalide. Choisissez parmi : " + valeurs);
        }
    }

    private boolean confirmer(String message) {
        return lireTexte(message + " (o/n)").equalsIgnoreCase("o");
    }
}
