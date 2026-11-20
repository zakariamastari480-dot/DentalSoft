package ma.dentalPro;

import java.time.LocalDate;
import java.util.UUID;
import ma.dentalPro.config.ApplicationContext;
import ma.dentalPro.domain.Patient;
import ma.dentalPro.domain.Sexe;
import ma.dentalPro.service.api.PatientService;
import ma.dentalPro.shared.RepositoryException;
import ma.dentalPro.shared.ValidationException;
import ma.dentalPro.ui.controllers.api.PatientController;
import ma.dentalPro.ui.view.PatientFrame;

public class App {

    public static void main(String[] args) {
        var context = ApplicationContext.getInstance();
        var myController = context.getBean(PatientController.class);
        var patientService = context.getBean(PatientService.class);

        // Suffixe unique pour eviter les doublons sur la colonne nom
        String suffix = "_" + UUID.randomUUID().toString().substring(0, 4);

        try {
            var patient1 = myController.save(Patient.builder()
                    .nom("Hind" + suffix)
                    .prenom("Test")
                    .age(29)
                    .sexe(Sexe.F)
                    .dateNaissance(LocalDate.now().minusYears(29))
                    .build());
            System.out.printf(
                    "[SUCCES] Patient cree : id=%d, nom=%s, age=%d%n",
                    patient1.getIdPatient(),
                    patient1.getNom(),
                    patient1.getAge()
            );

            var patient2 = myController.save(Patient.builder()
                    .nom("Anis" + suffix)
                    .prenom("Test")
                    .age(34)
                    .sexe(Sexe.M)
                    .dateNaissance(LocalDate.now().minusYears(34))
                    .build());
            System.out.printf(
                    "[SUCCES] Patient cree : id=%d, nom=%s, age=%d%n",
                    patient2.getIdPatient(),
                    patient2.getNom(),
                    patient2.getAge()
            );

            patient1.setNom("Rayane" + suffix);
            patient1.setAge(23);
            var modificationReussie = myController.update(patient1);
            System.out.printf(
                    "[%s] Mise a jour du patient id=%d%n",
                    modificationReussie ? "SUCCES" : "ECHEC",
                    patient1.getIdPatient()
            );

            var suppressionReussie = myController.delete(patient2.getIdPatient());
            System.out.printf(
                    "[%s] Suppression du patient id=%d%n",
                    suppressionReussie ? "SUCCES" : "ECHEC",
                    patient2.getIdPatient()
            );

            System.out.println("\nListe actuelle des patients :");
            myController.getAllPatients();

        } catch (RepositoryException e) {
            System.err.println(e.getSummary());
        } catch (ValidationException e) {
            System.err.println("[DONNEE INVALIDE] " + e.getMessage());
        }

        // Lancement de l'interface graphique Swing
        PatientFrame.afficher(patientService);
    }
}