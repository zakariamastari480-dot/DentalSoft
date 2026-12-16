package ma.dentalPro.repository.api.patient;

import ma.dentalPro.domain.patient.Mutuelle;
import ma.dentalPro.repository.api.CrudRepo;

/** Accès au référentiel des mutuelles. */
public interface MutuelleRepo extends CrudRepo<Mutuelle, Long> {

    /** Retourne la mutuelle portant ce code (insensible à la casse) ou null. */
    Mutuelle findByCode(String code);

    /** Nombre de patients rattachés à cette mutuelle. */
    long countPatients(Long idMutuelle);
}
