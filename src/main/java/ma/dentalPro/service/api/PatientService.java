package ma.dentalPro.service.api;

import java.util.List;
import ma.dentalPro.domain.HistoriqueAdministratif;
import ma.dentalPro.domain.PageResult;
import ma.dentalPro.domain.Patient;
import ma.dentalPro.domain.PatientRechercheCritere;
import ma.dentalPro.domain.RoleUtilisateur;

public interface PatientService {

    List<Patient> getPatientsSortedByName();

    Patient findById(Long idPatient);

    Patient save(Patient patient);

    boolean update(Patient patient);

    boolean delete(Patient patient);

    boolean deleteById(Long idPatient);

    boolean archiver(Long idPatient);

    boolean desarchiver(Long idPatient);

    boolean peutPrendreRendezVous(Long idPatient);

    List<Patient> findByNomLike(String nom);

    List<Patient> rechercher(String motCle);

    PageResult<Patient> rechercherPagine(PatientRechercheCritere critere);

    boolean rattacherMutuelle(Long idPatient, Long idMutuelle);

    List<HistoriqueAdministratif> getHistoriqueAdministratif(Long idPatient);

    void enregistrerActionAdministrative(Long idPatient, String action, String details, RoleUtilisateur role);
}