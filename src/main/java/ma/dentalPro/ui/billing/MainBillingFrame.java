package ma.dentalPro.ui.billing;

import java.awt.BorderLayout;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import javax.swing.JFrame;
import javax.swing.JTabbedPane;
import javax.swing.SwingUtilities;

public class MainBillingFrame extends JFrame {

    private static final String DEFAULT_URL = "jdbc:mysql://localhost:3306/dentalproauthdb?useSSL=false&serverTimezone=UTC";
    private static final String DEFAULT_USER = "root";
    private static final String DEFAULT_PASSWORD = "";

    private final BillingModulePanel billingModulePanel;

    public MainBillingFrame() {
        setTitle("DentalPro - Facturation, Paiements, Charges & Statistiques");
        setSize(1150, 720);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setLayout(new BorderLayout());

        this.billingModulePanel = new BillingModulePanel(MainBillingFrame::openConnection);

        JTabbedPane mainTabbedPane = new JTabbedPane();
        mainTabbedPane.addTab("Facturation & Finances", this.billingModulePanel);

        add(mainTabbedPane, BorderLayout.CENTER);
    }

    public BillingModulePanel getBillingModulePanel() {
        return billingModulePanel;
    }

    public static Connection openConnection() {
        String url = System.getenv().getOrDefault("DB_URL",
                System.getProperty("db.url", DEFAULT_URL));
        String user = System.getenv().getOrDefault("DB_USER",
                System.getProperty("db.user", DEFAULT_USER));
        String password = System.getenv().getOrDefault("DB_PASSWORD",
                System.getProperty("db.password", DEFAULT_PASSWORD));
        try {
            return DriverManager.getConnection(url, user, password);
        } catch (SQLException e) {
            throw new RuntimeException("Erreur de connexion JDBC MySQL : " + e.getMessage(), e);
        }
    }

    public static void showBillingWindow() {
        SwingUtilities.invokeLater(() -> {
            MainBillingFrame frame = new MainBillingFrame();
            frame.setVisible(true);
        });
    }
}