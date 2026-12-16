package ma.dentalPro.ui.modules.ordonnance.view;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;

public class OrdonnanceView extends JPanel {

    private final JLabel lblContext = new JLabel("Patient / Dossier : --");

    private final DefaultComboBoxModel<String> medicamentComboModel = new DefaultComboBoxModel<>();
    private final JComboBox<String> cmbMedicament = new JComboBox<>(medicamentComboModel);
    private final JTextField txtPosologie = new JTextField(14);
    private final JTextField txtDuree = new JTextField(10);
    private final JTextField txtQuantite = new JTextField("1", 6);
    private final JTextField txtRemarques = new JTextField(24);

    private final JButton btnAddLine = new JButton("Ajouter medicament");
    private final JButton btnRemoveLine = new JButton("Retirer ligne");
    private final JButton btnSaveOrdonnance = new JButton("Enregistrer ordonnance");
    private final JButton btnPrintPdf = new JButton("Imprimer PDF");
    private final JButton btnNewOrdonnance = new JButton("Nouvelle");

    private final DefaultTableModel linesTableModel;
    private final JTable linesTable;

    private final DefaultTableModel historyTableModel;
    private final JTable historyTable;

    public OrdonnanceView() {
        setLayout(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        // Top header: title on left, patient context on right with clear spacing
        JPanel topPanel = new JPanel(new BorderLayout(16, 0));
        JLabel title = new JLabel("Gestion des Ordonnances & Prescriptions");
        title.setFont(new Font("SansSerif", Font.BOLD, 16));
        lblContext.setFont(new Font("SansSerif", Font.ITALIC, 12));
        lblContext.setHorizontalAlignment(SwingConstants.RIGHT);
        topPanel.add(title, BorderLayout.WEST);
        topPanel.add(lblContext, BorderLayout.CENTER);
        add(topPanel, BorderLayout.NORTH);

        // Form to add a prescription line
        JPanel lineForm = new JPanel(new GridBagLayout());
        lineForm.setBorder(BorderFactory.createTitledBorder("Ajouter une prescription"));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 6, 5, 6);
        gbc.anchor = GridBagConstraints.WEST;
        gbc.fill = GridBagConstraints.HORIZONTAL;

        cmbMedicament.setPreferredSize(new Dimension(170, 26));
        txtPosologie.setPreferredSize(new Dimension(150, 26));
        txtDuree.setPreferredSize(new Dimension(95, 26));
        txtQuantite.setPreferredSize(new Dimension(65, 26));

        // Row 0: Medicament + Posologie + Duree + Qte
        gbc.gridy = 0;
        gbc.weightx = 0;

        gbc.gridx = 0;
        lineForm.add(new JLabel("Medicament :"), gbc);
        gbc.gridx = 1; gbc.weightx = 0.35;
        lineForm.add(cmbMedicament, gbc);

        gbc.gridx = 2; gbc.weightx = 0;
        lineForm.add(new JLabel("Posologie :"), gbc);
        gbc.gridx = 3; gbc.weightx = 0.35;
        lineForm.add(txtPosologie, gbc);

        gbc.gridx = 4; gbc.weightx = 0;
        lineForm.add(new JLabel("Duree :"), gbc);
        gbc.gridx = 5; gbc.weightx = 0.15;
        lineForm.add(txtDuree, gbc);

        gbc.gridx = 6; gbc.weightx = 0;
        lineForm.add(new JLabel("Qte :"), gbc);
        gbc.gridx = 7; gbc.weightx = 0.10;
        lineForm.add(txtQuantite, gbc);

        // Row 1: Action buttons for prescription lines
        JPanel lineButtonsPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 2));
        lineButtonsPanel.add(btnAddLine);
        lineButtonsPanel.add(btnRemoveLine);

        gbc.gridx = 0; gbc.gridy = 1;
        gbc.gridwidth = 8; gbc.weightx = 1.0;
        gbc.fill = GridBagConstraints.NONE;
        lineForm.add(lineButtonsPanel, gbc);
        gbc.gridwidth = 1;

        linesTableModel = new DefaultTableModel(
                new Object[]{"Medicament", "Posologie", "Duree", "Quantite"}, 0
        ) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        linesTable = new JTable(linesTableModel);
        linesTable.setRowHeight(24);
        linesTable.setFillsViewportHeight(true);

        JScrollPane linesScroll = new JScrollPane(linesTable);
        linesScroll.setPreferredSize(new Dimension(0, 130));

        // Bottom save & actions bar
        JPanel bottomSavePanel = new JPanel(new GridBagLayout());
        GridBagConstraints bGbc = new GridBagConstraints();
        bGbc.insets = new Insets(4, 6, 4, 6);
        bGbc.anchor = GridBagConstraints.WEST;

        txtRemarques.setPreferredSize(new Dimension(220, 26));

        bGbc.gridx = 0; bGbc.gridy = 0; bGbc.weightx = 0; bGbc.fill = GridBagConstraints.NONE;
        bottomSavePanel.add(new JLabel("Remarques :"), bGbc);

        bGbc.gridx = 1; bGbc.weightx = 1.0; bGbc.fill = GridBagConstraints.HORIZONTAL;
        bottomSavePanel.add(txtRemarques, bGbc);

        JPanel saveButtons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        saveButtons.add(btnSaveOrdonnance);
        saveButtons.add(btnPrintPdf);
        saveButtons.add(btnNewOrdonnance);

        bGbc.gridx = 2; bGbc.weightx = 0; bGbc.fill = GridBagConstraints.NONE;
        bottomSavePanel.add(saveButtons, bGbc);

        JPanel currentOrdonnancePanel = new JPanel(new BorderLayout(6, 6));
        currentOrdonnancePanel.setBorder(BorderFactory.createTitledBorder("Ordonnance en cours"));
        currentOrdonnancePanel.add(lineForm, BorderLayout.NORTH);
        currentOrdonnancePanel.add(linesScroll, BorderLayout.CENTER);
        currentOrdonnancePanel.add(bottomSavePanel, BorderLayout.SOUTH);

        historyTableModel = new DefaultTableModel(
                new Object[]{"ID", "Date", "Remarques"}, 0
        ) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        historyTable = new JTable(historyTableModel);
        historyTable.setRowHeight(24);
        historyTable.setFillsViewportHeight(true);

        JPanel historyPanel = new JPanel(new BorderLayout());
        historyPanel.setBorder(BorderFactory.createTitledBorder("Historique des ordonnances"));
        historyPanel.setPreferredSize(new Dimension(0, 145));
        historyPanel.add(new JScrollPane(historyTable), BorderLayout.CENTER);

        JSplitPane splitPane = new JSplitPane(JSplitPane.VERTICAL_SPLIT, currentOrdonnancePanel, historyPanel);
        splitPane.setResizeWeight(0.68);
        splitPane.setDividerLocation(270);
        add(splitPane, BorderLayout.CENTER);
    }

    public void setContextLabel(String text) {
        lblContext.setText(text);
    }

    public void clearLineInputs() {
        txtPosologie.setText("");
        txtDuree.setText("");
        txtQuantite.setText("1");
        linesTable.clearSelection();
    }

    public DefaultComboBoxModel<String> getMedicamentComboModel() { return medicamentComboModel; }
    public JComboBox<String> getCmbMedicament() { return cmbMedicament; }
    public JTextField getTxtPosologie() { return txtPosologie; }
    public JTextField getTxtDuree() { return txtDuree; }
    public JTextField getTxtQuantite() { return txtQuantite; }
    public JTextField getTxtRemarques() { return txtRemarques; }
    public JButton getBtnAddLine() { return btnAddLine; }
    public JButton getBtnRemoveLine() { return btnRemoveLine; }
    public JButton getBtnSaveOrdonnance() { return btnSaveOrdonnance; }
    public JButton getBtnPrintPdf() { return btnPrintPdf; }
    public JButton getBtnNewOrdonnance() { return btnNewOrdonnance; }
    public DefaultTableModel getLinesTableModel() { return linesTableModel; }
    public JTable getLinesTable() { return linesTable; }
    public DefaultTableModel getHistoryTableModel() { return historyTableModel; }
    public JTable getHistoryTable() { return historyTable; }
}