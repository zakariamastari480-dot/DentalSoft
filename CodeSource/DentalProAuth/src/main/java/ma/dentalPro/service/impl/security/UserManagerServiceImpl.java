package ma.dentalPro.service.impl.security;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import ma.dentalPro.domain.enums.RoleType;
import ma.dentalPro.dto.security.authentication.UserPrincipal;
import ma.dentalPro.repository.api.security.UserManagerDao;
import ma.dentalPro.service.api.security.UserManagerService;
import ma.dentalPro.service.security.authentication.api.PasswordEncoder;
import ma.dentalPro.service.security.authorization.api.AccessControlService;
import ma.dentalPro.service.shared.exception.ServiceException;

/**
 * Service de gestion des comptes utilisateurs et des rôles (BF-04 à BF-06).
 * Réservé exclusivement à l'Administrateur (BNF-01).
 */
public class UserManagerServiceImpl implements UserManagerService {

    private static final String EMAIL_REGEX = "^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$";

    private final UserManagerDao userManagerDao;
    private final PasswordEncoder passwordEncoder;
    private final AccessControlService accessControlService;

    public UserManagerServiceImpl(
            UserManagerDao userManagerDao,
            PasswordEncoder passwordEncoder,
            AccessControlService accessControlService
    ) {
        this.userManagerDao = Objects.requireNonNull(userManagerDao, "userManagerDao est obligatoire");
        this.passwordEncoder = Objects.requireNonNull(passwordEncoder, "passwordEncoder est obligatoire");
        this.accessControlService = Objects.requireNonNull(accessControlService, "accessControlService est obligatoire");
    }

    private void requireAdmin(UserPrincipal actor) {
        accessControlService.checkRole(actor, RoleType.ADMIN);
    }

    @Override
    public List<ManagedUserSummary> listerComptes(UserPrincipal actor) {
        requireAdmin(actor);
        return userManagerDao.findAll();
    }

    @Override
    public Optional<ManagedUserSummary> trouverParId(UserPrincipal actor, Long userId) {
        requireAdmin(actor);
        Objects.requireNonNull(userId, "L'identifiant utilisateur est obligatoire.");
        return userManagerDao.findById(userId);
    }

    @Override
    public ManagedUserSummary creerCompte(UserPrincipal actor, CreateUserCommand command) {
        requireAdmin(actor);
        Objects.requireNonNull(command, "Les données de création sont obligatoires.");

        String nom = requireText(command.nom(), "Le nom est obligatoire.");
        String prenom = requireText(command.prenom(), "Le prénom est obligatoire.");
        String email = requireText(command.email(), "L'adresse email est obligatoire.");
        String login = requireText(command.login(), "L'identifiant (login) est obligatoire.");
        String rawPassword = command.rawPassword();

        if (!email.matches(EMAIL_REGEX)) {
            throw new ServiceException("Adresse email invalide.");
        }
        if (rawPassword == null || rawPassword.length() < 8) {
            throw new ServiceException("Le mot de passe doit contenir au moins 8 caractères.");
        }
        if (command.roles() == null || command.roles().isEmpty()) {
            throw new ServiceException("Au moins un rôle doit être attribué au compte.");
        }
        if (userManagerDao.existsByLogin(login)) {
            throw new ServiceException("Cet identifiant (login) est déjà utilisé : " + login);
        }
        if (userManagerDao.existsByEmail(email)) {
            throw new ServiceException("Cette adresse email est déjà utilisée : " + email);
        }

        String passwordHash = passwordEncoder.encode(rawPassword);
        Long idCabinet = command.idCabinet() != null ? command.idCabinet() : 1L;
        Long userId = userManagerDao.insertUser(
                idCabinet,
                nom,
                prenom,
                email,
                login,
                passwordHash,
                command.actif()
        );
        userManagerDao.replaceUserRoles(userId, command.roles());

        return userManagerDao.findById(userId)
                .orElseThrow(() -> new ServiceException("Impossible de recharger le compte créé."));
    }

    @Override
    public ManagedUserSummary modifierCompte(UserPrincipal actor, UpdateUserCommand command) {
        requireAdmin(actor);
        Objects.requireNonNull(command, "Les données de modification sont obligatoires.");
        Objects.requireNonNull(command.id(), "L'identifiant du compte est obligatoire.");

        ManagedUserSummary existing = userManagerDao.findById(command.id())
                .orElseThrow(() -> new ServiceException("Compte introuvable : #" + command.id()));

        String nom = requireText(command.nom(), "Le nom est obligatoire.");
        String prenom = requireText(command.prenom(), "Le prénom est obligatoire.");
        String email = requireText(command.email(), "L'adresse email est obligatoire.");

        if (!email.matches(EMAIL_REGEX)) {
            throw new ServiceException("Adresse email invalide.");
        }
        if (!email.equalsIgnoreCase(existing.email()) && userManagerDao.existsByEmail(email)) {
            throw new ServiceException("Cette adresse email est déjà utilisée par un autre compte.");
        }

        // CA-05 : interdire la désactivation du dernier administrateur actif
        if (existing.actif() && !command.actif() && existing.roles().contains(RoleType.ADMIN)) {
            ensureAnotherActiveAdminExists(existing.id());
        }

        userManagerDao.updateUser(
                command.id(),
                command.idCabinet(),
                nom,
                prenom,
                email,
                command.actif()
        );
        return userManagerDao.findById(command.id())
                .orElseThrow(() -> new ServiceException("Impossible de recharger le compte modifié."));
    }

    @Override
    public void changerEtatCompte(UserPrincipal actor, Long targetUserId, boolean actif) {
        requireAdmin(actor);
        Objects.requireNonNull(targetUserId, "L'identifiant utilisateur est obligatoire.");

        ManagedUserSummary existing = userManagerDao.findById(targetUserId)
                .orElseThrow(() -> new ServiceException("Compte introuvable : #" + targetUserId));

        if (!actif && existing.roles().contains(RoleType.ADMIN)) {
            ensureAnotherActiveAdminExists(targetUserId);
        }
        userManagerDao.updateActif(targetUserId, actif);
    }

    @Override
    public void assignerRoles(UserPrincipal actor, Long targetUserId, List<RoleType> roles) {
        requireAdmin(actor);
        Objects.requireNonNull(targetUserId, "L'identifiant utilisateur est obligatoire.");
        if (roles == null || roles.isEmpty()) {
            throw new ServiceException("Un compte doit posséder au moins un rôle.");
        }

        ManagedUserSummary existing = userManagerDao.findById(targetUserId)
                .orElseThrow(() -> new ServiceException("Compte introuvable : #" + targetUserId));

        boolean hadAdmin = existing.roles().contains(RoleType.ADMIN);
        boolean keepsAdmin = roles.contains(RoleType.ADMIN);
        if (hadAdmin && !keepsAdmin && existing.actif()) {
            ensureAnotherActiveAdminExists(targetUserId);
        }
        userManagerDao.replaceUserRoles(targetUserId, roles);
    }

    private void ensureAnotherActiveAdminExists(Long excludedUserId) {
        long otherActiveAdmins = userManagerDao.countActiveAdminsExcluding(excludedUserId);
        if (otherActiveAdmins <= 0) {
            throw new ServiceException(
                    "Action refusée (CA-05) : impossible de désactiver ou retirer le rôle ADMIN du dernier administrateur actif.");
        }
    }

    private String requireText(String raw, String message) {
        if (raw == null || raw.isBlank()) {
            throw new ServiceException(message);
        }
        return raw.trim();
    }
}
