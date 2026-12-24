package ma.dentalPro.ui.modules.consultation;
import ma.dentalPro.ui.modules.consultation.controller.ConsultationController;
import ma.dentalPro.ui.modules.consultation.view.ConsultationModulePanel;
import java.awt.Dimension;
import java.lang.reflect.Method;
import java.sql.Connection;
import javax.swing.JFrame;
import javax.swing.SwingUtilities;
import javax.swing.WindowConstants;
import ma.dentalPro.config.ApplicationContext;
import ma.dentalPro.repository.api.consultation.ActeRepo;
import ma.dentalPro.repository.api.consultation.ConsultationRepo;
import ma.dentalPro.repository.api.consultation.InterventionRepo;
import ma.dentalPro.repository.mySql.consultation.ActeRepoImpl;
import ma.dentalPro.repository.mySql.consultation.ConsultationRepoImpl;
import ma.dentalPro.repository.mySql.consultation.InterventionRepoImpl;
import ma.dentalPro.service.consultation.api.ActeService;
import ma.dentalPro.service.consultation.api.ConsultationService;
import ma.dentalPro.service.consultation.impl.ActeServiceImpl;
import ma.dentalPro.service.consultation.impl.ConsultationServiceImpl;
import ma.dentalPro.ui.view.palette.alert.Alert;

public class ConsultationModuleLauncher {

    private ConsultationModuleLauncher() {
    }

    public static void ouvrirFenetreModule(Connection connection, boolean medecinConnecte) {
        if (connection == null) {
            Alert.error(null, "Connexion MySQL indisponible pour ouvrir le module Consultations.");
            return;
        }

        ActeRepo acteRepo = new ActeRepoImpl(connection);
        ConsultationRepo consultationRepo = new ConsultationRepoImpl(connection);
        InterventionRepo interventionRepo = new InterventionRepoImpl(connection);

        ActeService acteService = new ActeServiceImpl(acteRepo);
        ConsultationService consultationService =
                new ConsultationServiceImpl(consultationRepo, interventionRepo, acteRepo);

        ConsultationController controller =
                new ConsultationController(consultationService, acteService, medecinConnecte);
        ConsultationModulePanel panel = new ConsultationModulePanel(controller);

        JFrame frame = new JFrame("DentalPro — Module 3 : Consultations, Actes & Interventions");
        frame.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
        frame.setContentPane(panel);
        frame.setMinimumSize(new Dimension(1120, 700));
        frame.pack();
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);
    }

    public static void ouvrirDepuisApplicationContext(boolean medecinConnecte) {
        Connection conn = resoudreConnexionDepuisContext(ApplicationContext.getInstance());
        ouvrirFenetreModule(conn, medecinConnecte);
    }

    private static Connection resoudreConnexionDepuisContext(ApplicationContext context) {
        if (context == null) {
            return null;
        }
        String[] candidats = {"getConnection", "getDbConnection", "getDataSourceConnection"};
        for (String nomMethode : candidats) {
            try {
                Method m = context.getClass().getMethod(nomMethode);
                Object res = m.invoke(context);
                if (res instanceof Connection c) {
                    return c;
                }
            } catch (ReflectiveOperationException ignored) {
                // Essaie le nom suivant
            }
        }
        try {
            Method getBean = context.getClass().getMethod("getBean", Class.class);
            Object bean = getBean.invoke(context, Connection.class);
            if (bean instanceof Connection c) {
                return c;
            }
        } catch (ReflectiveOperationException ignored) {
            // Aucune connexion exposée directement sous ce nom
        }
        return null;
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            var context = ApplicationContext.getInstance();
            if (!context.isReady()) {
                Alert.error(null,
                        "DentalPro ne peut pas démarrer.\n\n"
                                + context.getInitializationError()
                                + "\n\nCorrigez application.properties, puis relancez l’application.");
                return;
            }
            ouvrirDepuisApplicationContext(true);
        });
    }
}