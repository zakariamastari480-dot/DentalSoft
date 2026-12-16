package ma.dentalPro.ui.modules.certificat.view;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.time.LocalDate;

public class CertificatView extends JPanel {

    private final JLabel lblContext = new JLabel("Patient / Dossier : --");

    private final JComboBox<String> cmbType = new JComboBox<>(new String[]{
            "Repos medical",
            "Aptitude dentaire",
            "Soins en cours"
    });
    private final JTextField txtDateDebut = new JTextField(LocalDate.now().toString(), 10);
    private final JTextField txtDateFin = new JTextField(LocalDate.now().toString(), 10);
    private final JTextField txtJoursRepos = new JTextField(6);
    private final JTextField txtObservation = new JTextField(24);

    private final JButton btnCreate = new JButton("Creer certificat");
    private final JButton btnPrintPdf = new JButton("Delivrer / Imprimer PDF");
    private final JButton btnDelete = new JButton("Supprimer");
    private final JButton btnClear = new JButton("Vider");
    private final JButton btnRefresh = new JButton("Actualiser");

    private final DefaultTableModel tableModel;
    private final JTable table;

    public CertificatView() {
        setLayout(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        // Top header: title on left, patient context on right with spacing
        JPanel topPanel = new JPanel(new BorderLayout(16, 0));
        JLabel title = new JLabel("Gestion des Certificats Medicaux");
        title.setFont(new Font("SansSerif", Font.BOLD, 16));
        lblContext.setFont(new Font("SansSerif", Font.ITALIC, 12));
        lblContext.setHorizontalAlignment(SwingConstants.RIGHT);
        topPanel.add(title, BorderLayout.WEST);
        topPanel.add(lblContext, BorderLayout.CENTER);
        add(topPanel, BorderLayout.NORTH);

        JPanel formPanel = new JPanel(new GridBagLayout());
        formPanel.setBorder(BorderFactory.createTitledBorder("Nouveau certificat"));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 6, 5, 6);
        gbc.anchor = GridBagConstraints.WEST;
        gbc.fill = GridBagConstraints.HORIZONTAL;

        cmbType.setPreferredSize(new Dimension(150, 26));
        txtDateDebut.setPreferredSize(new Dimension(105, 26));
        txtDateFin.setPreferredSize(new Dimension(105, 26));
        txtJoursRepos.setPreferredSize(new Dimension(70, 26));
        txtObservation.setPreferredSize(new Dimension(220, 26));

        // Row 0: Type + Date debut + Date fin
        gbc.gridy = 0; gbc.weightx = 0;

        gbc.gridx = 0;
        formPanel.add(new JLabel("Type :"), gbc);
        gbc.gridx = 1; gbc.weightx = 0.25;
        formPanel.add(cmbType, gbc);

        gbc.gridx = 2; gbc.weightx = 0;
        formPanel.add(new JLabel("Date debut (AAAA-MM-JJ) :"), gbc);
        gbc.gridx = 3; gbc.weightx = 0.20;
        formPanel.add(txtDateDebut, gbc);

        gbc.gridx = 4; gbc.weightx = 0;
        formPanel.add(new JLabel("Date fin (AAAA-MM-JJ) :"), gbc);
        gbc.gridx = 5; gbc.weightx = 0.20;
        formPanel.add(txtDateFin, gbc);

        // Row 1: Jours repos + Observation
        gbc.gridy = 1; gbc.weightx = 0;

        gbc.gridx = 0;
        formPanel.add(new JLabel("Jours repos :"), gbc);
        gbc.gridx = 1; gbc.weightx = 0.15;
        formPanel.add(txtJoursRepos, gbc);

        gbc.gridx = 2; gbc.weightx = 0;
        formPanel.add(new JLabel("Observation :"), gbc);
        gbc.gridx = 3; gbc.gridwidth = 3; gbc.weightx = 0.60;
        formPanel.add(txtObservation, gbc);
        gbc.gridwidth = 1;

        // Row 2: Action buttons
        JPanel btnPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 2));
        btnPanel.add(btnCreate);
        btnPanel.add(btnPrintPdf);
        btnPanel.add(btnDelete);
        btnPanel.add(btnClear);
        btnPanel.add(btnRefresh);

        gbc.gridx = 0; gbc.gridy = 2;
        gbc.gridwidth = 6; gbc.weightx = 1.0;
        gbc.fill = GridBagConstraints.NONE;
        formPanel.add(btnPanel, gbc);
        gbc.gridwidth = 1;

        tableModel = new DefaultTableModel(
                new Object[]{"ID", "Type", "Date debut", "Date fin", "Jours repos", "Observation"}, 0
        ) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        table = new JTable(tableModel);
        table.setRowHeight(24);
        table.setFillsViewportHeight(true);

        JPanel centerPanel = new JPanel(new BorderLayout(8, 8));
        centerPanel.add(formPanel, BorderLayout.NORTH);
        centerPanel.add(new JScrollPane(table), BorderLayout.CENTER);

        add(centerPanel, BorderLayout.CENTER);
    }

    public void setContextLabel(String text) {
        lblContext.setText(text);
    }

    public void clearForm() {
        cmbType.setSelectedIndex(0);
        String today = LocalDate.now().toString();
        txtDateDebut.setText(today);
        txtDateFin.setText(today);
        txtJoursRepos.setText("");
        txtObservation.setText("");
        table.clearSelection();
    }

    public JComboBox<String> getCmbType() { return cmbType; }
    public JTextField getTxtDateDebut() { return txtDateDebut; }
    public JTextField getTxtDateFin() { return txtDateFin; }
    public JTextField getTxtJoursRepos() { return txtJoursRepos; }
    public JTextField getTxtObservation() { return txtObservation; }
    public JButton getBtnCreate() { return btnCreate; }
    public JButton getBtnPrintPdf() { return btnPrintPdf; }
    public JButton getBtnDelete() { return btnDelete; }
    public JButton getBtnClear() { return btnClear; }
    public JButton getBtnRefresh() { return btnRefresh; }
    public DefaultTableModel getTableModel() { return tableModel; }
    public JTable getTable() { return table; }
}admin