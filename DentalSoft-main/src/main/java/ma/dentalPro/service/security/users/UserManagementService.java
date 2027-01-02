package ma.dentalPro.service.security.users;

import java.util.List;
import ma.dentalPro.domain.enums.RoleType;
import ma.dentalPro.domain.users.*;
import ma.dentalPro.repository.api.security.RoleRepo;
import ma.dentalPro.repository.api.security.UserRepo;
import ma.dentalPro.service.security.authentication.api.AuthService;
import ma.dentalPro.service.security.authentication.api.PasswordEncoder;
import ma.dentalPro.service.shared.exception.ServiceException;
import ma.dentalPro.service.shared.transaction.JdbcTransactionManager;

/** Gestion des comptes : toutes les opérations sont réservées à l'administrateur. */
public class UserManagementService {

    /** Ligne de la liste des comptes (sans mot de passe). */
    public record Compte(Long id, String nom, String prenom, String login, String email,
                         String tel, RoleType role, boolean actif) { }

    /** Saisie du formulaire. specialite et numeroOrdre : médecin ; poste : secrétaire. */
    public record Saisie(String nom, String prenom, String login, String email, String tel,
                         String motDePasse, RoleType role,
                         String specialite, String numeroOrdre, String poste) { }

    private static final String MOT_DE_PASSE =
            "(?=.*\\p{Lu})(?=.*\\p{Ll})(?=.*\\d)(?=.*[^\\p{L}\\d\\s]).{8,128}";

    private final UserRepo userRepo;
    private final RoleRepo roleRepo;
    private final PasswordEncoder passwordEncoder;
    private final AuthService authService;
    private final JdbcTransactionManager transactionManager;

    public UserManagementService(UserRepo userRepo, RoleRepo roleRepo, PasswordEncoder passwordEncoder,
                                 AuthService authService, JdbcTransactionManager transactionManager) {
        this.userRepo = userRepo;
        this.roleRepo = roleRepo;
        this.passwordEncoder = passwordEncoder;
        this.authService = authService;
        this.transactionManager = transactionManager;
    }

    public List<Compte> findAll() {
        requireAdmin();
        return userRepo.findAll().stream().map(u -> new Compte(u.getId(), u.getNom(), u.getPrenom(),
                u.getLogin(), u.getEmail(), u.getTel(),
                u.getRole() == null ? null : u.getRole().getType(),
                userRepo.isActive(u.getId()))).toList();
    }

    public void create(Saisie s) {
        requireAdmin();
        validerIdentite(s);
        validerRole(s);
        validerMotDePasse(s.motDePasse());
        if (userRepo.findByLogin(s.login().trim()) != null) {
            throw new ServiceException("Ce login est déjà utilisé");
        }
        executer(() -> {
            var user = nouvelUtilisateur(s);
            remplirIdentite(user, s);
            user.setMotDePasse(passwordEncoder.encode(s.motDePasse()));
            user.setRole(role(s.role()));
            userRepo.save(user);
        });
    }

    /** Modifie les coordonnées ; un mot de passe vide conserve l'actuel. */
    public void update(Long id, Saisie s) {
        requireAdmin();
        validerIdentite(s);
        var user = require(id);
        var homonyme = userRepo.findByLogin(s.login().trim());
        if (homonyme != null && !homonyme.getId().equals(id)) {
            throw new ServiceException("Ce login est déjà utilisé");
        }
        remplirIdentite(user, s);
        if (s.motDePasse() != null && !s.motDePasse().isBlank()) {
            validerMotDePasse(s.motDePasse());
            user.setMotDePasse(passwordEncoder.encode(s.motDePasse()));
        }
        executer(() -> userRepo.update(user));
    }

    public void setActive(Long id, boolean actif) {
        requireAdmin();
        refuserSurSoiMeme(id, "désactiver");
        require(id);
        executer(() -> userRepo.setActive(id, actif));
    }

    public void assignRole(Long id, Saisie s) {
        requireAdmin();
        refuserSurSoiMeme(id, "changer le rôle de");
        validerRole(s);
        require(id);
        executer(() -> {
            userRepo.ensureRoleProfile(id, s.role(), clean(s.specialite()), clean(s.numeroOrdre()),
                    clean(s.poste()), matricule(s.role()));
            retirerRoles(id);
            roleRepo.assignRoleToUser(id, role(s.role()).getId());
        });
    }

    public void removeRole(Long id) {
        requireAdmin();
        refuserSurSoiMeme(id, "retirer le rôle de");
        require(id);
        executer(() -> retirerRoles(id));
    }

    private void retirerRoles(Long id) {
        roleRepo.findRolesByUtilisateurId(id)
                .forEach(r -> roleRepo.removeRoleFromUser(id, r.getId()));
    }

    private void executer(Runnable action) {
        try {
            transactionManager.execute(() -> {
                action.run();
                return null;
            });
        } catch (ServiceException exception) {
            throw exception;
        } catch (RuntimeException exception) {
            throw new ServiceException("Enregistrement impossible. Vérifiez que l'email et le "
                    + "numéro d'ordre ne sont pas déjà utilisés.");
        }
    }

    private Utilisateur nouvelUtilisateur(Saisie s) {
        if (s.role() == RoleType.ADMIN) {
            var admin = new Admin();
            admin.setNiveauAcces("ADMIN");
            return admin;
        }
        Staff staff;
        if (s.role() == RoleType.MEDECIN) {
            var medecin = new Medecin();
            medecin.setSpecialite(clean(s.specialite()));
            medecin.setNumeroOrdre(clean(s.numeroOrdre()));
            staff = medecin;
        } else {
            var secretaire = new Secretaire();
            secretaire.setPoste(clean(s.poste()));
            staff = secretaire;
        }
        staff.setMatricule(matricule(s.role()));
        staff.setSoldeConge(0);
        staff.setActif(true);
        return staff;
    }

    private void remplirIdentite(Utilisateur user, Saisie s) {
        user.setNom(s.nom().trim());
        user.setPrenom(s.prenom().trim());
        user.setLogin(s.login().trim());
        user.setEmail(s.email().trim());
        user.setTel(clean(s.tel()));
    }

    private Role role(RoleType type) {
        var role = roleRepo.findByType(type);
        if (role == null) throw new ServiceException("Rôle absent de la base : " + type);
        return role;
    }

    private Utilisateur require(Long id) {
        var user = id == null ? null : userRepo.findById(id);
        if (user == null) throw new ServiceException("Compte introuvable");
        return user;
    }

    private void requireAdmin() {
        var principal = authService.getCurrentPrincipal();
        if (principal == null || principal.role() != RoleType.ADMIN) {
            throw new ServiceException("Action réservée à l'administrateur");
        }
    }

    private void refuserSurSoiMeme(Long id, String action) {
        if (authService.getCurrentPrincipal().id().equals(id)) {
            throw new ServiceException("Vous ne pouvez pas " + action + " votre propre compte");
        }
    }

    private void validerIdentite(Saisie s) {
        if (vide(s.nom()) || vide(s.prenom()) || vide(s.login()) || vide(s.email())) {
            throw new ServiceException("Nom, prénom, login et email sont obligatoires");
        }
        if (!s.login().trim().matches("[A-Za-z0-9._-]{3,60}")) {
            throw new ServiceException("Login : 3 à 60 caractères (lettres, chiffres, . _ -)");
        }
        if (!s.email().trim().matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")) {
            throw new ServiceException("Adresse email invalide");
        }
    }

    private void validerRole(Saisie s) {
        if (s.role() == null) throw new ServiceException("Le rôle est obligatoire");
        if (s.role() == RoleType.MEDECIN && (vide(s.specialite()) || vide(s.numeroOrdre()))) {
            throw new ServiceException("Médecin : spécialité et numéro d'ordre obligatoires");
        }
        if (s.role() == RoleType.SECRETAIRE && vide(s.poste())) {
            throw new ServiceException("Secrétaire : le poste est obligatoire");
        }
    }

    private void validerMotDePasse(String motDePasse) {
        // mêmes règles que l'écran de connexion, sinon le compte ne pourrait pas se connecter
        if (motDePasse == null || !motDePasse.matches(MOT_DE_PASSE)) {
            throw new ServiceException("Mot de passe : 8 caractères minimum, avec majuscule, "
                    + "minuscule, chiffre et caractère spécial");
        }
    }

    private String matricule(RoleType type) {
        return (type == RoleType.MEDECIN ? "MED-" : "SEC-")
                + Long.toString(System.currentTimeMillis(), 36).toUpperCase();
    }

    private boolean vide(String value) { return value == null || value.isBlank(); }

    private String clean(String value) { return vide(value) ? null : value.trim(); }
}
