package ma.dentalPro.service.impl;

import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Data;
import ma.dentalPro.domain.Mutuelle;
import ma.dentalPro.repository.api.MutuelleRepo;
import ma.dentalPro.service.api.MutuelleService;
import ma.dentalPro.shared.ValidationException;
import ma.dentalPro.shared.Validator;

@Data @AllArgsConstructor
public class MutuelleServiceImpl implements MutuelleService {

    private final MutuelleRepo repo;

    void valider(Mutuelle mutuelle) {
        if (mutuelle == null) {
            throw new ValidationException("La mutuelle ne peut pas être null.");
        }
        Validator.required(mutuelle.getNom(), "Nom de la mutuelle");
        if (mutuelle.getTauxCouverture() == null
                || mutuelle.getTauxCouverture() < 0 || mutuelle.getTauxCouverture() > 100) {
            throw new ValidationException("Le taux de couverture doit être compris entre 0 et 100 %.");
        }
    }

    @Override
    public List<Mutuelle> getAll() {
        return repo.findAll();
    }

    @Override
    public Mutuelle findById(Long idMutuelle) {
        return repo.findById(idMutuelle);
    }

    @Override
    public Mutuelle save(Mutuelle mutuelle) {
        valider(mutuelle);
        return repo.save(mutuelle);
    }

    @Override
    public boolean update(Mutuelle mutuelle) {
        valider(mutuelle);
        return repo.update(mutuelle);
    }

    @Override
    public boolean deleteById(Long idMutuelle) {
        return repo.deleteById(idMutuelle);
    }
}
