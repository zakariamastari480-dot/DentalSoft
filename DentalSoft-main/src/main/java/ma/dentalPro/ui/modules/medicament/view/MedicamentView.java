package ma.dentalPro.ui.modules.medicament.view;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.lang.reflect.Method;
import java.util.List;
import java.util.Map;

public class MedicamentView extends JPanel {

    private final JTextField txtNom = new JTextField(18);
    private final JTextField txtForme = new JTextField(14);
    private final JTextField txtDosage = new JTextField(14);
    private final JTextField txtPrix = new JTextField(10);

    private final JButton btnAdd = new JButton("Ajouter");
    private final JButton btnUpdate = new JButton("Modifier");
    private final JButton btnDelete = new JButton("Supprimer");
    private final JButton btnClear = new JButton("Vider");
    private final JButton btnRefresh = new JButton("Actualiser");

    private final DefaultTableModel tableModel;
    private final JTable table;

    public MedicamentView() {
        setLayout(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        JLabel title = new JLabel("Gestion des Medicaments");
        title.setFont(new Font("SansSerif", Font.BOLD, 18));
        add(title, BorderLayout.NORTH);

        JPanel formPanel = new JPanel(new GridBagLayout());
        formPanel.setBorder(BorderFactory.createTitledBorder("Informations du medicament"));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(6, 6, 6, 6);
        gbc.anchor = GridBagConstraints.WEST;

        gbc.gridx = 0; gbc.gridy = 0;
        formPanel.add(new JLabel("Nom *:"), gbc);
        gbc.gridx = 1;
        formPanel.add(txtNom, gbc);

        gbc.gridx = 2;
        formPanel.add(new JLabel("Forme :"), gbc);
        gbc.gridx = 3;
        formPanel.add(txtForme, gbc);

        gbc.gridx = 0; gbc.gridy = 1;
        formPanel.add(new JLabel("Dosage :"), gbc);
        gbc.gridx = 1;
        formPanel.add(txtDosage, gbc);

        gbc.gridx = 2;
        formPanel.add(new JLabel("Prix (DH) :"), gbc);
        gbc.gridx = 3;
        formPanel.add(txtPrix, gbc);

        JPanel actionsPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        actionsPanel.add(btnAdd);
        actionsPanel.add(btnUpdate);
        actionsPanel.add(btnDelete);
        actionsPanel.add(btnClear);
        actionsPanel.add(btnRefresh);

        gbc.gridx = 0; gbc.gridy = 2; gbc.gridwidth = 4;
        formPanel.add(actionsPanel, gbc);

        tableModel = new DefaultTableModel(
                new Object[]{"ID", "Nom", "Forme", "Dosage", "Prix"}, 0
        ) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        table = new JTable(tableModel);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setRowHeight(24);

        JPanel centerPanel = new JPanel(new BorderLayout(8, 8));
        centerPanel.add(formPanel, BorderLayout.NORTH);
        centerPanel.add(new JScrollPane(table), BorderLayout.CENTER);

        add(centerPanel, BorderLayout.CENTER);
    }

    public void populateForm(Object item) {
        if (item == null) {
            return;
        }
        txtNom.setText(getPropAsString(item, List.of("getNom", "getName", "getLibelle"), ""));
        txtForme.setText(getPropAsString(item, List.of("getForme", "getFormeGalenique"), ""));
        txtDosage.setText(getPropAsString(item, List.of("getDosage", "getConcentration"), ""));
        txtPrix.setText(getPropAsString(item, List.of("getPrix", "getPrixUnitaire", "getPrice"), ""));
    }

    public void clearForm() {
        txtNom.setText("");
        txtForme.setText("");
        txtDosage.setText("");
        txtPrix.setText("");
        table.clearSelection();
    }

    private String getPropAsString(Object item, List<String> getters, String def) {
        if (item instanceof Map<?, ?> map) {
            for (String g : getters) {
                String key = g.startsWith("get") && g.length() > 3
                        ? Character.toLowerCase(g.charAt(3)) + g.substring(4)
                        : g;
                if (map.containsKey(key) && map.get(key) != null) {
                    return map.get(key).toString();
                }
            }
        }
        for (String name : getters) {
            try {
                Method m = item.getClass().getMethod(name);
                Object v = m.invoke(item);
                if (v != null) {
                    return v.toString();
                }
            } catch (Exception ignored) {
            }
        }
        return def;
    }

    public JTextField getTxtNom() { return txtNom; }
    public JTextField getTxtForme() { return txtForme; }
    public JTextField getTxtDosage() { return txtDosage; }
    public JTextField getTxtPrix() { return txtPrix; }
    public JButton getBtnAdd() { return btnAdd; }
    public JButton getBtnUpdate() { return btnUpdate; }
    public JButton getBtnDelete() { return btnDelete; }
    public JButton getBtnClear() { return btnClear; }
    public JButton getBtnRefresh() { return btnRefresh; }
    public DefaultTableModel getTableModel() { return tableModel; }
    public JTable getTable() { return table; }
}