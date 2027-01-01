package ma.dentalPro.service.billing;

import ma.dentalPro.domain.enums.RoleType;
import ma.dentalPro.dto.security.authentication.UserPrincipal;

import java.util.Objects;
import java.util.Set;
import java.util.logging.Level;
import java.util.logging.Logger;

public final class BillingSecurityGuard {

    private static final Logger LOG = Logger.getLogger(BillingSecurityGuard.class.getName());

    private static final Set<RoleType> ROLES_CAISSE = Set.of(
            RoleType.SECRETAIRE,
            RoleType.MEDECIN
    );

    private static final Set<RoleType> ROLES_FINANCES_CABINET = Set.of(
            RoleType.MEDECIN
    );

    private BillingSecurityGuard() {
    }

    public static void verifierSessionActive(UserPrincipal principal) {
        if (principal == null || principal.role() == null) {
            throw new SecurityException("Session inactive ou expirée : veuillez vous reconnecter.");
        }
    }

    public static void verifierAccesFacturation(UserPrincipal principal) {
        verifierSessionActive(principal);
        if (!ROLES_CAISSE.contains(principal.role())) {
            throw new SecurityException(
                    "Accès refusé à la facturation pour le rôle " + principal.role() + "."
            );
        }
    }

    public static void verifierAccesFinancesCabinet(UserPrincipal principal) {
        verifierSessionActive(principal);
        if (!ROLES_FINANCES_CABINET.contains(principal.role())) {
            throw new SecurityException(
                    "Accès refusé : la consultation des revenus, charges et du solde global est réservée au médecin."
            );
        }
    }

    public static void verifierPrivilegeOptionnel(UserPrincipal principal, String privilegeRequis) {
        verifierSessionActive(principal);
        Objects.requireNonNull(privilegeRequis, "Le privilège requis ne peut pas être nul.");
        if (principal.role() == RoleType.MEDECIN) {
            return;
        }
        if (principal.privileges() == null || !principal.privileges().contains(privilegeRequis)) {
            throw new SecurityException("Privilège insuffisant pour effectuer cette opération.");
        }
    }

    public static RuntimeException traduireErreurTechnique(String contexteUtilisateur, Exception ex) {
        String nomClasse = (ex != null) ? ex.getClass().getSimpleName() : "ErreurInconnue";
        LOG.log(Level.WARNING, "Echec operation [{0}] : {1}", new Object[]{contexteUtilisateur, nomClasse});

        if (ex instanceof SecurityException || ex instanceof IllegalArgumentException || ex instanceof IllegalStateException) {
            return (RuntimeException) ex;
        }
        return new IllegalStateException(
                contexteUtilisateur + " : opération impossible pour le moment (vérifiez la connexion puis réessayez)."
        );
    }
}