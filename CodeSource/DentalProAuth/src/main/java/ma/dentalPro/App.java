package ma.dentalPro;

import javax.swing.*;
import ma.dentalPro.config.ApplicationContext;
import ma.dentalPro.ui.modules.authentication.controller.api.LoginController;
import ma.dentalPro.ui.view.palette.alert.Alert;

public class App {
    public static void main(String[] args) {
        System.out.println("=== Démarrage de DentalPro ===");
        SwingUtilities.invokeLater(() -> {
            try {
                var context = ApplicationContext.getInstance();
                if (!context.isReady()) {
                    System.err.println("Erreur d'initialisation : " + context.getInitializationError());
                    Alert.error(null,
                            "DentalPro ne peut pas démarrer.\n\n"
                                    + context.getInitializationError()
                                    + "\n\nCorrigez application.properties, puis relancez l’application.");
                    return;
                }
                System.out.println("=== Contexte prêt, ouverture de LoginView ===");
                context.getBean(LoginController.class).showLoginView();
            } catch (Throwable e) {
                System.err.println("=== ERREUR CRITIQUE ===");
                e.printStackTrace();
            }
        });
    }
}
