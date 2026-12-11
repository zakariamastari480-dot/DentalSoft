package ma.dentalPro.service.api.security;

import java.util.List;
import java.util.Optional;
import ma.dentalPro.domain.enums.RoleType;
import ma.dentalPro.dto.security.authentication.UserPrincipal;

public interface UserManagerService {

    record ManagedUserSummary(
            Long id,
            Long idCabinet,
            String nom,
            String prenom,
            String email,
            String login,
            boolean actif,
            List<RoleType> roles
    ) {}

    record CreateUserCommand(
            Long idCabinet,
            String nom,
            String prenom,
            String email,
            String login,
            String rawPassword,
            boolean actif,
            List<RoleType> roles
    ) {}

    record UpdateUserCommand(
            Long id,
            Long idCabinet,
            String nom,
            String prenom,
            String email,
            boolean actif
    ) {}

    List<ManagedUserSummary> listerComptes(UserPrincipal actor);

    Optional<ManagedUserSummary> trouverParId(UserPrincipal actor, Long userId);

    ManagedUserSummary creerCompte(UserPrincipal actor, CreateUserCommand command);

    ManagedUserSummary modifierCompte(UserPrincipal actor, UpdateUserCommand command);

    void changerEtatCompte(UserPrincipal actor, Long targetUserId, boolean actif);

    void assignerRoles(UserPrincipal actor, Long targetUserId, List<RoleType> roles);
}