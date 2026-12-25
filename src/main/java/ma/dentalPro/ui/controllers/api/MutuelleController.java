package ma.dentalPro.ui.controllers.api;

import ma.dentalPro.domain.Mutuelle;

/**
 * Contrat des opérations exposées par un contrôleur de mutuelles.
 */
public interface MutuelleController {

    void afficherMutuelles();

    Mutuelle save(Mutuelle mutuelle);

    boolean update(Mutuelle mutuelle);

    boolean delete(Long idMutuelle);
}
