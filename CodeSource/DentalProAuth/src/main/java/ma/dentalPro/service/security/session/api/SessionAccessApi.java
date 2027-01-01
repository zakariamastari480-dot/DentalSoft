package ma.dentalPro.service.security.session.api;

import java.time.LocalDateTime;
import java.util.List;
import ma.dentalPro.domain.enums.RoleType;
import ma.dentalPro.dto.security.authentication.UserPrincipal;

public interface SessionAccessApi {

    UserPrincipal getCurrentUser();

    boolean isAuthenticated();

    LocalDateTime getSessionStartedAt();

    RoleType getCurrentRole();

    boolean hasRole(RoleType role);

    boolean hasAnyRole(RoleType... roles);

    List<String> getPrivileges();

    boolean hasPrivilege(String privilege);

    void requireRole(RoleType... allowedRoles);

    void requirePrivilege(String privilege);

    boolean isCurrentUserMedecin();

    UserPrincipal getCurrentMedecin();
}