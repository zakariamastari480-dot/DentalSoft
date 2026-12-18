package ma.dentalPro.ui.rdv;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Objects;
import java.util.function.Supplier;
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
import ma.dentalPro.domain.rdv.Rappel;
import ma.dentalPro.dto.security.authentication.UserPrincipal;
import ma.dentalPro.service.api.rdv.RappelService;
import ma.dentalPro.ui.view.palette.Theme;

/**
 * Écran de gestion et d'envoi des rappels de rendez-vous (ECRAN / EMAIL / SMS simulé).
 * Exécute les appels JDBC dans des SwingWorker (BNF-04) avec filtres et pagination (BF-36).
 */
public class RappelPanel extends JPanel {

    private static final DateTimeFormatter DT_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    private static final int PAGE_SIZE = 10;

    private final RappelService rappelService;
    private final Supplier<UserPrincipal> actorSupplier;

    private final DefaultTableModel tableModel;
    private final JTable table;

    private final JTextField txtFilterRdvId = new JTextField(8);
    private final JComboBox<String> cbFilterCanal = new JComboBox<>(new String[]{"TOUS", "ECRAN", "EMAIL", "SMS"});
    private final JLabel lblPageInfo = new JLabel("Page 1 / 1");
    private final JButton btnPrevPage = new JButton("< Précédent");
    private final JButton btnNextPage = new JButton("Suivant >");

    private final JTextField txtIdRdv = new JTextField(10);
    private final JComboBox<String> cbCanal = new JComboBox<>(new String[]{"ECRAN", "EMAIL", "SMS"});
    private final JTextField txtDateEnvoi = new JTextField(LocalDateTime.now().plusHours(1).format(DT_FMT), 16);
    private final JTextField txtMessage = new JTextField(20);

    private final JButton btnRefresh = new JButton("Actualiser");
    private final JButton btnSendNow = new JButton("Envoyer rappel simulé");
    private final JButton btnSchedule = new JButton("Programmer rappel");
    private final JButton btnMarkSent = new JButton("Marquer envoyé");
    private final JButton btnDelete = new JButton("Supprimer");

    private List<Rappel> allRappels = List.of();
    private List<Rappel> filteredRappels = List.of();
    private int currentPage = 0;

    public RappelPanel(RappelService rappelService, Supplier<UserPrincipal> actorSupplier) {
        this.rappelService = Objects.requireNonNull(rappelService, "rappelService est obligatoire");
        this.actorSupplier = Objects.requireNonNull(actorSupplier, "actorSupplier est obligatoire");

        setLayout(new BorderLayout(12, 12));
        setBackground(Theme.BACKGROUND);
        setBorder(BorderFactory.createEmptyBorder(14, 16, 12, 16));

        String[] cols = {"ID", "ID RDV", "Canal", "Date d'envoi", "État", "Message"};
        tableModel = new DefaultTableModel(cols, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        table = new JTable(tableModel);
        table.setRowHeight(28);
        table.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        table.getTableHeader().setFont(new Font("Segoe UI", Font.BOLD, 13));

        add(buildHeader(), BorderLayout.NORTH);
        add(buildBody(), BorderLayout.CENTER);

        wireActions();
        chargerRappels();
    }

    private JPanel buildHeader() {
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(Color.WHITE);
        header.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Theme.BORDER),
                BorderFactory.createEmptyBorder(14, 18, 14, 18)
        ));

        JLabel title = new JLabel("Gestion des Rappels de Rendez-vous");
        title.setFont(new Font("Segoe UI", Font.BOLD, 20));
        title.setForeground(Theme.PRIMARY);

        JLabel sub = new JLabel("Envoi de notifications simulées (Écran, Email, SMS) et programmation des rappels");
        sub.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        sub.setForeground(Theme.TEXT_MUTED);

        JPanel left = new JPanel(new BorderLayout(0, 4));
        left.setOpaque(false);
        left.add(title, BorderLayout.NORTH);
        left.add(sub, BorderLayout.SOUTH);

        styleButton(btnRefresh, false);
        header.add(left, BorderLayout.WEST);
        header.add(btnRefresh, BorderLayout.EAST);
        return header;
    }

    private JPanel buildBody() {
        JPanel body = new JPanel(new BorderLayout(12, 0));
        body.setOpaque(false);

        // Left: Filter + Table + Pagination
        JPanel listCard = new JPanel(new BorderLayout(8, 8));
        listCard.setBackground(Color.WHITE);
        listCard.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Theme.BORDER),
                BorderFactory.createEmptyBorder(12, 12, 12, 12)
        ));

        JPanel filterBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        filterBar.setOpaque(false);
        filterBar.add(new JLabel("Filtrer ID RDV :"));
        filterBar.add(txtFilterRdvId);
        filterBar.add(new JLabel("Canal :"));
        filterBar.add(cbFilterCanal);
        JButton btnFilter = new JButton("Filtrer");
        styleButton(btnFilter, false);
        btnFilter.addActionListener(e -> applyFiltersAndPagination(0));
        filterBar.add(btnFilter);
        listCard.add(filterBar, BorderLayout.NORTH);

        listCard.add(new JScrollPane(table), BorderLayout.CENTER);

        JPanel bottomBar = new JPanel();
        bottomBar.setLayout(new javax.swing.BoxLayout(bottomBar, javax.swing.BoxLayout.Y_AXIS));
        bottomBar.setOpaque(false);

        JPanel rowActions = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        rowActions.setOpaque(false);
        styleButton(btnMarkSent, false);
        styleButton(btnDelete, false);
        rowActions.add(btnMarkSent);
        rowActions.add(btnDelete);

        JPanel pagination = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 2));
        pagination.setOpaque(false);
        styleButton(btnPrevPage, false);
        styleButton(btnNextPage, false);
        pagination.add(btnPrevPage);
        pagination.add(lblPageInfo);
        pagination.add(btnNextPage);

        bottomBar.add(rowActions);
        bottomBar.add(pagination);
        listCard.add(bottomBar, BorderLayout.SOUTH);

        // Right: Creation / Simulated Send Form
        JPanel formCard = new JPanel(new GridBagLayout());
        formCard.setBackground(Color.WHITE);
        formCard.setPreferredSize(new Dimension(340, 0));
        formCard.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Theme.BORDER),
                BorderFactory.createEmptyBorder(14, 14, 14, 14)
        ));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(6, 4, 6, 4);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.anchor = GridBagConstraints.NORTHWEST;
        gbc.weightx = 1.0;

        int row = 0;
        JLabel formTitle = new JLabel("Nouveau rappel");
        formTitle.setFont(new Font("Segoe UI", Font.BOLD, 15));
        formTitle.setForeground(Theme.PRIMARY);
        gbc.gridx = 0; gbc.gridy = row++; gbc.gridwidth = 2;
        formCard.add(formTitle, gbc);

        gbc.gridwidth = 1;
        addField(formCard, gbc, row++, "ID RDV * :", txtIdRdv);
        addField(formCard, gbc, row++, "Canal * :", cbCanal);
        addField(formCard, gbc, row++, "Date (yyyy-MM-dd HH:mm) :", txtDateEnvoi);
        addField(formCard, gbc, row++, "Message :", txtMessage);

        styleButton(btnSendNow, true);
        styleButton(btnSchedule, false);

        gbc.gridx = 0; gbc.gridy = row++; gbc.gridwidth = 2;
        formCard.add(btnSendNow, gbc);
        gbc.gridy = row++;
        formCard.add(btnSchedule, gbc);

        gbc.gridy = row; gbc.weighty = 1.0;
        formCard.add(new JLabel(""), gbc);

        body.add(listCard, BorderLayout.CENTER);
        body.add(formCard, BorderLayout.EAST);
        return body;
    }

    private void addField(JPanel panel, GridBagConstraints gbc, int row, String label, java.awt.Component comp) {
        gbc.gridx = 0; gbc.gridy = row; gbc.weightx = 0.0;
        JLabel lbl = new JLabel(label);
        lbl.setFont(new Font("Segoe UI", Font.BOLD, 12));
        lbl.setForeground(Theme.TEXT_MUTED);
        panel.add(lbl, gbc);

        gbc.gridx = 1; gbc.weightx = 1.0;
        panel.add(comp, gbc);
    }

    private void styleButton(JButton btn, boolean primary) {
        btn.setFont(new Font("Segoe UI", Font.BOLD, 12));
        btn.setFocusPainted(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        if (primary) {
            btn.setBackground(Theme.PRIMARY);
            btn.setForeground(Color.WHITE);
        } else {
            btn.setBackground(Theme.ACCENT_SOFT);
            btn.setForeground(Theme.PRIMARY);
        }
        btn.setOpaque(true);
        btn.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(primary ? Theme.PRIMARY : Theme.BORDER),
                BorderFactory.createEmptyBorder(7, 12, 7, 12)
        ));
    }

    private void wireActions() {
        btnRefresh.addActionListener(e -> chargerRappels());
        btnSendNow.addActionListener(e -> envoyerRappelSimule());
        btnSchedule.addActionListener(e -> programmerRappel());
        btnMarkSent.addActionListener(e -> marquerSelectionEnvoye());
        btnDelete.addActionListener(e -> supprimerSelection());
        btnPrevPage.addActionListener(e -> applyFiltersAndPagination(Math.max(0, currentPage - 1)));
        btnNextPage.addActionListener(e -> applyFiltersAndPagination(currentPage + 1));
    }

    private void setBusy(boolean busy) {
        btnRefresh.setEnabled(!busy);
        btnSendNow.setEnabled(!busy);
        btnSchedule.setEnabled(!busy);
        btnMarkSent.setEnabled(!busy);
        btnDelete.setEnabled(!busy);
    }

    public void chargerRappels() {
        UserPrincipal actor = actorSupplier.get();
        setBusy(true);
        new SwingWorker<List<Rappel>, Void>() {
            @Override
            protected List<Rappel> doInBackground() {
                return rappelService.listerTousLesRappels(actor);
            }

            @Override
            protected void done() {
                setBusy(false);
                try {
                    allRappels = get();
                    applyFiltersAndPagination(0);
                } catch (Exception ex) {
                    showError("Chargement impossible", unwrap(ex));
                }
            }
        }.execute();
    }

    private void applyFiltersAndPagination(int requestedPage) {
        String rdvFilter = txtFilterRdvId.getText().trim();
        String canalFilter = String.valueOf(cbFilterCanal.getSelectedItem());

        filteredRappels = allRappels.stream()
                .filter(r -> rdvFilter.isEmpty() || String.valueOf(r.getIdRdv()).equals(rdvFilter))
                .filter(r -> "TOUS".equals(canalFilter) || canalFilter.equalsIgnoreCase(r.getCanal()))
                .toList();

        int totalPages = Math.max(1, (int) Math.ceil((double) filteredRappels.size() / PAGE_SIZE));
        currentPage = Math.max(0, Math.min(requestedPage, totalPages - 1));

        int start = currentPage * PAGE_SIZE;
        int end = Math.min(start + PAGE_SIZE, filteredRappels.size());

        tableModel.setRowCount(0);
        for (int i = start; i < end; i++) {
            Rappel r = filteredRappels.get(i);
            tableModel.addRow(new Object[]{
                    r.getIdRappel(),
                    r.getIdRdv(),
                    r.getCanal(),
                    r.getDateEnvoi() != null ? r.getDateEnvoi().format(DT_FMT) : "-",
                    r.isEnvoye() ? "ENVOYÉ" : "PROGRAMMÉ",
                    r.getMessage()
            });
        }
        lblPageInfo.setText("Page " + (currentPage + 1) + " / " + totalPages + " (" + filteredRappels.size() + ")");
        btnPrevPage.setEnabled(currentPage > 0);
        btnNextPage.setEnabled(currentPage + 1 < totalPages);
    }

    private void envoyerRappelSimule() {
        Long idRdv = parseRdvId();
        if (idRdv == null) return;
        String canal = String.valueOf(cbCanal.getSelectedItem());
        String msg = txtMessage.getText();
        UserPrincipal actor = actorSupplier.get();

        setBusy(true);
        new SwingWorker<Rappel, Void>() {
            @Override
            protected Rappel doInBackground() {
                return rappelService.envoyerRappelSimule(actor, idRdv, canal, msg);
            }

            @Override
            protected void done() {
                setBusy(false);
                try {
                    Rappel sent = get();
                    txtMessage.setText("");
                    JOptionPane.showMessageDialog(
                            RappelPanel.this,
                            "Notification [" + sent.getCanal() + "] simulée et enregistrée :\n" + sent.getMessage(),
                            "Rappel envoyé",
                            JOptionPane.INFORMATION_MESSAGE
                    );
                    chargerRappels();
                } catch (Exception ex) {
                    showError("Envoi impossible", unwrap(ex));
                }
            }
        }.execute();
    }

    private void programmerRappel() {
        Long idRdv = parseRdvId();
        if (idRdv == null) return;
        LocalDateTime dateEnvoi;
        try {
            dateEnvoi = LocalDateTime.parse(txtDateEnvoi.getText().trim(), DT_FMT);
        } catch (Exception ex) {
            showError("Format de date invalide", "Utilisez le format yyyy-MM-dd HH:mm (ex: 2026-12-18 09:00).");
            return;
        }
        String canal = String.valueOf(cbCanal.getSelectedItem());
        String msg = txtMessage.getText();
        UserPrincipal actor = actorSupplier.get();

        setBusy(true);
        new SwingWorker<Rappel, Void>() {
            @Override
            protected Rappel doInBackground() {
                return rappelService.programmerRappel(actor, idRdv, canal, dateEnvoi, msg);
            }

            @Override
            protected void done() {
                setBusy(false);
                try {
                    get();
                    txtMessage.setText("");
                    JOptionPane.showMessageDialog(
                            RappelPanel.this,
                            "Rappel programmé avec succès pour le " + dateEnvoi.format(DT_FMT) + ".",
                            "Rappel programmé",
                            JOptionPane.INFORMATION_MESSAGE
                    );
                    chargerRappels();
                } catch (Exception ex) {
                    showError("Programmation impossible", unwrap(ex));
                }
            }
        }.execute();
    }

    private void marquerSelectionEnvoye() {
        Long idRappel = getSelectedRappelId();
        if (idRappel == null) return;
        UserPrincipal actor = actorSupplier.get();

        setBusy(true);
        new SwingWorker<Boolean, Void>() {
            @Override
            protected Boolean doInBackground() {
                return rappelService.marquerEnvoye(actor, idRappel);
            }

            @Override
            protected void done() {
                setBusy(false);
                try {
                    get();
                    chargerRappels();
                } catch (Exception ex) {
                    showError("Mise à jour impossible", unwrap(ex));
                }
            }
        }.execute();
    }

    private void supprimerSelection() {
        Long idRappel = getSelectedRappelId();
        if (idRappel == null) return;
        UserPrincipal actor = actorSupplier.get();

        setBusy(true);
        new SwingWorker<Boolean, Void>() {
            @Override
            protected Boolean doInBackground() {
                return rappelService.supprimerRappel(actor, idRappel);
            }

            @Override
            protected void done() {
                setBusy(false);
                try {
                    get();
                    chargerRappels();
                } catch (Exception ex) {
                    showError("Suppression impossible", unwrap(ex));
                }
            }
        }.execute();
    }

    private Long parseRdvId() {
        try {
            return Long.parseLong(txtIdRdv.getText().trim());
        } catch (NumberFormatException ex) {
            showError("ID RDV invalide", "Saisissez un numéro d'identifiant RDV valide.");
            return null;
        }
    }

    private Long getSelectedRappelId() {
        int row = table.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Sélectionnez un rappel dans le tableau.", "Sélection requise",
                    JOptionPane.WARNING_MESSAGE);
            return null;
        }
        return Long.valueOf(tableModel.getValueAt(row, 0).toString());
    }

    private String unwrap(Throwable ex) {
        Throwable c = ex.getCause() != null ? ex.getCause() : ex;
        return c.getMessage() != null ? c.getMessage() : c.toString();
    }

    private void showError(String title, String message) {
        JOptionPane.showMessageDialog(this, message, title, JOptionPane.ERROR_MESSAGE);
    }
}
