package ma.dentalPro.ui.modules.patient.view;

import java.awt.*;
import java.util.List;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import ma.dentalPro.dto.patient.response.HistoriquePatientDto;
import ma.dentalPro.ui.modules.patient.controller.api.PatientController;
import ma.dentalPro.ui.view.palette.Theme;
import ma.dentalPro.ui.view.palette.alert.Alert;

/**
 * Onglet « Historique » du dossier : journal administratif du patient en lecture
 * seule (création, modifications, archivage, documents). Réservé au médecin et à
 * la secrétaire ; ne contient aucune donnée clinique.
 */
public class HistoriquePanel extends JPanel {

    private final PatientController controller;
    private final long patientId;
    private final DefaultTableModel model = new DefaultTableModel(new Object[] {
            "Date", "Action", "Utilisateur", "Détail"
    }, 0) {
        @Override public boolean isCellEditable(int row, int column) { return false; }
    };
    private final JLabel count = new JLabel();

    public HistoriquePanel(PatientController controller, long patientId) {
        super(new BorderLayout(0, Theme.SPACE_SM));
        this.controller = controller;
        this.patientId = patientId;
        setBackground(Theme.SURFACE);
        setBorder(BorderFactory.createEmptyBorder(
                Theme.SPACE_SM, Theme.SPACE_SM, Theme.SPACE_SM, Theme.SPACE_SM));

        var table = new JTable(model);
        table.setFont(Theme.font(Font.PLAIN, 14));
        table.setRowHeight(28);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.getTableHeader().setFont(Theme.font(Font.BOLD, 14));
        table.getColumnModel().getColumn(0).setPreferredWidth(140);
        table.getColumnModel().getColumn(1).setPreferredWidth(190);
        table.getColumnModel().getColumn(2).setPreferredWidth(170);
        table.getColumnModel().getColumn(3).setPreferredWidth(420);
        add(new JScrollPane(table), BorderLayout.CENTER);

        var footer = new JPanel(new FlowLayout(FlowLayout.LEFT, Theme.SPACE_SM, 0));
        footer.setOpaque(false);
        var refresh = Theme.actionButton("Actualiser", Theme.Symbol.REFRESH, false);
        refresh.addActionListener(event -> reload());
        footer.add(refresh);
        count.setForeground(Theme.TEXT_MUTED);
        footer.add(count);
        add(footer, BorderLayout.SOUTH);
        reload();
    }

    private void reload() {
        List<HistoriquePatientDto> events;
        try {
            events = controller.getHistorique(patientId);
        } catch (RuntimeException exception) {
            events = List.of();
            Alert.error(this, message(exception, "Impossible de charger l'historique."));
        }
        model.setRowCount(0);
        for (var event : events) {
            model.addRow(new Object[] {
                    Theme.formatDateTime(event.dateAction()), event.action().libelle(),
                    event.utilisateur(), event.description() == null ? "" : event.description()
            });
        }
        count.setText(events.isEmpty()
                ? "Aucun événement enregistré pour ce patient"
                : events.size() + " événement(s), du plus récent au plus ancien");
    }

    private String message(Throwable error, String fallback) {
        var text = new StringBuilder();
        for (var current = error; current != null; current = current.getCause()) {
            var m = current.getMessage();
            if (m != null && !m.isBlank() && text.indexOf(m) < 0) {
                text.append(text.length() == 0 ? "" : "\n— ").append(m);
            }
        }
        return text.length() == 0 ? fallback : text.toString();
    }
}
