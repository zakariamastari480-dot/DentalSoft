package ma.dentalPro.service.shared.security;

import ma.dentalPro.domain.enums.RoleType;
import ma.dentalPro.service.security.authentication.api.AuthService;
import ma.dentalPro.service.shared.exception.ServiceException;

/** Contrôle d'accès par rôle pour les données cliniques (BF-09, BF-12). */
public class AccessControl {

    private final AuthService authService;

    public AccessControl(AuthService authService) {
        if (authService == null) throw new ServiceException("Le service d'authentification est obligatoire");
        this.authService = authService;
    }

    public RoleType currentRole() {
        var principal = authService.getCurrentPrincipal();
        return principal == null ? null : principal.role();
    }

    /** Médecin uniquement (matrice des autorisations). */
    public boolean canAccessClinicalData() {
        var role = currentRole();
        return role == RoleType.MEDECIN;
    }

    /** RG-03 et matrice : session obligatoire, patients réservés au médecin et à la secrétaire. */
    public void requirePatientAccess() {
        var role = currentRole();
        if (role == null) throw new ServiceException("Session expirée : reconnectez-vous");
        if (role == RoleType.ADMIN) {
            throw new ServiceException("L'administrateur n'a pas accès aux patients");
        }
    }

    /** Refuse l'action si l'utilisateur n'a pas accès aux données cliniques. */
    public void requireClinicalAccess(String action) {
        if (authService.getCurrentPrincipal() == null) {
            throw new ServiceException("Session expirée : reconnectez-vous");
        }
        if (!canAccessClinicalData()) {
            throw new ServiceException("Action réservée au médecin : " + action);
        }
    }
}