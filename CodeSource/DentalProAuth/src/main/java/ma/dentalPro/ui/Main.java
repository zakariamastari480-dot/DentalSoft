package ma.dentalPro.ui;

import java.sql.Connection;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import ma.dentalPro.config.JdbcConnectionFactory;
import ma.dentalPro.repository.api.rdv.IndisponibiliteDao;
import ma.dentalPro.repository.api.rdv.RdvDao;
import ma.dentalPro.repository.mySql.rdv.IndisponibiliteDaoImpl;
import ma.dentalPro.repository.mySql.rdv.RdvDaoImpl;
import ma.dentalPro.service.api.rdv.RdvService;
import ma.dentalPro.service.impl.rdv.RdvServiceImpl;

public class Main {

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                Connection connection = JdbcConnectionFactory.getConnection();

                RdvDao rdvDao = new RdvDaoImpl(connection);
                IndisponibiliteDao indisponibiliteDao = new IndisponibiliteDaoImpl(connection);
                RdvService rdvService = new RdvServiceImpl(rdvDao, indisponibiliteDao);

                MainFrame frame = new MainFrame(rdvService, null);
                frame.setVisible(true);
            } catch (Exception ex) {
                ex.printStackTrace();
                JOptionPane.showMessageDialog(
                        null,
                        "Erreur au démarrage : " + ex.getMessage(),
                        "Erreur",
                        JOptionPane.ERROR_MESSAGE
                );
            }
        });
    }
}