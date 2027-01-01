package ma.dentalPro.service.security.session.impl;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import ma.dentalPro.domain.enums.RoleType;
import ma.dentalPro.dto.security.authentication.UserPrincipal;
import ma.dentalPro.service.security.authentication.api.AuthService;
import ma.dentalPro.service.security.session.api.SessionAccessApi;

public class SessionAccessApiImpl implements SessionAccessApi {

    private final AuthService authService;

    public SessionAccessApiImpl(AuthService authService) {
        this.authService = Objects.requireNonNull(authService, "authService ne doit pas être nul");
    }

    @Override
    public UserPrincipal getCurrentUser() {
        return authService.getCurrentPrincipal();
    }

    @Override
    public boolean isAuthenticated() {
        return authService.getCurrentPrincipal() != null;
    }

    @Override
    public LocalDateTime getSessionStartedAt() {
        UserPrincipal current = authService.getCurrentPrincipal();
        return current != null ? current.sessionStartedAt() : null;
    }

    @Override
    public RoleType getCurrentRole() {
        UserPrincipal current = authService.getCurrentPrincipal();
        return current != null ? current.role() : null;
    }

    @Override
    public boolean hasRole(RoleType role) {
        if (role == null) {
            return false;
        }
        return role.equals(getCurrentRole());
    }

    @Override
    public boolean hasAnyRole(RoleType... roles) {
        if (roles == null || roles.length == 0) {
            return false;
        }
        RoleType currentRole = getCurrentRole();
        if (currentRole == null) {
            return false;
        }
        for (RoleType role : roles) {
            if (currentRole.equals(role)) {
                return true;
            }
        }
        return false;
    }

    @Override
    public List<String> getPrivileges() {
        UserPrincipal current = authService.getCurrentPrincipal();
        if (current == null || current.privileges() == null) {
            return List.of();
        }
        return List.copyOf(current.privileges());
    }

    @Override
    public boolean hasPrivilege(String privilege) {
        if (privilege == null || privilege.isBlank()) {
            return false;
        }
        return getPrivileges().contains(privilege);
    }

    @Override
    public void requireRole(RoleType... allowedRoles) {
        if (!isAuthenticated()) {
            throw new SecurityException("Aucune session utilisateur active.");
        }
        if (!hasAnyRole(allowedRoles)) {
            throw new SecurityException("Accès refusé pour le rôle : " + getCurrentRole());
        }
    }

    @Override
    public void requirePrivilege(String privilege) {
        if (!isAuthenticated()) {
            throw new SecurityException("Aucune session utilisateur active.");
        }
        if (!hasPrivilege(privilege)) {
            throw new SecurityException("Privilège requis manquant : " + privilege);
        }
    }

    @Override
    public boolean isCurrentUserMedecin() {
        return hasRole(RoleType.MEDECIN);
    }

    @Override
    public UserPrincipal getCurrentMedecin() {
        UserPrincipal current = authService.getCurrentPrincipal();
        if (current != null && RoleType.MEDECIN.equals(current.role())) {
            return current;
        }
        return null;
    }
}