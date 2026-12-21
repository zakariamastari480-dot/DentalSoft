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
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import ma.dentalPro.config.BillingModuleContext;
import ma.dentalPro.service.billing.BillingIntegrationFacade;
import ma.dentalPro.service.billing.BillingSecurityGuard;
import ma.dentalPro.service.billing.MontantsFacturationRules;

public class BillingModulePanel extends JPanel {

    private static final String TAB_FACTURES = "FACTURES";
    private static final String TAB_CHARGES = "CHARGES";
    private static final String TAB_DASHBOARD = "DASHBOARD";

    private final Supplier<Connection> connectionSupplier;
    private final Runnable onRefreshCallback;
    private final BillingIntegrationFacade billingFacade;

    private final CardLayout tabCardLayout = new CardLayout();
    private final JPanel tabContentPanel = new JPanel(tabCardLayout);

    private JButton btnTabFactures;
    private JButton btnTabCharges;
    private JButton btnTabDashboard;
    private JButton btnPay;
    private JButton btnExportPdf;
    private JButton btnAddCharge;
    private JButton btnRecalculer;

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

    private record DashboardKpis(BigDecimal recettes, BigDecimal charges, BigDecimal solde, BigDecimal ca) {
    }

    public BillingModulePanel(Supplier<Connection> connectionSupplier) {
        this(connectionSupplier, null, null);
    }

    public BillingModulePanel(Supplier<Connection> connectionSupplier, Runnable onRefreshCallback) {
        this(connectionSupplier, onRefreshCallback, null);
    }

    public BillingModulePanel(
            Supplier<Connection> connectionSupplier,
            Runnable onRefreshCallback,
            BillingModuleContext billingContext
    ) {
        this.connectionSupplier = connectionSupplier;
        this.onRefreshCallback = onRefreshCallback;
        this.billingFacade = (billingContext != null) ? new BillingIntegrationFacade(billingContext) : null;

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

    private void verifierAccesCaisseSiSessionActive() {
        if (billingFacade != null && billingFacade.currentUser() != null) {
            billingFacade.verifierAccesCaisse();
        }
    }

    private void verifierAccesFinancesSiSessionActive() {
        if (billingFacade != null && billingFacade.currentUser() != null) {
            billingFacade.verifierAccesFinances();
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

        btnPay = createPrimaryButton("+ Enregistrer paiement");
        btnPay.addActionListener(e -> handleRegisterPayment());

        btnExportPdf = createSecondaryButton("Exporter PDF");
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
            showError(BillingSecurityGuard.traduireErreurTechnique("Chargement des factures", ex).getMessage());
        }
    }

    private void handleRegisterPayment() {
        try {
            verifierAccesCaisseSiSessionActive();
        } catch (SecurityException ex) {
            showWarning(ex.getMessage());
            return;
        }

        String rawId = txtFactureId.getText().trim();
        String rawMontant = txtMontantPaiement.getText().trim().replace(',', '.');
        String mode = (String) cmbModePaiement.getSelectedItem();

        if (rawId.isEmpty()) {
            showWarning("Sélectionnez d'abord une facture dans le tableau.");
            return;
        }

        long idFacture;
        BigDecimal montantSaisi;
        try {
            idFacture = Long.parseLong(rawId);
            montantSaisi = new BigDecimal(rawMontant);
        } catch (NumberFormatException ex) {
            showWarning("Identifiant ou montant invalide.");
            return;
        }

        try {
            MontantsFacturationRules.arrondirMad(montantSaisi);
            if (montantSaisi.compareTo(MontantsFacturationRules.ZERO_MONETAIRE) <= 0) {
                showWarning("Le montant du paiement doit être strictement supérieur à 0.");
                return;
            }
        } catch (RuntimeException ex) {
            showWarning(ex.getMessage());
            return;
        }

        BillingSwingWorkerHelper.executerEnArrierePlan(
                this,
                btnPay,
                () -> enregistrerPaiementEnBase(idFacture, montantSaisi, mode),
                nouveauStatut -> {
                    txtMontantPaiement.setText("");
                    refreshAllData();
                    showInfo("Paiement enregistré avec succès. Nouveau statut : " + nouveauStatut);
                }
        );
    }

    private String enregistrerPaiementEnBase(long idFacture, BigDecimal montantSaisi, String mode) {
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
                            throw new IllegalArgumentException("Facture introuvable : #" + idFacture);
                        }
                        resteActuel = rs.getBigDecimal("reste_a_payer");
                        statutActuel = rs.getString("statut");
                    }
                }

                if ("ANNULEE".equalsIgnoreCase(statutActuel)) {
                    cn.rollback();
                    throw new IllegalStateException("Impossible d'encaisser une facture annulée.");
                }

                BigDecimal resteNormalise = (resteActuel == null)
                        ? MontantsFacturationRules.ZERO_MONETAIRE
                        : MontantsFacturationRules.arrondirMad(resteActuel);

                BigDecimal montantValide = MontantsFacturationRules.validerEtNormaliserPaiement(
                        montantSaisi,
                        resteNormalise
                );

                BigDecimal nouveauReste = resteNormalise.subtract(montantValide).setScale(2, RoundingMode.HALF_UP);
                String nouveauStatut = (nouveauReste.compareTo(MontantsFacturationRules.ZERO_MONETAIRE) == 0)
                        ? "PAYEE"
                        : "PARTIELLEMENT_PAYEE";

                try (PreparedStatement psInsert = cn.prepareStatement(insertPaySql)) {
                    psInsert.setLong(1, idFacture);
                    psInsert.setDate(2, Date.valueOf(LocalDate.now()));
                    psInsert.setString(3, mode);
                    psInsert.setBigDecimal(4, montantValide);
                    psInsert.executeUpdate();
                }

                try (PreparedStatement psUpdate = cn.prepareStatement(updateFactureSql)) {
                    psUpdate.setBigDecimal(1, nouveauReste);
                    psUpdate.setString(2, nouveauStatut);
                    psUpdate.setLong(3, idFacture);
                    psUpdate.executeUpdate();
                }

                cn.commit();
                return nouveauStatut;
            } catch (Exception ex) {
                cn.rollback();
                throw BillingSecurityGuard.traduireErreurTechnique("Enregistrement du paiement", ex);
            } finally {
                cn.setAutoCommit(prevAutoCommit);
            }
        } catch (RuntimeException ex) {
            throw ex;
        } catch (Exception ex) {
            throw BillingSecurityGuard.traduireErreurTechnique("Enregistrement du paiement", ex);
        }
    }

    private void handleExportFacturePdf() {
        try {
            verifierAccesCaisseSiSessionActive();
        } catch (SecurityException ex) {
            showWarning(ex.getMessage());
            return;
        }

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
        BillingSwingWorkerHelper.executerEnArrierePlan(
                this,
                btnExportPdf,
                () -> {
                    try (Connection cn = connectionSupplier.get()) {
                        FacturePdfExporter.exportFactureToPdf(cn, idFacture, targetFile);
                        return targetFile;
                    } catch (Exception ex) {
                        throw BillingSecurityGuard.traduireErreurTechnique("Export PDF de la facture", ex);
                    }
                },
                exportedFile -> {
                    showInfo("PDF téléchargé : " + exportedFile.getAbsolutePath());
                    if (Desktop.isDesktopSupported()) {
                        try {
                            Desktop.getDesktop().open(exportedFile);
                        } catch (Exception ignored) {
                        }
                    }
                }
        );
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

        btnAddCharge = createPrimaryButton("+ Ajouter charge");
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
            showError(BillingSecurityGuard.traduireErreurTechnique("Chargement des charges", ex).getMessage());
        }
    }

    private void handleAddCharge() {
        try {
            verifierAccesCaisseSiSessionActive();
        } catch (SecurityException ex) {
            showWarning(ex.getMessage());
            return;
        }

        String rawCab = txtChargeCabinetId.getText().trim();
        String libelle = txtChargeLibelle.getText().trim();
        String categorie = txtChargeCategorie.getText().trim();
        String rawMontant = txtChargeMontant.getText().trim().replace(',', '.');

        if (rawCab.isEmpty() || libelle.isEmpty() || rawMontant.isEmpty()) {
            showWarning("Renseignez au minimum le cabinet, le libellé et le montant.");
            return;
        }

        long idCabinet;
        BigDecimal montantValide;
        try {
            idCabinet = Long.parseLong(rawCab);
            montantValide = MontantsFacturationRules.validerMontantCharge(new BigDecimal(rawMontant));
        } catch (NumberFormatException ex) {
            showWarning("Identifiant cabinet ou montant invalide.");
            return;
        } catch (RuntimeException ex) {
            showWarning(ex.getMessage());
            return;
        }

        String categorieFinale = categorie.isEmpty() ? "Général" : categorie;
        BillingSwingWorkerHelper.executerEnArrierePlan(
                this,
                btnAddCharge,
                () -> {
                    String sql = """
                            INSERT INTO charges (id_cabinet, libelle, categorie, montant, date_charge)
                            VALUES (?, ?, ?, ?, ?)
                            """;
                    try (Connection cn = connectionSupplier.get();
                         PreparedStatement ps = cn.prepareStatement(sql)) {
                        ps.setLong(1, idCabinet);
                        ps.setString(2, libelle);
                        ps.setString(3, categorieFinale);
                        ps.setBigDecimal(4, montantValide);
                        ps.setDate(5, Date.valueOf(LocalDate.now()));
                        ps.executeUpdate();
                        return Boolean.TRUE;
                    } catch (Exception ex) {
                        throw BillingSecurityGuard.traduireErreurTechnique("Ajout d'une charge", ex);
                    }
                },
                ok -> {
                    txtChargeLibelle.setText("");
                    txtChargeCategorie.setText("");
                    txtChargeMontant.setText("");
                    refreshAllData();
                    showInfo("Charge ajoutée avec succès.");
                }
        );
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

        btnRecalculer = createPrimaryButton("Recalculer");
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
        try {
            verifierAccesFinancesSiSessionActive();
        } catch (SecurityException ex) {
            showWarning(ex.getMessage());
            return;
        }

        Supplier<DashboardKpis> calculKpis = () -> {
            String sqlRecettes = "SELECT COALESCE(SUM(montant), 0) AS total FROM paiements";
            String sqlCharges = "SELECT COALESCE(SUM(montant), 0) AS total FROM charges";
            String sqlCa = "SELECT COALESCE(SUM(montant_net), 0) AS total FROM factures WHERE COALESCE(statut, '') <> 'ANNULEE'";

            BigDecimal recettes = MontantsFacturationRules.ZERO_MONETAIRE;
            BigDecimal charges = MontantsFacturationRules.ZERO_MONETAIRE;
            BigDecimal ca = MontantsFacturationRules.ZERO_MONETAIRE;

            try (Connection cn = connectionSupplier.get()) {
                try (PreparedStatement ps = cn.prepareStatement(sqlRecettes);
                     ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        recettes = MontantsFacturationRules.arrondirMad(rs.getBigDecimal("total"));
                    }
                }
                try (PreparedStatement ps = cn.prepareStatement(sqlCharges);
                     ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        charges = MontantsFacturationRules.arrondirMad(rs.getBigDecimal("total"));
                    }
                }
                try (PreparedStatement ps = cn.prepareStatement(sqlCa);
                     ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        ca = MontantsFacturationRules.arrondirMad(rs.getBigDecimal("total"));
                    }
                }
                BigDecimal solde = MontantsFacturationRules.calculerSoldeNet(recettes, charges);
                return new DashboardKpis(recettes, charges, solde, ca);
            } catch (Exception ex) {
                throw BillingSecurityGuard.traduireErreurTechnique("Calcul des indicateurs financiers", ex);
            }
        };

        if (billingFacade != null) {
            billingFacade.mesurerDashboard("Chargement KPI Tableau de Bord", calculKpis);
        }

        BillingSwingWorkerHelper.executerEnArrierePlan(
                this,
                btnRecalculer,
                calculKpis,
                kpis -> {
                    lblRecettesValue.setText(formatMoney(kpis.recettes()));
                    lblChargesValue.setText(formatMoney(kpis.charges()));
                    lblSoldeValue.setText(formatMoney(kpis.solde()));
                    lblSoldeValue.setForeground(kpis.solde().compareTo(BigDecimal.ZERO) < 0
                            ? new Color(220, 38, 38)
                            : new Color(5, 150, 105));
                    lblCaValue.setText(formatMoney(kpis.ca()));
                }
        );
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