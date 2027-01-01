package ma.dentalPro.shared;

import java.util.Locale;

public final class RoleGuard {

    private static volatile String currentRole = "SECRETAIRE";

    private RoleGuard() {
    }

    public static void setCurrentRole(String role) {
        String normalized = normalizeRole(role);
        currentRole = normalized.isEmpty() ? "SECRETAIRE" : normalized;
    }

    public static String getCurrentRole() {
        return currentRole;
    }

    public static String normalizeRole(String role) {
        if (role == null) {
            return "";
        }
        String r = role.trim().toUpperCase(Locale.ROOT);
        if (r.startsWith("ROLE_")) {
            r = r.substring(5);
        }
        if ("DOCTOR".equals(r) || "DOCTEUR".equals(r)) {
            return "MEDECIN";
        }
        if ("SECRETARIAT".equals(r) || "SECRETAIRE_MEDICALE".equals(r)) {
            return "SECRETAIRE";
        }
        if ("ADMINISTRATEUR".equals(r)) {
            return "ADMIN";
        }
        return r;
    }

    public static boolean isAdmin(String role) {
        return "ADMIN".equals(normalizeRole(role));
    }

    public static boolean isMedecin(String role) {
        String r = normalizeRole(role);
        return "MEDECIN".equals(r) || "DENTISTE".equals(r);
    }

    public static boolean isSecretaire(String role) {
        String r = normalizeRole(role);
        return "SECRETAIRE".equals(r) || "RECEPTIONNISTE".equals(r);
    }

    public static boolean canManageUsers(String role) {
        return isAdmin(role);
    }

    public static boolean canManageMedicalActs(String role) {
        return isMedecin(role);
    }

    public static boolean canViewMedicalRecords(String role) {
        return isAdmin(role) || isMedecin(role) || isSecretaire(role);
    }

    public static boolean canExportDocuments(String role) {
        return isAdmin(role) || isMedecin(role) || isSecretaire(role);
    }

    public static boolean canManagePatientsAndBilling(String role) {
        return isSecretaire(role) || isAdmin(role);
    }

    public static void requireMedicalWrite(String role) {
        if (!canManageMedicalActs(role)) {
            throw new SecurityException("Accès refusé : action réservée au médecin.");
        }
    }

    public static void requireUserManagement(String role) {
        if (!canManageUsers(role)) {
            throw new SecurityException("Accès refusé : action réservée à l'administrateur.");
        }
    }

    public static void requireBillingOrPatientManagement(String role) {
        if (!canManagePatientsAndBilling(role)) {
            throw new SecurityException("Accès refusé : action réservée au secrétaire ou à l'administrateur.");
        }
    }
}