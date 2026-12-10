package ma.dentalPro.ui;

import java.awt.BorderLayout;
import java.awt.Font;
import javafx.application.Platform;
import javafx.embed.swing.JFXPanel;
import javafx.scene.Scene;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;
import javax.swing.SwingConstants;
import ma.dentalPro.service.api.cabinet.CabinetService;
import ma.dentalPro.service.api.rdv.RdvService;
import ma.dentalPro.ui.cabinet.CabinetPanel;
import ma.dentalPro.ui.rdv.CalendarFxAgendaView;
import ma.dentalPro.ui.rdv.FileAttentePanel;

public class MainFrame extends JFrame {

    private final RdvService rdvService;
    private final CabinetService cabinetService;

    public MainFrame(RdvService rdvService, CabinetService cabinetService) {
        this.rdvService = rdvService;
        this.cabinetService = cabinetService;

        setTitle("DentalPro - Espace Principal");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1200, 750);
        setLocationRelativeTo(null);

        JTabbedPane tabbedPane = new JTabbedPane();
        tabbedPane.addTab("CalendarFX", createCalendarFxTab());
        tabbedPane.addTab("File d'attente", createFileAttenteTab());
        tabbedPane.addTab("Cabinet", createCabinetTab());

        add(tabbedPane, BorderLayout.CENTER);
    }

    private JPanel createCalendarFxTab() {
        JPanel panel = new JPanel(new BorderLayout());

        if (rdvService == null) {
            JLabel lbl = new JLabel("RdvService non initialisé pour le moment", SwingConstants.CENTER);
            lbl.setFont(new Font("SansSerif", Font.PLAIN, 15));
            panel.add(lbl, BorderLayout.CENTER);
            return panel;
        }

        JFXPanel fxPanel = new JFXPanel();
        Platform.runLater(() -> {
            CalendarFxAgendaView fxView = new CalendarFxAgendaView(rdvService);
            fxPanel.setScene(new Scene(fxView));
        });

        panel.add(fxPanel, BorderLayout.CENTER);
        return panel;
    }

    private JPanel createFileAttenteTab() {
        JPanel panel = new JPanel(new BorderLayout());

        if (rdvService == null) {
            JLabel lbl = new JLabel("RdvService non initialisé pour le moment", SwingConstants.CENTER);
            lbl.setFont(new Font("SansSerif", Font.PLAIN, 15));
            panel.add(lbl, BorderLayout.CENTER);
            return panel;
        }

        FileAttentePanel fileAttentePanel = new FileAttentePanel(rdvService);
        panel.add(fileAttentePanel, BorderLayout.CENTER);
        return panel;
    }

    private JPanel createCabinetTab() {
        JPanel panel = new JPanel(new BorderLayout());
        CabinetPanel cabinetPanel = new CabinetPanel();
        panel.add(cabinetPanel, BorderLayout.CENTER);
        return panel;
    }
}