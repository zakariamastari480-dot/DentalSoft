package ma.dentalPro.repository.api.cabinet;

import java.util.Optional;
import ma.dentalPro.domain.cabinet.Cabinet;

public interface CabinetDao {
    Optional<Cabinet> findById(Long idCabinet);
    Optional<Cabinet> findFirst();
    Cabinet save(Cabinet cabinet);
    Cabinet update(Cabinet cabinet);
}