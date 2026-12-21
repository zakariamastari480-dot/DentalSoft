package ma.dentalPro.service.api.cabinet;

import ma.dentalPro.domain.cabinet.Cabinet;

import java.util.Optional;

public abstract class CabinetService {
    public abstract Optional<Cabinet> getCabinetActuel();

    public abstract Cabinet enregistrerOuMettreAJour(Cabinet cabinet);
}
