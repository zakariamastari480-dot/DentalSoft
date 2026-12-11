package ma.dentalPro.repository.api.security;

import java.util.List;
import java.util.Optional;
import ma.dentalPro.domain.enums.RoleType;
import ma.dentalPro.service.api.security.UserManagerService.ManagedUserSummary;

public interface UserManagerDao {

    List<ManagedUserSummary> findAll();

    Optional<ManagedUserSummary> findById(Long userId);

    boolean existsByLogin(String login);

    boolean existsByEmail(String email);

    Long insertUser(
            Long idCabinet,
            String nom,
            String prenom,
            String email,
            String login,
            String passwordHash,
            boolean actif
    );

    void updateUser(
            Long userId,
            Long idCabinet,
            String nom,
            String prenom,
            String email,
            boolean actif
    );

    void updateActif(Long userId, boolean actif);

    void replaceUserRoles(Long userId, List<RoleType> roles);

    long countActiveAdminsExcluding(Long excludedUserId);
}