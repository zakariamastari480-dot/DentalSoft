package ma.dentalPro.repository.api;

import java.util.List;
import ma.dentalPro.domain.Patient;

public interface PatientRepo extends CrudRepo<Patient, Long>
{
    List<Patient> findByNomLike(String mc);

    /** Recherche par nom, prénom, téléphone ou email. */
    List<Patient> rechercher(String motCle);

    /** Rattache une mutuelle au patient (idMutuelle == null : détache). */
    boolean updateMutuelle(Long idPatient, Long idMutuelle);
}
