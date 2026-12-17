package ma.dentalPro.service.impl.cabinet;

import java.util.Objects;
import java.util.Optional;
import ma.dentalPro.domain.cabinet.Cabinet;
import ma.dentalPro.repository.api.cabinet.CabinetDao;
import ma.dentalPro.service.api.cabinet.CabinetService;

public class CabinetServiceImpl extends CabinetService {

    private final CabinetDao cabinetDao;

    public CabinetServiceImpl(CabinetDao cabinetDao) {
        this.cabinetDao = Objects.requireNonNull(cabinetDao, "cabinetDao ne doit pas etre nul");
    }

    @Override
    public Optional<Cabinet> getCabinetActuel() {
        return cabinetDao.findCurrentCabinet();
    }

    @Override
    public Cabinet enregistrerOuMettreAJour(Cabinet cabinet) {
        if (cabinet == null || cabinet.getNom() == null || cabinet.getNom().isBlank()) {
            throw new IllegalArgumentException("Le nom du cabinet est obligatoire");
        }
        if (cabinet.getIdCabinet() == null) {
            return cabinetDao.save(cabinet);
        }
        return cabinetDao.update(cabinet);
    }
}