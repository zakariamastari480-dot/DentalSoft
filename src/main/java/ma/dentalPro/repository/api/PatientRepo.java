package ma.dentalPro.repository.api;

import java.util.List;
import ma.dentalPro.domain.PageResult;
import ma.dentalPro.domain.Patient;
import ma.dentalPro.domain.PatientRechercheCritere;

public interface PatientRepo extends CrudRepo<Patient, Long> {
    List<Patient> findByNomLike(String mc);
    List<Patient> rechercher(String motCle);
    PageResult<Patient> rechercherPagine(PatientRechercheCritere critere);
    boolean updateMutuelle(Long idPatient, Long idMutuelle);
    boolean archiver(Long idPatient);
    boolean desarchiver(Long idPatient);
}