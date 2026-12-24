package ma.dentalPro.service.security.authorization.impl;

import java.util.Arrays;
import java.util.Objects;
import ma.dentalPro.domain.enums.RoleType;
import ma.dentalPro.dto.security.authentication.UserPrincipal;
import ma.dentalPro.service.security.authorization.api.AccessControlService;
import ma.dentalPro.service.security.authorization.api.AccessDeniedException;

/**
 * Service central de contrôle des droits (BNF-01, RG-02, RG-03).
 * Vérifie systématiquement la session active, les rôles et les privilèges côté service métier.
 */
public class AccessControlServiceImpl implements AccessControlService {

    @Override
    public void checkRole(UserPrincipal principal, RoleType... allowedRoles) {
        if (principal == null || principal.role() == null) {
            throw new AccessDeniedException("Accès refusé : aucune session utilisateur authentifiée.");
        }
        if (allowedRoles == null || allowedRoles.length == 0) {
            return;
        }
        for (RoleType allowed : allowedRoles) {
            if (hasRole(principal, allowed)) {
                return;
            }
        }
        throw new AccessDeniedException(
                "Accès refusé pour le rôle " + principal.role()
                        + ". Rôles autorisés : " + Arrays.toString(allowedRoles));
    }

    @Override
    public boolean hasRole(UserPrincipal principal, RoleType role) {
        if (principal == null || principal.role() == null || role == null) {
            return false;
        }
        if (principal.role() == role) {
            return true;
        }
        // RG-02 : Médecin généralise Secrétaire pour les actions administratives / RDV
        return principal.role() == RoleType.MEDECIN && role == RoleType.SECRETAIRE;
    }

    @Override
    public void checkPrivilege(UserPrincipal principal, String privilege) {
        if (principal == null || principal.role() == null) {
            throw new AccessDeniedException("Accès refusé : aucune session utilisateur authentifiée.");
        }
        Objects.requireNonNull(privilege, "Le privilège à vérifier est obligatoire.");
        if (principal.privileges() == null || !principal.privileges().contains(privilege)) {
            throw new AccessDeniedException(
                    "Accès refusé : privilège requis manquant (" + privilege + ").");
        }
    }
}
