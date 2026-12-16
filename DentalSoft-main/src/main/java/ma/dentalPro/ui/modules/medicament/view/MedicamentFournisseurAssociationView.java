package ma.dentalPro.ui.modules.medicament.view;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;

public class MedicamentFournisseurAssociationView extends JPanel {

    private final DefaultComboBoxModel<String> fournisseurComboModel = new DefaultComboBoxModel<>();
    private final JComboBox<String> cmbFournisseur = new JComboBox<>(fournisseurComboModel);

    private final DefaultComboBoxModel<String> medicamentComboModel = new DefaultComboBoxModel<>();
    private final JComboBox<String> cmbMedicament = new JComboBox<>(medicamentComboModel);

    private final JTextField txtPrixFournisseur = new JTextField(10);
    private final JTextField txtDelaiLivraison = new JTextField(10);

    private final JButton btnAssocier = new JButton("Associer");
    private final JButton btnDissocier = new JButton("Dissocier");
    private final JButton btnRefresh = new JButton("Actualiser");

    private final DefaultTableModel tableModel;
    private final JTable table;

    public MedicamentFournisseurAssociationView() {
        setLayout(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        JLabel title = new JLabel("Association Medicaments & Fournisseurs");
        title.setFont(new Font("SansSerif", Font.BOLD, 18));
        add(title, BorderLayout.NORTH);

        JPanel formPanel = new JPanel(new GridBagLayout());
        formPanel.setBorder(BorderFactory.createTitledBorder("Associer un medicament a un fournisseur"));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(6, 6, 6, 6);
        gbc.anchor = GridBagConstraints.WEST;

        gbc.gridx = 0; gbc.gridy = 0;
        formPanel.add(new JLabel("Fournisseur :"), gbc);
        gbc.gridx = 1;
        formPanel.add(cmbFournisseur, gbc);

        gbc.gridx = 2;
        formPanel.add(new JLabel("Medicament :"), gbc);
        gbc.gridx = 3;
        formPanel.add(cmbMedicament, gbc);

        gbc.gridx = 0; gbc.gridy = 1;
        formPanel.add(new JLabel("Prix fournisseur (DH) :"), gbc);
        gbc.gridx = 1;
        formPanel.add(txtPrixFournisseur, gbc);

        gbc.gridx = 2;
        formPanel.add(new JLabel("Delai livraison (j) :"), gbc);
        gbc.gridx = 3;
        formPanel.add(txtDelaiLivraison, gbc);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        actions.add(btnAssocier);
        actions.add(btnDissocier);
        actions.add(btnRefresh);

        gbc.gridx = 0; gbc.gridy = 2; gbc.gridwidth = 4;
        formPanel.add(actions, gbc);

        tableModel = new DefaultTableModel(
                new Object[]{"Fournisseur", "Medicament", "Prix (DH)", "Delai (j)"}, 0
        ) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        table = new JTable(tableModel);
        table.setRowHeight(24);

        JPanel centerPanel = new JPanel(new BorderLayout(8, 8));
        centerPanel.add(formPanel, BorderLayout.NORTH);
        centerPanel.add(new JScrollPane(table), BorderLayout.CENTER);
        add(centerPanel, BorderLayout.CENTER);
    }

    public void clearInputs() {
        txtPrixFournisseur.setText("");
        txtDelaiLivraison.setText("");
        table.clearSelection();
    }

    public DefaultComboBoxModel<String> getFournisseurComboModel() { return fournisseurComboModel; }
    public JComboBox<String> getCmbFournisseur() { return cmbFournisseur; }
    public DefaultComboBoxModel<String> getMedicamentComboModel() { return medicamentComboModel; }
    public JComboBox<String> getCmbMedicament() { return cmbMedicament; }
    public JTextField getTxtPrixFournisseur() { return txtPrixFournisseur; }
    public JTextField getTxtDelaiLivraison() { return txtDelaiLivraison; }
    public JButton getBtnAssocier() { return btnAssocier; }
    public JButton getBtnDissocier() { return btnDissocier; }
    public JButton getBtnRefresh() { return btnRefresh; }
    public DefaultTableModel getTableModel() { return tableModel; }
    public JTable getTable() { return table; }
}