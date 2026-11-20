package ma.dentalPro.ui.controllers.console;

import lombok.AllArgsConstructor;
import lombok.Data;
import ma.dentalPro.domain.Mutuelle;
import ma.dentalPro.service.api.MutuelleService;
import ma.dentalPro.ui.controllers.api.MutuelleController;

@Data
@AllArgsConstructor
public class MutuelleControllerImpl implements MutuelleController {

    private final MutuelleService service;

    @Override
    public void afficherMutuelles() {
        var mutuelles = service.getAll();
        if (mutuelles.isEmpty()) {
            System.out.println("(aucune mutuelle)");
            return;
        }
        mutuelles.forEach(m ->
                System.out.println("- [" + m.getIdMutuelle() + "] " + m.getNom()
                        + " : couverture " + m.getTauxCouverture() + " %"));
    }

    @Override
    public Mutuelle save(Mutuelle mutuelle) {
        return service.save(mutuelle);
    }

    @Override
    public boolean update(Mutuelle mutuelle) {
        return service.update(mutuelle);
    }

    @Override
    public boolean delete(Long idMutuelle) {
        return service.deleteById(idMutuelle);
    }
}
