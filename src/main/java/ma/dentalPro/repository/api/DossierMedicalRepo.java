package ma.dentalPro.repository.api;

import ma.dentalPro.domain.DossierMedical;

public interface DossierMedicalRepo extends CrudRepo<DossierMedical, Long>
{
    /** Retourne le dossier du patient, ou null s'il n'existe pas. */
    DossierMedical findByPatientId(Long idPatient);
}
