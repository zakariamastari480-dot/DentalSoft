package ma.dentalPro.ui.modules.supplier.view;

import ma.dentalPro.ui.modules.supplier.controller.SupplierController;
import ma.dentalPro.ui.modules.supplier.model.Supplier;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.List;

public class SupplierView extends JPanel {
    private final SupplierController controller;
    private final DefaultTableModel tableModel;
    private final JTable table;
    private final JTextField searchField;

    public SupplierView(SupplierController controller) {
        this.controller = controller;
        setLayout(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));

        // En-tête + recherche
        JPanel topPanel = new JPanel(new BorderLayout(10, 0));
        JLabel titleLabel = new JLabel("Gestion des Fournisseurs");
        titleLabel.setFont(new Font("SansSerif", Font.BOLD, 18));

        JPanel searchPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        searchField = new JTextField(20);
        JButton searchBtn = new JButton("Rechercher");
        JButton resetBtn = new JButton("Réinitialiser");
        searchPanel.add(new JLabel("Recherche :"));
        searchPanel.add(searchField);
        searchPanel.add(searchBtn);
        searchPanel.add(resetBtn);

        topPanel.add(titleLabel, BorderLayout.WEST);
        topPanel.add(searchPanel, BorderLayout.EAST);
        add(topPanel, BorderLayout.NORTH);

        // Tableau
        String[] columns = {"ID", "Nom", "Téléphone", "Email", "Adresse", "Spécialité"};
        tableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        table = new JTable(tableModel);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        add(new JScrollPane(table), BorderLayout.CENTER);

        // Boutons d'action
        JPanel actionsPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton addBtn = new JButton("Ajouter");
        JButton editBtn = new JButton("Modifier");
        JButton deleteBtn = new JButton("Supprimer");
        actionsPanel.add(addBtn);
        actionsPanel.add(editBtn);
        actionsPanel.add(deleteBtn);
        add(actionsPanel, BorderLayout.SOUTH);

        // Événements
        searchBtn.addActionListener(e -> refreshTable(controller.searchSuppliers(searchField.getText())));
        resetBtn.addActionListener(e -> {
            searchField.setText("");
            refreshTable(controller.getAllSuppliers());
        });
        addBtn.addActionListener(e -> openSupplierDialog(null));
        editBtn.addActionListener(e -> {
            Supplier selected = getSelectedSupplierFromTable();
            if (selected == null) {
                JOptionPane.showMessageDialog(this, "Sélectionne d'abord un fournisseur.");
                return;
            }
            openSupplierDialog(selected);
        });
        deleteBtn.addActionListener(e -> {
            Supplier selected = getSelectedSupplierFromTable();
            if (selected == null) {
                JOptionPane.showMessageDialog(this, "Sélectionne d'abord un fournisseur à supprimer.");
                return;
            }
            int confirm = JOptionPane.showConfirmDialog(
                    this,
                    "Supprimer le fournisseur \"" + selected.getName() + "\" ?",
                    "Confirmation",
                    JOptionPane.YES_NO_OPTION
            );
            if (confirm == JOptionPane.YES_OPTION) {
                controller.deleteSupplier(selected.getId());
                refreshTable(controller.getAllSuppliers());
            }
        });

        refreshTable(controller.getAllSuppliers());
    }

    private void refreshTable(List<Supplier> suppliers) {
        tableModel.setRowCount(0);
        for (Supplier s : suppliers) {
            tableModel.addRow(new Object[]{
                    s.getId(),
                    s.getName(),
                    s.getPhone(),
                    s.getEmail(),
                    s.getAddress(),
                    s.getSpecialty()
            });
        }
    }

    private Supplier getSelectedSupplierFromTable() {
        int row = table.getSelectedRow();
        if (row == -1) return null;
        int id = (int) tableModel.getValueAt(row, 0);
        String name = (String) tableModel.getValueAt(row, 1);
        String phone = (String) tableModel.getValueAt(row, 2);
        String email = (String) tableModel.getValueAt(row, 3);
        String address = (String) tableModel.getValueAt(row, 4);
        String specialty = (String) tableModel.getValueAt(row, 5);
        return new Supplier(id, name, phone, email, address, specialty);
    }

    private void openSupplierDialog(Supplier existing) {
        JTextField nameField = new JTextField(existing != null ? existing.getName() : "");
        JTextField phoneField = new JTextField(existing != null ? existing.getPhone() : "");
        JTextField emailField = new JTextField(existing != null ? existing.getEmail() : "");
        JTextField addressField = new JTextField(existing != null ? existing.getAddress() : "");
        JTextField specialtyField = new JTextField(existing != null ? existing.getSpecialty() : "");

        JPanel form = new JPanel(new GridLayout(5, 2, 8, 8));
        form.add(new JLabel("Nom :"));
        form.add(nameField);
        form.add(new JLabel("Téléphone :"));
        form.add(phoneField);
        form.add(new JLabel("Email :"));
        form.add(emailField);
        form.add(new JLabel("Adresse :"));
        form.add(addressField);
        form.add(new JLabel("Spécialité :"));
        form.add(specialtyField);

        int result = JOptionPane.showConfirmDialog(
                this,
                form,
                existing == null ? "Nouveau Fournisseur" : "Modifier Fournisseur",
                JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE
        );

        if (result == JOptionPane.OK_OPTION) {
            String name = nameField.getText().trim();
            if (name.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Le nom du fournisseur est obligatoire.");
                return;
            }
            if (existing == null) {
                Supplier created = new Supplier(
                        0,
                        name,
                        phoneField.getText().trim(),
                        emailField.getText().trim(),
                        addressField.getText().trim(),
                        specialtyField.getText().trim()
                );
                controller.addSupplier(created);
            } else {
                existing.setName(name);
                existing.setPhone(phoneField.getText().trim());
                existing.setEmail(emailField.getText().trim());
                existing.setAddress(addressField.getText().trim());
                existing.setSpecialty(specialtyField.getText().trim());
                controller.updateSupplier(existing);
            }
            refreshTable(controller.getAllSuppliers());
        }
    }
}