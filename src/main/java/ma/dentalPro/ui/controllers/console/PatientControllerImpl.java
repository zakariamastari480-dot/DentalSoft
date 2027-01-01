package ma.dentalPro.ui.controllers.console;

import java.io.File;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Data;
import ma.dentalPro.domain.Patient;
import ma.dentalPro.service.api.PatientService;
import ma.dentalPro.ui.controllers.api.PatientController;

@Data
@AllArgsConstructor
public class PatientControllerImpl implements PatientController {

    private final PatientService service;

    @Override
    public void getAllPatients() {
        System.out.println("Call for Patient Controller to show result in console");
        afficher(service.getPatientsSortedByName());
    }

    @Override
    public void rechercher(String motCle) {
        afficher(service.rechercher(motCle));
    }

    private void afficher(List<Patient> patients) {
        if (patients.isEmpty()) {
            System.out.println("(aucun patient)");
            return;
        }
        patients.forEach(patient ->
                System.out.println("- [" + patient.getIdPatient() + "] "
                        + patient.getNomComplet()
                        + " âgé de " + patient.getAge() + " ans"));
    }

    @Override
    public Patient save(Patient patient) {
        return service.save(patient);
    }

    @Override
    public boolean update(Patient patient) {
        return service.update(patient);
    }

    @Override
    public boolean delete(Patient patient) {
        return service.delete(patient);
    }

    @Override
    public boolean delete(Long idPatient) {
        return service.deleteById(idPatient);
    }

    @Override
    public List<Patient> findByNomLike(String nom) {
        return service.findByNomLike(nom);
    }

    @Override
    public Patient findById(Long idPatient) {
        return service.findById(idPatient);
    }

    @Override
    public boolean rattacherMutuelle(Long idPatient, Long idMutuelle) {
        return service.rattacherMutuelle(idPatient, idMutuelle);
    }

    @Override
    public boolean definirPhoto(Long idPatient, File photo) {
        return false;
    }

    @Override
    public boolean archiver(Long idPatient) {
        return service.archiver(idPatient);
    }

    @Override
    public boolean desarchiver(Long idPatient) {
        return service.desarchiver(idPatient);
    }
}