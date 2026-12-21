package ma.dentalPro.ui.rdv;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Objects;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingWorker;
import javax.swing.table.DefaultTableModel;
import ma.dentalPro.domain.enums.StatutRDV;
import ma.dentalPro.domain.rdv.RDV;
import ma.dentalPro.service.api.rdv.RdvService;
import ma.dentalPro.ui.view.palette.Theme;

/**
 * File d'attente journalière (BF-19, CA-19, BF-36, BNF-04).
 * - Mode par défaut : affiche uniquement les patients en attente (ARRIVE) triés par ordre d'arrivée.
 *   Le passage ARRIVE -> EN_COURS retire immédiatement le patient de la file.
 * - Exécution asynchrone via SwingWorker hors EDT.
 */
public class FileAttentePanel extends JPanel {

    private static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("HH:mm");
    private static final String MODE_EN_ATTENTE = "En attente (ARRIVE)";
    private static final String MODE_SUIVI_JOUR = "Suivi du jour (Tous)";
    private static final int PAGE_SIZE = 10;

    private final RdvService rdvService;
    private final DefaultTableModel tableModel;
    private final JTable table;
    private final JTextField txtDate = new JTextField(11);
    private final JTextField txtFilterPatient = new JTextField(7);
    private final JComboBox<String> cbMode = new JComboBox<>(new String[]{MODE_EN_ATTENTE, MODE_SUIVI_JOUR});

    private final JButton btnActualiser = new JButton("Actualiser");
    private final JButton btnAppeler = new JButton("Appeler (EN_COURS)");
    private final JButton btnTerminer = new JButton("Terminer (TERMINE)");
    private final JButton btnAbsent = new JButton("Absent (ABSENT)");
    private final JButton btnPrev = new JButton("< Précédent");
    private final JButton btnNext = new JButton("Suivant >");
    private final JLabel lblPage = new JLabel("Page 1 / 1");

    private List<RDV> loadedRows = List.of();
    private List<RDV> filteredRows = List.of();
    private int currentPage = 0;

    public FileAttentePanel(RdvService rdvService) {
        this.rdvService = Objects.requireNonNull(rdvService, "rdvService ne doit pas être nul");
        setLayout(new BorderLayout(12, 12));
        setBackground(Theme.BACKGROUND);
        setBorder(BorderFactory.createEmptyBorder(14, 16, 12, 16));

        txtDate.setText(LocalDate.now().toString());
        txtDate.addActionListener(_ -> chargerFile());
        cbMode.addActionListener(_ -> chargerFile());

        String[] colonnes = {"Ordre", "ID RDV", "Créneau", "Patient ID", "Médecin ID", "Statut"};
        tableModel = new DefaultTableModel(colonnes, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        table = new JTable(tableModel);
        table.setRowHeight(28);
        table.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        table.getTableHeader().setFont(new Font("Segoe UI", Font.BOLD, 13));

        add(buildHeaderPanel(), BorderLayout.NORTH);
        add(buildTableCard(), BorderLayout.CENTER);
        add(buildBottomPanel(), BorderLayout.SOUTH);

        addComponentListener(new ComponentAdapter() {
            @Override
            public void componentShown(ComponentEvent e) {
                txtDate.setText(LocalDate.now().toString());
                chargerFile();
            }
        });

        chargerFile();
    }

    private JPanel buildHeaderPanel() {
        JPanel card = new JPanel(new BorderLayout(8, 8));
        card.setBackground(Color.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Theme.BORDER),
                BorderFactory.createEmptyBorder(12, 16, 12, 16)
        ));

        JLabel title = new JLabel("File d'attente du jour");
        title.setFont(new Font("Segoe UI", Font.BOLD, 20));
        title.setForeground(Theme.PRIMARY);

        JPanel filters = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 2));
        filters.setOpaque(false);
        filters.add(new JLabel("Date (yyyy-MM-dd) :"));
        filters.add(txtDate);
        filters.add(new JLabel("Vue :"));
        filters.add(cbMode);
        filters.add(new JLabel("Patient ID :"));
        filters.add(txtFilterPatient);

        JButton btnFilter = new JButton("Filtrer");
        styleButton(btnFilter, false);
        btnFilter.addActionListener(_ -> applyFilterAndPage(0));
        filters.add(btnFilter);

        styleButton(btnActualiser, true);
        btnActualiser.addActionListener(_ -> chargerFile());
        filters.add(btnActualiser);

        card.add(title, BorderLayout.NORTH);
        card.add(filters, BorderLayout.SOUTH);
        return card;
    }

    private JPanel buildTableCard() {
        JPanel card = new JPanel(new BorderLayout(6, 6));
        card.setBackground(Color.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Theme.BORDER),
                BorderFactory.createEmptyBorder(10, 10, 10, 10)
        ));
        card.add(new JScrollPane(table), BorderLayout.CENTER);

        JPanel pagination = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 4));
        pagination.setOpaque(false);
        styleButton(btnPrev, false);
        styleButton(btnNext, false);
        btnPrev.addActionListener(_ -> applyFilterAndPage(Math.max(0, currentPage - 1)));
        btnNext.addActionListener(_ -> applyFilterAndPage(currentPage + 1));
        pagination.add(btnPrev);
        pagination.add(lblPage);
        pagination.add(btnNext);
        card.add(pagination, BorderLayout.SOUTH);

        return card;
    }

    private JPanel buildBottomPanel() {
        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 4));
        bottom.setOpaque(false);

        styleButton(btnAppeler, true);
        btnAppeler.addActionListener(_ -> onChangerStatutSelection(StatutRDV.EN_COURS));

        styleButton(btnTerminer, false);
        btnTerminer.addActionListener(_ -> onChangerStatutSelection(StatutRDV.TERMINE));

        styleButton(btnAbsent, false);
        btnAbsent.addActionListener(_ -> onChangerStatutSelection(StatutRDV.ABSENT));

        bottom.add(btnAppeler);
        bottom.add(btnTerminer);
        bottom.add(btnAbsent);
        return bottom;
    }

    private void styleButton(JButton btn, boolean primary) {
        btn.setFont(new Font("Segoe UI", Font.BOLD, 12));
        btn.setFocusPainted(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setOpaque(true);
        if (primary) {
            btn.setBackground(Theme.PRIMARY);
            btn.setForeground(Color.WHITE);
        } else {
            btn.setBackground(Theme.ACCENT_SOFT);
            btn.setForeground(Theme.PRIMARY);
        }
        btn.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(primary ? Theme.PRIMARY : Theme.BORDER),
                BorderFactory.createEmptyBorder(7, 12, 7, 12)
        ));
    }

    private void setBusy(boolean busy) {
        btnActualiser.setEnabled(!busy);
        btnAppeler.setEnabled(!busy);
        btnTerminer.setEnabled(!busy);
        btnAbsent.setEnabled(!busy);
    }

    private void chargerFile() {
        LocalDate date;
        try {
            date = LocalDate.parse(txtDate.getText().trim());
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Format de date invalide (attendu : yyyy-MM-dd).",
                    "Format invalide", JOptionPane.WARNING_MESSAGE);
            return;
        }
        boolean onlyWaiting = MODE_EN_ATTENTE.equals(cbMode.getSelectedItem());
        setBusy(true);

        new SwingWorker<List<RDV>, Void>() {
            @Override
            protected List<RDV> doInBackground() {
                return onlyWaiting
                        ? rdvService.consulterFileAttente(date)
                        : rdvService.consulterSuiviFileJour(date);
            }

            @Override
            protected void done() {
                setBusy(false);
                try {
                    loadedRows = get();
                    applyFilterAndPage(0);
                } catch (Exception ex) {
                    Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
                    JOptionPane.showMessageDialog(FileAttentePanel.this,
                            cause.getMessage(), "Erreur", JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }

    private void applyFilterAndPage(int requestedPage) {
        String patientFilter = txtFilterPatient.getText().trim();
        filteredRows = loadedRows.stream()
                .filter(r -> patientFilter.isEmpty() || String.valueOf(r.getIdPatient()).equals(patientFilter))
                .toList();

        int totalPages = Math.max(1, (int) Math.ceil((double) filteredRows.size() / PAGE_SIZE));
        currentPage = Math.max(0, Math.min(requestedPage, totalPages - 1));
        int start = currentPage * PAGE_SIZE;
        int end = Math.min(start + PAGE_SIZE, filteredRows.size());

        tableModel.setRowCount(0);
        for (int i = start; i < end; i++) {
            RDV rdv = filteredRows.get(i);
            String debut = rdv.getDateHeure() != null ? rdv.getDateHeure().toLocalTime().format(TIME_FORMATTER) : "?";
            String fin = rdv.getDateHeureFin() != null ? rdv.getDateHeureFin().toLocalTime().format(TIME_FORMATTER) : "?";
            tableModel.addRow(new Object[]{
                    i + 1,
                    rdv.getIdRdv(),
                    debut + " - " + fin,
                    rdv.getIdPatient(),
                    rdv.getIdMedecin(),
                    rdv.getStatut()
            });
        }
        lblPage.setText("Page " + (currentPage + 1) + " / " + totalPages + " (" + filteredRows.size() + ")");
        btnPrev.setEnabled(currentPage > 0);
        btnNext.setEnabled(currentPage + 1 < totalPages);
    }

    private void onChangerStatutSelection(StatutRDV statut) {
        int row = table.getSelectedRow();
        if (row == -1) {
            JOptionPane.showMessageDialog(
                    this,
                    "Sélectionnez un patient dans la file d'attente.",
                    "Info",
                    JOptionPane.WARNING_MESSAGE
            );
            return;
        }
        Long idRdv = Long.valueOf(tableModel.getValueAt(row, 1).toString());
        setBusy(true);

        new SwingWorker<Boolean, Void>() {
            @Override
            protected Boolean doInBackground() {
                return rdvService.changerStatut(idRdv, statut);
            }

            @Override
            protected void done() {
                setBusy(false);
                try {
                    boolean updated = get();
                    if (!updated) {
                        JOptionPane.showMessageDialog(
                                FileAttentePanel.this,
                                "Aucune ligne mise à jour pour le RDV #" + idRdv,
                                "Info",
                                JOptionPane.WARNING_MESSAGE
                        );
                        return;
                    }
                    chargerFile();
                } catch (Exception ex) {
                    Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
                    JOptionPane.showMessageDialog(FileAttentePanel.this,
                            cause.getMessage(), "Erreur", JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }
}
