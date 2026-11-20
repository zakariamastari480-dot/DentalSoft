package ma.dentalPro.service.api;

import java.util.List;
import ma.dentalPro.domain.Mutuelle;

public interface MutuelleService {

    List<Mutuelle> getAll();

    Mutuelle findById(Long idMutuelle);

    Mutuelle save(Mutuelle mutuelle);

    boolean update(Mutuelle mutuelle);

    boolean deleteById(Long idMutuelle);
}
