package ma.dentalPro.ui.view;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableModel;
import ma.dentalPro.domain.Patient;
import ma.dentalPro.service.api.PatientService;

public class PatientFrame extends JFrame {

    private final PatientService patientService;

    private final JTextField txtNom = new JTextField(12);
    private final JTextField txtPrenom = new JTextField(12);
    private final JTextField txtAge = new JTextField(5);

    private final DefaultTableModel tableModel = new DefaultTableModel(
            new Object[]{"ID", "Nom", "Prenom", "Age"}, 0
    ) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable table = new JTable(tableModel);

    public PatientFrame(PatientService patientService) {
        this.patientService = patientService;

        setTitle("DentalPro - Gestion des Patients");
        setSize(900, 500);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout(10, 10));

        // Ligne 1 : champs de saisie
        JPanel champsPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        champsPanel.add(new JLabel("Nom :"));
        champsPanel.add(txtNom);
        champsPanel.add(new JLabel("Prenom :"));
        champsPanel.add(txtPrenom);
        champsPanel.add(new JLabel("Age :"));
        champsPanel.add(txtAge);

        // Ligne 2 : boutons (sur une ligne separee pour qu'aucun bouton ne soit cache)
        JButton btnAjouter = new JButton("Ajouter");
        JButton btnModifier = new JButton("Modifier");
        JButton btnSupprimer = new JButton("Supprimer");
        JButton btnActualiser = new JButton("Actualiser");

        JPanel boutonsPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        boutonsPanel.add(btnAjouter);
        boutonsPanel.add(btnModifier);
        boutonsPanel.add(btnSupprimer);
        boutonsPanel.add(btnActualiser);

        JPanel haut = new JPanel(new BorderLayout());
        haut.setBorder(BorderFactory.createEmptyBorder(5, 5, 0, 5));
        haut.add(champsPanel, BorderLayout.NORTH);
        haut.add(boutonsPanel, BorderLayout.SOUTH);

        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);

        add(haut, BorderLayout.NORTH);
        add(new JScrollPane(table), BorderLayout.CENTER);

        btnAjouter.addActionListener(e -> ajouterPatient());
        btnModifier.addActionListener(e -> modifierPatientSelectionne());
        btnSupprimer.addActionListener(e -> supprimerPatientSelectionne());
        btnActualiser.addActionListener(e -> chargerPatients());

        // Quand on clique sur une ligne, ses valeurs remplissent le formulaire
        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                remplirFormulaireDepuisSelection();
            }
        });

        chargerPatients();
    }

    private void viderFormulaire() {
        txtNom.setText("");
        txtPrenom.setText("");
        txtAge.setText("");
    }

    private void remplirFormulaireDepuisSelection() {
        int row = table.getSelectedRow();
        if (row == -1) {
            return;
        }
        txtNom.setText(String.valueOf(tableModel.getValueAt(row, 1)));
        Object prenom = tableModel.getValueAt(row, 2);
        txtPrenom.setText(prenom == null ? "" : prenom.toString());
        txtAge.setText(String.valueOf(tableModel.getValueAt(row, 3)));
    }

    private void ajouterPatient() {
        try {
            String nom = txtNom.getText().trim();
            String prenom = txtPrenom.getText().trim();
            String ageText = txtAge.getText().trim();

            if (nom.isEmpty() || prenom.isEmpty() || ageText.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Veuillez renseigner le nom, le prenom et l'age.");
                return;
            }

            int age = Integer.parseInt(ageText);
            if (age < 0) {
                JOptionPane.showMessageDialog(this, "L'age doit etre positif.");
                return;
            }

            Patient patient = new Patient();
            patient.setNom(nom);
            patient.setPrenom(prenom);
            patient.setAge(age);

            patientService.save(patient);

            viderFormulaire();
            chargerPatients();
            JOptionPane.showMessageDialog(this, "Patient ajoute avec succes.");
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "L'age doit etre un nombre entier valide.");
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Erreur lors de l'ajout : " + ex.getMessage());
        }
    }

    private void modifierPatientSelectionne() {
        int selectedRow = table.getSelectedRow();
        if (selectedRow == -1) {
            JOptionPane.showMessageDialog(this, "Veuillez selectionner un patient dans le tableau.");
            return;
        }
        try {
            String nom = txtNom.getText().trim();
            String prenom = txtPrenom.getText().trim();
            String ageText = txtAge.getText().trim();

            if (nom.isEmpty() || prenom.isEmpty() || ageText.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Veuillez renseigner le nom, le prenom et l'age.");
                return;
            }

            int age = Integer.parseInt(ageText);
            if (age < 0) {
                JOptionPane.showMessageDialog(this, "L'age doit etre positif.");
                return;
            }

            Long id = ((Number) tableModel.getValueAt(selectedRow, 0)).longValue();

            Patient patient = new Patient();
            patient.setIdPatient(id);
            patient.setNom(nom);
            patient.setPrenom(prenom);
            patient.setAge(age);

            boolean ok = patientService.update(patient);
            chargerPatients();
            JOptionPane.showMessageDialog(this, ok ? "Patient modifie avec succes." : "Aucune modification effectuee.");
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "L'age doit etre un nombre entier valide.");
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Erreur lors de la modification : " + ex.getMessage());
        }
    }

    private void chargerPatients() {
        try {
            tableModel.setRowCount(0);
            List<Patient> patients = patientService.getPatientsSortedByName();
            for (Patient patient : patients) {
                tableModel.addRow(new Object[]{
                        patient.getIdPatient(),
                        patient.getNom(),
                        patient.getPrenom(),
                        patient.getAge()
                });
            }
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Erreur lors du chargement des patients : " + ex.getMessage());
        }
    }

    private void supprimerPatientSelectionne() {
        int selectedRow = table.getSelectedRow();
        if (selectedRow == -1) {
            JOptionPane.showMessageDialog(this, "Veuillez selectionner un patient dans le tableau.");
            return;
        }

        Long id = ((Number) tableModel.getValueAt(selectedRow, 0)).longValue();
        String nom = String.valueOf(tableModel.getValueAt(selectedRow, 1));

        int choix = JOptionPane.showConfirmDialog(
                this,
                "Voulez-vous vraiment supprimer le patient « " + nom + " » (id=" + id + ") ?",
                "Confirmation de suppression",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE
        );
        if (choix != JOptionPane.YES_OPTION) {
            return;
        }

        try {
            patientService.deleteById(id);
            viderFormulaire();
            chargerPatients();
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Erreur lors de la suppression : " + ex.getMessage());
        }
    }

    public static void afficher(PatientService patientService) {
        SwingUtilities.invokeLater(() -> new PatientFrame(patientService).setVisible(true));
    }
}