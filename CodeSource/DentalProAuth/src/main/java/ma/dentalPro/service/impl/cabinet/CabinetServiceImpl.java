package ma.dentalPro.service.impl.cabinet;

import java.util.Objects;
import java.util.Optional;
import ma.dentalPro.domain.cabinet.Cabinet;
import ma.dentalPro.domain.enums.RoleType;
import ma.dentalPro.repository.api.cabinet.CabinetDao;
import ma.dentalPro.service.api.cabinet.CabinetService;
import ma.dentalPro.service.security.authentication.api.AuthService;
import ma.dentalPro.service.security.authorization.api.AccessControlService;

public class CabinetServiceImpl extends CabinetService {

    private final CabinetDao cabinetDao;
    private final AuthService authService;
    private final AccessControlService accessControlService;

    public CabinetServiceImpl(CabinetDao cabinetDao) {
        this(cabinetDao, null, null);
    }

    public CabinetServiceImpl(
            CabinetDao cabinetDao,
            AuthService authService,
            AccessControlService accessControlService
    ) {
        this.cabinetDao = Objects.requireNonNull(cabinetDao, "cabinetDao est obligatoire");
        this.authService = authService;
        this.accessControlService = accessControlService;
    }

    @Override
    public Optional<Cabinet> getCabinetActuel() {
        return cabinetDao.findFirst();
    }

    @Override
    public Cabinet enregistrerOuMettreAJour(Cabinet cabinet) {
        // BNF-01 / BF-07 : la modification des paramètres du cabinet unique est réservée à l'Administrateur
        if (authService != null && accessControlService != null) {
            accessControlService.checkRole(authService.getCurrentPrincipal(), RoleType.ADMIN);
        }
        Objects.requireNonNull(cabinet, "cabinet est obligatoire");
        if (cabinet.getNom() == null || cabinet.getNom().isBlank()) {
            throw new IllegalArgumentException("Le nom du cabinet est obligatoire.");
        }
        if (cabinet.getAdresse() == null || cabinet.getAdresse().isBlank()) {
            throw new IllegalArgumentException("L'adresse du cabinet est obligatoire.");
        }

        // CA-07 : cabinet unique en V1.0 (toujours mettre à jour l'unique enregistrement s'il existe)
        Optional<Cabinet> existing = cabinetDao.findFirst();
        if (existing.isPresent()) {
            cabinet.setIdCabinet(existing.get().getIdCabinet());
            return cabinetDao.update(cabinet);
        }
        cabinet.setIdCabinet(null);
        return cabinetDao.save(cabinet);
    }
}
