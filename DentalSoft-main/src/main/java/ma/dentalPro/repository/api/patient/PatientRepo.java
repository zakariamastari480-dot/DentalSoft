package ma.dentalPro.repository.api.patient;

import java.util.List;
import ma.dentalPro.domain.patient.Patient;
import ma.dentalPro.dto.patient.request.PatientSearchRequest;
import ma.dentalPro.repository.api.CrudRepo;

public interface PatientRepo extends CrudRepo<Patient, Long>
{


    List<Patient> findByNomLike(String mc);

    /** Nombre total de patients correspondant aux critères (sans pagination). */
    long count(PatientSearchRequest criteres);

    /** Une page de patients : filtre, tri et LIMIT/OFFSET sont exécutés par MySQL. */
    List<Patient> search(PatientSearchRequest criteres, int offset, int limit);

    /** Change uniquement l'état d'archivage d'un patient (colonne patients.archive). */
    boolean updateArchive(Long idPatient, boolean archive);

    /** Attache (ou détache si idMutuelle est null) la mutuelle d'un patient. */
    boolean updateMutuelle(Long idPatient, Long idMutuelle, String nomMutuelle, String numeroAssurance);
}