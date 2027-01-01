package ma.dentalPro;

import javax.swing.*;
import ma.dentalPro.config.ApplicationContext;
import ma.dentalPro.shared.RoleGuard;
import ma.dentalPro.ui.modules.authentication.controller.api.LoginController;
import ma.dentalPro.ui.view.palette.alert.Alert;

public class App {

    public static void main(String[] args) {
        Thread.setDefaultUncaughtExceptionHandler((thread, throwable) -> {
            Throwable root = unwrapSecurityException(throwable);
            if (root instanceof SecurityException) {
                SwingUtilities.invokeLater(() ->
                        Alert.error(null, root.getMessage() != null
                                ? root.getMessage()
                                : "Accès refusé : vous n'avez pas les droits nécessaires."));
                return;
            }
            throwable.printStackTrace();
        });

        SwingUtilities.invokeLater(() -> {
            var context = ApplicationContext.getInstance();
            if (!context.isReady()) {
                Alert.error(null,
                        "DentalPro ne peut pas démarrer.\n\n"
                                + context.getInitializationError()
                                + "\n\nCorrigez application.properties, puis relancez l’application.");
                return;
            }

            // Vérification de disponibilité de RoleGuard au démarrage
            RoleGuard.normalizeRole("ROLE_ADMIN");

            context.getBean(LoginController.class).showLoginView();
        });
    }

    private static Throwable unwrapSecurityException(Throwable t) {
        Throwable current = t;
        while (current != null) {
            if (current instanceof SecurityException) {
                return current;
            }
            current = current.getCause();
        }
        return t;
    }
}