package ma.dentalPro.ui.controllers.api;

import java.io.File;
import java.util.List;
import ma.dentalPro.domain.Patient;

/**
 * Contrat des opérations exposées par un contrôleur de patients.
 */
public interface PatientController {

    void getAllPatients();

    Patient save(Patient patient);

    boolean update(Patient patient);

    boolean delete(Patient patient);

    boolean delete(Long idPatient);

    List<Patient> findByNomLike(String nom);

    Patient findById(Long idPatient);

    /** Affiche les patients correspondant au mot-clé (nom, prénom, téléphone ou email). */
    void rechercher(String motCle);

    boolean rattacherMutuelle(Long idPatient, Long idMutuelle);

    boolean definirPhoto(Long idPatient, File photo);
    boolean archiver(Long idPatient);

    boolean desarchiver(Long idPatient);
}
