package ma.dentalPro.service.security.authorization.api;

import ma.dentalPro.domain.enums.RoleType;
import ma.dentalPro.dto.security.authentication.UserPrincipal;

public interface AccessControlService {

    void checkRole(UserPrincipal principal, RoleType... allowedRoles);

    boolean hasRole(UserPrincipal principal, RoleType role);

    void checkPrivilege(UserPrincipal principal, String privilege);
}