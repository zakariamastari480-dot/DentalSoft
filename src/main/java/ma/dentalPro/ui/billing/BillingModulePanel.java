package ma.dentalPro.ui.billing;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Desktop;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.io.File;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.Locale;
import java.util.function.Supplier;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;

public class BillingModulePanel extends JPanel {

    private static final String TAB_FACTURES = "FACTURES";
    private static final String TAB_CHARGES = "CHARGES";
    private static final String TAB_DASHBOARD = "DASHBOARD";

    private final Supplier<Connection> connectionSupplier;
    private final Runnable onRefreshCallback;

    private final CardLayout tabCardLayout = new CardLayout();
    private final JPanel tabContentPanel = new JPanel(tabCardLayout);

    private JButton btnTabFactures;
    private JButton btnTabCharges;
    private JButton btnTabDashboard;

    // Onglet Facturation & Paiements
    private DefaultTableModel facturesModel;
    private JTable facturesTable;
    private JTextField txtFactureId;
    private JTextField txtMontantPaiement;
    private JComboBox<String> cmbModePaiement;

    // Onglet Charges Cabinet
    private DefaultTableModel chargesModel;
    private JTable chargesTable;
    private JTextField txtChargeCabinetId;
    private JTextField txtChargeLibelle;
    private JTextField txtChargeCategorie;
    private JTextField txtChargeMontant;

    // Onglet Tableau de Bord
    private JLabel lblRecettesValue;
    private JLabel lblChargesValue;
    private JLabel lblSoldeValue;
    private JLabel lblCaValue;

    public BillingModulePanel(Supplier<Connection> connectionSupplier) {
        this(connectionSupplier, null);
    }

    public BillingModulePanel(Supplier<Connection> connectionSupplier, Runnable onRefreshCallback) {
        this.connectionSupplier = connectionSupplier;
        this.onRefreshCallback = onRefreshCallback;

        setLayout(new BorderLayout(0, 12));
        setBackground(new Color(241, 245, 249));
        setBorder(new EmptyBorder(16, 18, 16, 18));

        add(buildTopNavigationBar(), BorderLayout.NORTH);

        tabContentPanel.setOpaque(false);
        tabContentPanel.add(buildFacturesTab(), TAB_FACTURES);
        tabContentPanel.add(buildChargesTab(), TAB_CHARGES);
        tabContentPanel.add(buildDashboardTab(), TAB_DASHBOARD);
        add(tabContentPanel, BorderLayout.CENTER);

        switchTab(TAB_FACTURES);
        refreshAllData();
    }

    public void refreshAllAsync() {
        SwingUtilities.invokeLater(this::refreshAllData);
    }

    public void refreshAllData() {
        loadFactures();
        loadCharges();
        loadDashboardKpis();
        if (onRefreshCallback != null) {
            onRefreshCallback.run();
        }
    }

    private JPanel buildTopNavigationBar() {
        JPanel bar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        bar.setOpaque(false);

        btnTabFactures = createNavTabButton("Facturation & Paiements", TAB_FACTURES);
        btnTabCharges = createNavTabButton("Charges Cabinet", TAB_CHARGES);
        btnTabDashboard = createNavTabButton("Tableau de Bord", TAB_DASHBOARD);

        bar.add(btnTabFactures);
        bar.add(btnTabCharges);
        bar.add(btnTabDashboard);
        return bar;
    }

    private JButton createNavTabButton(String title, String targetTab) {
        JButton btn = new JButton(title);
        btn.setFont(new Font("Segoe UI", Font.BOLD, 13));
        btn.setFocusPainted(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setBorder(new EmptyBorder(9, 16, 9, 16));
        btn.addActionListener(e -> switchTab(targetTab));
        return btn;
    }

    private void switchTab(String targetTab) {
        tabCardLayout.show(tabContentPanel, targetTab);
        styleTabButton(btnTabFactures, TAB_FACTURES.equals(targetTab));
        styleTabButton(btnTabCharges, TAB_CHARGES.equals(targetTab));
        styleTabButton(btnTabDashboard, TAB_DASHBOARD.equals(targetTab));
    }

    private void styleTabButton(JButton btn, boolean active) {
        if (active) {
            btn.setBackground(Color.WHITE);
            btn.setForeground(new Color(15, 23, 42));
            btn.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(0, 0, 3, 0, new Color(13, 148, 136)),
                    new EmptyBorder(9, 16, 6, 16)
            ));
        } else {
            btn.setBackground(new Color(226, 232, 240));
            btn.setForeground(new Color(71, 85, 105));
            btn.setBorder(new EmptyBorder(9, 16, 9, 16));
        }
    }

    // ==================== ONGLET 1 : FACTURES & PAIEMENTS ====================

    private JPanel buildFacturesTab() {
        JPanel card = createCardContainer();

        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        header.add(createSectionHeader(
                "Factures & Encaissements",
                "Sélectionnez une facture pour pré-remplir son identifiant, enregistrer un paiement ou exporter son PDF."
        ), BorderLayout.WEST);

        JButton btnActualiser = createSecondaryButton("Actualiser");
        btnActualiser.addActionListener(e -> loadFactures());
        header.add(btnActualiser, BorderLayout.EAST);

        facturesModel = new DefaultTableModel(
                new Object[]{"ID", "Numéro", "Consultation", "Émission", "Net", "Reste", "Statut"}, 0
        ) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        facturesTable = new JTable(facturesModel);
        styleTable(facturesTable);
        facturesTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        facturesTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                onFactureRowSelected();
            }
        });

        JScrollPane scrollPane = new JScrollPane(facturesTable);
        scrollPane.setBorder(BorderFactory.createLineBorder(new Color(226, 232, 240)));

        JPanel formCard = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 8));
        formCard.setBackground(new Color(248, 250, 252));
        formCard.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(226, 232, 240)),
                new EmptyBorder(6, 10, 6, 10)
        ));

        txtFactureId = new JTextField(7);
        txtFactureId.setEditable(false);
        txtMontantPaiement = new JTextField(10);
        cmbModePaiement = new JComboBox<>(new String[]{"ESPECES", "CARTE", "VIREMENT", "CHEQUE"});

        JButton btnPay = createPrimaryButton("+ Enregistrer paiement");
        btnPay.addActionListener(e -> handleRegisterPayment());

        JButton btnExportPdf = createSecondaryButton("Exporter PDF");
        btnExportPdf.addActionListener(e -> handleExportFacturePdf());

        formCard.add(createFieldLabel("ID Facture"));
        formCard.add(txtFactureId);
        formCard.add(createFieldLabel("Montant (DH)"));
        formCard.add(txtMontantPaiement);
        formCard.add(createFieldLabel("Mode"));
        formCard.add(cmbModePaiement);
        formCard.add(Box.createHorizontalStrut(6));
        formCard.add(btnPay);
        formCard.add(Box.createHorizontalStrut(4));
        formCard.add(btnExportPdf);

        card.add(header, BorderLayout.NORTH);
        card.add(scrollPane, BorderLayout.CENTER);
        card.add(formCard, BorderLayout.SOUTH);
        return card;
    }

    private void onFactureRowSelected() {
        int row = facturesTable.getSelectedRow();
        if (row < 0) {
            return;
        }
        Object idVal = facturesModel.getValueAt(row, 0);
        Object resteVal = facturesModel.getValueAt(row, 5);
        if (idVal != null) {
            txtFactureId.setText(String.valueOf(idVal));
        }
        if (resteVal != null) {
            txtMontantPaiement.setText(String.valueOf(resteVal));
        }
    }

    private void loadFactures() {
        String sql = """
                SELECT id_facture, numero_facture, id_consultation, date_emission,
                       montant_net, reste_a_payer, statut
                FROM factures
                ORDER BY id_facture DESC
                """;
        facturesModel.setRowCount(0);
        try (Connection cn = connectionSupplier.get();
             PreparedStatement ps = cn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                facturesModel.addRow(new Object[]{
                        rs.getLong("id_facture"),
                        rs.getString("numero_facture"),
                        rs.getLong("id_consultation"),
                        String.valueOf(rs.getDate("date_emission")),
                        formatMoney(rs.getBigDecimal("montant_net")),
                        formatMoney(rs.getBigDecimal("reste_a_payer")),
                        rs.getString("statut")
                });
            }
        } catch (SQLException ex) {
            showError("Erreur lors du chargement des factures : " + ex.getMessage());
        }
    }

    private void handleRegisterPayment() {
        String rawId = txtFactureId.getText().trim();
        String rawMontant = txtMontantPaiement.getText().trim().replace(',', '.');
        String mode = (String) cmbModePaiement.getSelectedItem();

        if (rawId.isEmpty()) {
            showWarning("Sélectionnez d'abord une facture dans le tableau.");
            return;
        }

        long idFacture;
        BigDecimal montant;
        try {
            idFacture = Long.parseLong(rawId);
            montant = new BigDecimal(rawMontant);
        } catch (NumberFormatException ex) {
            showWarning("Identifiant ou montant invalide.");
            return;
        }

        if (montant.compareTo(BigDecimal.ZERO) <= 0) {
            showWarning("Le montant du paiement doit être strictement supérieur à 0.");
            return;
        }

        String selectSql = "SELECT reste_a_payer, statut FROM factures WHERE id_facture = ? FOR UPDATE";
        String insertPaySql = "INSERT INTO paiements (id_facture, date_paiement, mode_paiement, montant) VALUES (?, ?, ?, ?)";
        String updateFactureSql = "UPDATE factures SET reste_a_payer = ?, statut = ? WHERE id_facture = ?";

        try (Connection cn = connectionSupplier.get()) {
            boolean prevAutoCommit = cn.getAutoCommit();
            cn.setAutoCommit(false);
            try {
                BigDecimal resteActuel;
                String statutActuel;
                try (PreparedStatement ps = cn.prepareStatement(selectSql)) {
                    ps.setLong(1, idFacture);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next()) {
                            cn.rollback();
                            showWarning("Facture introuvable : #" + idFacture);
                            return;
                        }
                        resteActuel = rs.getBigDecimal("reste_a_payer");
                        statutActuel = rs.getString("statut");
                    }
                }

                if ("ANNULEE".equalsIgnoreCase(statutActuel)) {
                    cn.rollback();
                    showWarning("Impossible d'encaisser une facture annulée.");
                    return;
                }

                if (resteActuel == null) {
                    resteActuel = BigDecimal.ZERO;
                }

                if (montant.compareTo(resteActuel) > 0) {
                    cn.rollback();
                    showWarning("Le montant (" + formatMoney(montant) + ") dépasse le reste à payer (" + formatMoney(resteActuel) + ").");
                    return;
                }

                BigDecimal nouveauReste = resteActuel.subtract(montant).setScale(2, RoundingMode.HALF_UP);
                String nouveauStatut = (nouveauReste.compareTo(BigDecimal.ZERO) == 0)
                        ? "PAYEE"
                        : "PARTIELLEMENT_PAYEE";

                try (PreparedStatement psInsert = cn.prepareStatement(insertPaySql)) {
                    psInsert.setLong(1, idFacture);
                    psInsert.setDate(2, Date.valueOf(LocalDate.now()));
                    psInsert.setString(3, mode);
                    psInsert.setBigDecimal(4, montant.setScale(2, RoundingMode.HALF_UP));
                    psInsert.executeUpdate();
                }

                try (PreparedStatement psUpdate = cn.prepareStatement(updateFactureSql)) {
                    psUpdate.setBigDecimal(1, nouveauReste);
                    psUpdate.setString(2, nouveauStatut);
                    psUpdate.setLong(3, idFacture);
                    psUpdate.executeUpdate();
                }

                cn.commit();
                txtMontantPaiement.setText("");
                refreshAllData();
                showInfo("Paiement enregistré avec succès. Nouveau statut : " + nouveauStatut);
            } catch (Exception ex) {
                cn.rollback();
                throw ex;
            } finally {
                cn.setAutoCommit(prevAutoCommit);
            }
        } catch (Exception ex) {
            showError("Erreur lors de l'enregistrement du paiement : " + ex.getMessage());
        }
    }

    private void handleExportFacturePdf() {
        String rawId = txtFactureId.getText().trim();
        if (rawId.isEmpty()) {
            showWarning("Sélectionnez une facture dans le tableau avant d'exporter le PDF.");
            return;
        }

        long idFacture;
        try {
            idFacture = Long.parseLong(rawId);
        } catch (NumberFormatException ex) {
            showWarning("Identifiant de facture invalide : " + rawId);
            return;
        }

        String defaultFileName = "Facture_" + idFacture + ".pdf";
        int selectedRow = facturesTable.getSelectedRow();
        if (selectedRow >= 0 && facturesModel.getValueAt(selectedRow, 1) != null) {
            defaultFileName = facturesModel.getValueAt(selectedRow, 1) + ".pdf";
        }

        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Enregistrer la facture en PDF");
        chooser.setSelectedFile(new File(System.getProperty("user.home"), "Downloads/" + defaultFileName));

        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }

        File file = chooser.getSelectedFile();
        if (!file.getName().toLowerCase(Locale.ROOT).endsWith(".pdf")) {
            file = new File(file.getParentFile(), file.getName() + ".pdf");
        }

        final File targetFile = file;
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() throws Exception {
                try (Connection cn = connectionSupplier.get()) {
                    FacturePdfExporter.exportFactureToPdf(cn, idFacture, targetFile);
                }
                return null;
            }

            @Override
            protected void done() {
                try {
                    get();
                    showInfo("PDF téléchargé : " + targetFile.getAbsolutePath());
                    if (Desktop.isDesktopSupported()) {
                        Desktop.getDesktop().open(targetFile);
                    }
                } catch (Exception ex) {
                    showError("Échec de l'export PDF : " + ex.getMessage());
                }
            }
        }.execute();
    }

    // ==================== ONGLET 2 : CHARGES CABINET ====================

    private JPanel buildChargesTab() {
        JPanel card = createCardContainer();

        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        header.add(createSectionHeader(
                "Charges du Cabinet",
                "Suivi des dépenses opérationnelles rattachées au cabinet."
        ), BorderLayout.WEST);

        JButton btnActualiser = createSecondaryButton("Actualiser");
        btnActualiser.addActionListener(e -> loadCharges());
        header.add(btnActualiser, BorderLayout.EAST);

        chargesModel = new DefaultTableModel(
                new Object[]{"ID", "Cabinet", "Libellé", "Catégorie", "Montant", "Date"}, 0
        ) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        chargesTable = new JTable(chargesModel);
        styleTable(chargesTable);

        JScrollPane scrollPane = new JScrollPane(chargesTable);
        scrollPane.setBorder(BorderFactory.createLineBorder(new Color(226, 232, 240)));

        JPanel formCard = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 8));
        formCard.setBackground(new Color(248, 250, 252));
        formCard.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(226, 232, 240)),
                new EmptyBorder(6, 10, 6, 10)
        ));

        txtChargeCabinetId = new JTextField("1", 5);
        txtChargeLibelle = new JTextField(18);
        txtChargeCategorie = new JTextField(12);
        txtChargeMontant = new JTextField(9);

        JButton btnAddCharge = createPrimaryButton("+ Ajouter charge");
        btnAddCharge.addActionListener(e -> handleAddCharge());

        formCard.add(createFieldLabel("Cabinet"));
        formCard.add(txtChargeCabinetId);
        formCard.add(createFieldLabel("Libellé"));
        formCard.add(txtChargeLibelle);
        formCard.add(createFieldLabel("Catégorie"));
        formCard.add(txtChargeCategorie);
        formCard.add(createFieldLabel("Montant"));
        formCard.add(txtChargeMontant);
        formCard.add(Box.createHorizontalStrut(6));
        formCard.add(btnAddCharge);

        card.add(header, BorderLayout.NORTH);
        card.add(scrollPane, BorderLayout.CENTER);
        card.add(formCard, BorderLayout.SOUTH);
        return card;
    }

    private void loadCharges() {
        String sql = """
                SELECT id_charge, id_cabinet, libelle, categorie, montant, date_charge
                FROM charges
                ORDER BY id_charge DESC
                """;
        chargesModel.setRowCount(0);
        try (Connection cn = connectionSupplier.get();
             PreparedStatement ps = cn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                chargesModel.addRow(new Object[]{
                        rs.getLong("id_charge"),
                        rs.getLong("id_cabinet"),
                        rs.getString("libelle"),
                        rs.getString("categorie"),
                        formatMoney(rs.getBigDecimal("montant")),
                        String.valueOf(rs.getDate("date_charge"))
                });
            }
        } catch (SQLException ex) {
            showError("Erreur lors du chargement des charges : " + ex.getMessage());
        }
    }

    private void handleAddCharge() {
        String rawCab = txtChargeCabinetId.getText().trim();
        String libelle = txtChargeLibelle.getText().trim();
        String categorie = txtChargeCategorie.getText().trim();
        String rawMontant = txtChargeMontant.getText().trim().replace(',', '.');

        if (rawCab.isEmpty() || libelle.isEmpty() || rawMontant.isEmpty()) {
            showWarning("Renseignez au minimum le cabinet, le libellé et le montant.");
            return;
        }

        long idCabinet;
        BigDecimal montant;
        try {
            idCabinet = Long.parseLong(rawCab);
            montant = new BigDecimal(rawMontant);
        } catch (NumberFormatException ex) {
            showWarning("Identifiant cabinet ou montant invalide.");
            return;
        }

        if (montant.compareTo(BigDecimal.ZERO) <= 0) {
            showWarning("Le montant de la charge doit être supérieur à 0.");
            return;
        }

        String sql = """
                INSERT INTO charges (id_cabinet, libelle, categorie, montant, date_charge)
                VALUES (?, ?, ?, ?, ?)
                """;
        try (Connection cn = connectionSupplier.get();
             PreparedStatement ps = cn.prepareStatement(sql)) {
            ps.setLong(1, idCabinet);
            ps.setString(2, libelle);
            ps.setString(3, categorie.isEmpty() ? "Général" : categorie);
            ps.setBigDecimal(4, montant.setScale(2, RoundingMode.HALF_UP));
            ps.setDate(5, Date.valueOf(LocalDate.now()));
            ps.executeUpdate();

            txtChargeLibelle.setText("");
            txtChargeCategorie.setText("");
            txtChargeMontant.setText("");
            refreshAllData();
            showInfo("Charge ajoutée avec succès.");
        } catch (SQLException ex) {
            showError("Erreur lors de l'ajout de la charge : " + ex.getMessage());
        }
    }

    // ==================== ONGLET 3 : TABLEAU DE BORD ====================

    private JPanel buildDashboardTab() {
        JPanel card = createCardContainer();

        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        header.add(createSectionHeader(
                "Tableau de Bord Financier",
                "Synthèse en temps réel des encaissements, charges, solde net et chiffre d'affaires."
        ), BorderLayout.WEST);

        JButton btnRecalculer = createPrimaryButton("Recalculer");
        btnRecalculer.addActionListener(e -> loadDashboardKpis());
        header.add(btnRecalculer, BorderLayout.EAST);

        JPanel grid = new JPanel(new GridLayout(2, 2, 16, 16));
        grid.setOpaque(false);
        grid.setBorder(new EmptyBorder(12, 0, 0, 0));

        lblRecettesValue = createKpiValueLabel(new Color(5, 150, 105));
        lblChargesValue = createKpiValueLabel(new Color(220, 38, 38));
        lblSoldeValue = createKpiValueLabel(new Color(5, 150, 105));
        lblCaValue = createKpiValueLabel(new Color(15, 23, 42));

        grid.add(createKpiCard("Recettes encaissées", "Total des paiements reçus", lblRecettesValue));
        grid.add(createKpiCard("Charges cabinet", "Total des dépenses enregistrées", lblChargesValue));
        grid.add(createKpiCard("Solde net", "Recettes − Charges", lblSoldeValue));
        grid.add(createKpiCard("Chiffre d'affaires", "Montant net facturé", lblCaValue));

        card.add(header, BorderLayout.NORTH);
        card.add(grid, BorderLayout.CENTER);
        return card;
    }

    private void loadDashboardKpis() {
        String sqlRecettes = "SELECT COALESCE(SUM(montant), 0) AS total FROM paiements";
        String sqlCharges = "SELECT COALESCE(SUM(montant), 0) AS total FROM charges";
        String sqlCa = "SELECT COALESCE(SUM(montant_net), 0) AS total FROM factures WHERE COALESCE(statut, '') <> 'ANNULEE'";

        BigDecimal recettes = BigDecimal.ZERO;
        BigDecimal charges = BigDecimal.ZERO;
        BigDecimal ca = BigDecimal.ZERO;

        try (Connection cn = connectionSupplier.get()) {
            try (PreparedStatement ps = cn.prepareStatement(sqlRecettes);
                 ResultSet rs = ps.executeQuery()) {
                if (rs.next()) recettes = rs.getBigDecimal("total");
            }
            try (PreparedStatement ps = cn.prepareStatement(sqlCharges);
                 ResultSet rs = ps.executeQuery()) {
                if (rs.next()) charges = rs.getBigDecimal("total");
            }
            try (PreparedStatement ps = cn.prepareStatement(sqlCa);
                 ResultSet rs = ps.executeQuery()) {
                if (rs.next()) ca = rs.getBigDecimal("total");
            }

            BigDecimal solde = recettes.subtract(charges);
            lblRecettesValue.setText(formatMoney(recettes));
            lblChargesValue.setText(formatMoney(charges));
            lblSoldeValue.setText(formatMoney(solde));
            lblSoldeValue.setForeground(solde.compareTo(BigDecimal.ZERO) < 0
                    ? new Color(220, 38, 38)
                    : new Color(5, 150, 105));
            lblCaValue.setText(formatMoney(ca));
        } catch (SQLException ex) {
            showError("Erreur lors du calcul des indicateurs : " + ex.getMessage());
        }
    }

    // ==================== HELPERS UI ====================

    private JPanel createCardContainer() {
        JPanel p = new JPanel(new BorderLayout(0, 12));
        p.setBackground(Color.WHITE);
        p.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(203, 213, 225)),
                new EmptyBorder(16, 18, 16, 18)
        ));
        return p;
    }

    private JPanel createSectionHeader(String title, String subtitle) {
        JPanel box = new JPanel();
        box.setLayout(new BoxLayout(box, BoxLayout.Y_AXIS));
        box.setOpaque(false);

        JLabel lblTitle = new JLabel(title);
        lblTitle.setFont(new Font("Segoe UI", Font.BOLD, 16));
        lblTitle.setForeground(new Color(15, 23, 42));

        JLabel lblSub = new JLabel(subtitle);
        lblSub.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        lblSub.setForeground(new Color(100, 116, 139));

        box.add(lblTitle);
        box.add(Box.createVerticalStrut(2));
        box.add(lblSub);
        return box;
    }

    private JLabel createFieldLabel(String text) {
        JLabel lbl = new JLabel(text);
        lbl.setFont(new Font("Segoe UI", Font.BOLD, 12));
        lbl.setForeground(new Color(51, 65, 85));
        return lbl;
    }

    private JButton createPrimaryButton(String text) {
        JButton btn = new JButton(text);
        btn.setFont(new Font("Segoe UI", Font.BOLD, 12));
        btn.setBackground(new Color(15, 23, 42));
        btn.setForeground(Color.WHITE);
        btn.setFocusPainted(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setBorder(new EmptyBorder(8, 14, 8, 14));
        return btn;
    }

    private JButton createSecondaryButton(String text) {
        JButton btn = new JButton(text);
        btn.setFont(new Font("Segoe UI", Font.BOLD, 12));
        btn.setBackground(Color.WHITE);
        btn.setForeground(new Color(15, 23, 42));
        btn.setFocusPainted(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(203, 213, 225)),
                new EmptyBorder(7, 13, 7, 13)
        ));
        return btn;
    }

    private void styleTable(JTable table) {
        table.setRowHeight(28);
        table.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        table.getTableHeader().setFont(new Font("Segoe UI", Font.BOLD, 12));
        table.getTableHeader().setBackground(new Color(241, 245, 249));
        table.getTableHeader().setForeground(new Color(51, 65, 85));
        table.getTableHeader().setPreferredSize(new Dimension(0, 32));
        table.setGridColor(new Color(226, 232, 240));
        table.setShowVerticalLines(true);
        table.setShowHorizontalLines(true);
    }

    private JLabel createKpiValueLabel(Color color) {
        JLabel lbl = new JLabel("0.00", SwingConstants.LEFT);
        lbl.setFont(new Font("Segoe UI", Font.BOLD, 28));
        lbl.setForeground(color);
        return lbl;
    }

    private JPanel createKpiCard(String title, String subtitle, JLabel valueLabel) {
        JPanel kpi = new JPanel(new BorderLayout(0, 8));
        kpi.setBackground(Color.WHITE);
        kpi.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(226, 232, 240)),
                new EmptyBorder(18, 20, 18, 20)
        ));

        JPanel top = new JPanel();
        top.setLayout(new BoxLayout(top, BoxLayout.Y_AXIS));
        top.setOpaque(false);

        JLabel lblTitle = new JLabel(title);
        lblTitle.setFont(new Font("Segoe UI", Font.BOLD, 13));
        lblTitle.setForeground(new Color(15, 23, 42));

        JLabel lblSub = new JLabel(subtitle);
        lblSub.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        lblSub.setForeground(new Color(100, 116, 139));

        top.add(lblTitle);
        top.add(Box.createVerticalStrut(2));
        top.add(lblSub);

        kpi.add(top, BorderLayout.NORTH);
        kpi.add(valueLabel, BorderLayout.CENTER);
        return kpi;
    }

    private String formatMoney(BigDecimal val) {
        return String.format(Locale.US, "%.2f", val == null ? BigDecimal.ZERO : val);
    }

    private void showInfo(String msg) {
        JOptionPane.showMessageDialog(this, msg, "Information", JOptionPane.INFORMATION_MESSAGE);
    }

    private void showWarning(String msg) {
        JOptionPane.showMessageDialog(this, msg, "Attention", JOptionPane.WARNING_MESSAGE);
    }

    private void showError(String msg) {
        JOptionPane.showMessageDialog(this, msg, "Erreur", JOptionPane.ERROR_MESSAGE);
    }
}