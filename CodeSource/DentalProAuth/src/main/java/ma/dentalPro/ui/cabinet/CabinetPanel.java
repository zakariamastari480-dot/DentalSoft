package ma.dentalPro.ui.cabinet;

import ma.dentalPro.dao.CabinetDAO;
import ma.dentalPro.model.Cabinet;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.List;

public class CabinetPanel extends JPanel {
    private final CabinetDAO cabinetDAO = new CabinetDAO();
    private JTable table;
    private DefaultTableModel tableModel;
    private JTextField txtNom = new JTextField(15);
    private JTextField txtAdresse = new JTextField(15);
    private Long selectedCabinetId = null;

    public CabinetPanel() {
        setLayout(new BorderLayout(10, 10));
        initComponents();
        chargerDonnees();
    }

    private void initComponents() {
        JPanel formPan = new JPanel(new GridLayout(3, 2, 5, 5));
        formPan.setBorder(BorderFactory.createTitledBorder("Gestion des Cabinets"));
        formPan.add(new JLabel("Nom :")); formPan.add(txtNom);
        formPan.add(new JLabel("Adresse :")); formPan.add(txtAdresse);

        JButton btnAjouter = new JButton("Ajouter");
        JButton btnModifier = new JButton("Modifier");
        JButton btnSupprimer = new JButton("Supprimer");
        JButton btnVider = new JButton("Vider");

        JPanel btnPan = new JPanel();
        btnPan.add(btnAjouter); btnPan.add(btnModifier);
        btnPan.add(btnSupprimer); btnPan.add(btnVider);

        btnAjouter.addActionListener(e -> ajouterCabinet());
        btnModifier.addActionListener(e -> modifierCabinet());
        btnSupprimer.addActionListener(e -> supprimerCabinet());
        btnVider.addActionListener(e -> viderFormulaire());

        String[] colonnes = {"ID", "Nom", "Adresse"};
        tableModel = new DefaultTableModel(colonnes, 0) {
            @Override
            public boolean isCellEditable(int row, int column) { return false; }
        };
        table = new JTable(tableModel);
        table.getSelectionModel().addListSelectionListener(e -> {
            int selectedRow = table.getSelectedRow();
            if (selectedRow != -1) {
                selectedCabinetId = (Long) tableModel.getValueAt(selectedRow, 0);
                txtNom.setText((String) tableModel.getValueAt(selectedRow, 1));
                txtAdresse.setText((String) tableModel.getValueAt(selectedRow, 2));
            }
        });

        add(formPan, BorderLayout.NORTH);
        add(new JScrollPane(table), BorderLayout.CENTER);
        add(btnPan, BorderLayout.SOUTH);
    }

    private void chargerDonnees() {
        tableModel.setRowCount(0);
        List<Cabinet> cabinets = cabinetDAO.listerTous();
        for (Cabinet c : cabinets) {
            tableModel.addRow(new Object[]{c.getIdCabinet(), c.getNom(), c.getAdresse()});
        }
    }

    private void ajouterCabinet() {
        if (validateInput()) {
            Cabinet c = new Cabinet(txtNom.getText(), txtAdresse.getText());
            if (cabinetDAO.ajouter(c)) {
                chargerDonnees();
                viderFormulaire();
            } else {
                JOptionPane.showMessageDialog(this, "Erreur lors de l'ajout.");
            }
        }
    }

    private void modifierCabinet() {
        if (selectedCabinetId != null && validateInput()) {
            Cabinet c = new Cabinet(selectedCabinetId, txtNom.getText(), txtAdresse.getText());
            if (cabinetDAO.modifier(c)) {
                chargerDonnees();
                viderFormulaire();
            } else {
                JOptionPane.showMessageDialog(this, "Erreur lors de la modification.");
            }
        } else {
            JOptionPane.showMessageDialog(this, "Sélectionnez un cabinet à modifier.");
        }
    }

    private void supprimerCabinet() {
        if (selectedCabinetId != null) {
            int confirm = JOptionPane.showConfirmDialog(this, "Supprimer ce cabinet ?");
            if (confirm == JOptionPane.YES_OPTION) {
                if (cabinetDAO.supprimer(selectedCabinetId)) {
                    chargerDonnees();
                    viderFormulaire();
                } else {
                    JOptionPane.showMessageDialog(this, "Erreur lors de la suppression.");
                }
            }
        } else {
            JOptionPane.showMessageDialog(this, "Sélectionnez un cabinet à supprimer.");
        }
    }

    private boolean validateInput() {
        if (txtNom.getText().trim().isEmpty() || txtAdresse.getText().trim().isEmpty()) {
            JOptionPane.showMessageDialog(this, "Tous les champs sont obligatoires.");
            return false;
        }
        return true;
    }

    private void viderFormulaire() {
        txtNom.setText("");
        txtAdresse.setText("");
        selectedCabinetId = null;
        table.clearSelection();
    }
}