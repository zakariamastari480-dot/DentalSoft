package ma.dentalPro.service.patient.api;

import java.util.List;
import ma.dentalPro.domain.patient.Mutuelle;
import ma.dentalPro.dto.patient.response.MutuelleDto;

/** Cas d'utilisation du référentiel des mutuelles. */
public interface MutuelleService {

    List<MutuelleDto> findAll();

    MutuelleDto findById(Long idMutuelle);

    MutuelleDto save(MutuelleDto mutuelle);

    boolean update(MutuelleDto mutuelle);

    /** Refuse la suppression tant que des patients sont rattachés à la mutuelle. */
    boolean deleteById(Long idMutuelle);

    /**
     * Retourne la mutuelle de l'identifiant donné, ou null si aucun identifiant
     * n'est fourni. Lève une ServiceException si l'identifiant est inconnu.
     */
    Mutuelle resolve(Long idMutuelle);
}
