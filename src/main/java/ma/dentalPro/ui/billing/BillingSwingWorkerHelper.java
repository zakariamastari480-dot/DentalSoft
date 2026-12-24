package ma.dentalPro.ui.billing;

import javax.swing.JButton;
import javax.swing.JOptionPane;
import javax.swing.SwingWorker;
import java.awt.Component;
import java.util.function.Consumer;
import java.util.function.Supplier;

public final class BillingSwingWorkerHelper {

    private BillingSwingWorkerHelper() {
    }

    public static <T> void executerEnArrierePlan(
            Component parent,
            JButton boutonDeclencheur,
            Supplier<T> tacheJdbc,
            Consumer<T> callbackSucces
    ) {
        if (boutonDeclencheur != null) {
            boutonDeclencheur.setEnabled(false);
        }

        SwingWorker<T, Void> worker = new SwingWorker<>() {
            @Override
            protected T doInBackground() {
                return tacheJdbc.get();
            }

            @Override
            protected void done() {
                try {
                    T resultat = get();
                    if (callbackSucces != null) {
                        callbackSucces.accept(resultat);
                    }
                } catch (Exception ex) {
                    Throwable cause = (ex.getCause() != null) ? ex.getCause() : ex;
                    String message = (cause.getMessage() != null && !cause.getMessage().isBlank())
                            ? cause.getMessage()
                            : "Une erreur est survenue lors du traitement.";
                    afficherAlerte(parent, message);
                } finally {
                    if (boutonDeclencheur != null) {
                        boutonDeclencheur.setEnabled(true);
                    }
                }
            }
        };
        worker.execute();
    }

    public static void afficherAlerte(Component parent, String message) {
        JOptionPane.showMessageDialog(
                parent,
                message,
                "DentalSoft - Facturation",
                JOptionPane.WARNING_MESSAGE
        );
    }
}