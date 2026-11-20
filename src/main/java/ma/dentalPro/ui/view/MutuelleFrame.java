package ma.dentalPro.ui.view;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.FlowLayout;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.DefaultComboBoxModel;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableModel;
import ma.dentalPro.domain.Mutuelle;
import ma.dentalPro.domain.Patient;
import ma.dentalPro.service.api.MutuelleService;
import ma.dentalPro.service.api.PatientService;

/**
 * Page Mutuelles : onglet 1 = gestion des mutuelles (CRUD),
 * onglet 2 = rattachement d'un patient a une mutuelle.
 */
public class MutuelleFrame extends JFrame {

    private final MutuelleService mutuelleService;
    private final PatientService patientService;

    // ----- Onglet 1 : mutuelles -----
    private final JTextField txtNom = new JTextField(15);
    private final JTextField txtTaux = new JTextField(6);
    private final DefaultTableModel mutuelleModel = nonEditable(new Object[]{"ID", "Nom", "Taux de couverture (%)"});
    private final JTable mutuelleTable = new JTable(mutuelleModel);

    // ----- Onglet 2 : rattachement -----
    private final DefaultTableModel patientModel = nonEditable(new Object[]{"ID", "Nom", "Prenom", "Mutuelle"});
    private final JTable patientTable = new JTable(patientModel);
    private final JComboBox<Mutuelle> comboMutuelles = new JComboBox<>();

    public MutuelleFrame(MutuelleService mutuelleService, PatientService patientService) {
        this.mutuelleService = mutuelleService;
        this.patientService = patientService;

        setTitle("DentalPro - Gestion des Mutuelles");
        setSize(800, 520);
        // DISPOSE : on ferme seulement cette page, pas toute l'application
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setLocationRelativeTo(null);

        JTabbedPane onglets = new JTabbedPane();
        onglets.addTab("Mutuelles", construireOngletMutuelles());
        onglets.addTab("Rattacher un patient", construireOngletRattachement());
        add(onglets, BorderLayout.CENTER);

        chargerMutuelles();
        chargerPatients();
    }

    private static DefaultTableModel nonEditable(Object[] colonnes) {
        return new DefaultTableModel(colonnes, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
    }

    // =====================================================================
    // Onglet 1 : gestion des mutuelles
    // =====================================================================
    private JPanel construireOngletMutuelles() {
        JPanel champs = new JPanel(new FlowLayout(FlowLayout.LEFT));
        champs.add(new JLabel("Nom :"));
        champs.add(txtNom);
        champs.add(new JLabel("Taux de couverture (%) :"));
        champs.add(txtTaux);

        JButton btnAjouter = new JButton("Ajouter");
        JButton btnModifier = new JButton("Modifier");
        JButton btnSupprimer = new JButton("Supprimer");
        JButton btnActualiser = new JButton("Actualiser");

        JPanel boutons = new JPanel(new FlowLayout(FlowLayout.LEFT));
        boutons.add(btnAjouter);
        boutons.add(btnModifier);
        boutons.add(btnSupprimer);
        boutons.add(btnActualiser);

        JPanel haut = new JPanel(new BorderLayout());
        haut.add(champs, BorderLayout.NORTH);
        haut.add(boutons, BorderLayout.SOUTH);

        mutuelleTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        mutuelleTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                remplirFormulaireDepuisSelection();
            }
        });

        btnAjouter.addActionListener(e -> ajouterMutuelle());
        btnModifier.addActionListener(e -> modifierMutuelle());
        btnSupprimer.addActionListener(e -> supprimerMutuelle());
        btnActualiser.addActionListener(e -> {
            chargerMutuelles();
            chargerPatients();
        });

        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        panel.add(haut, BorderLayout.NORTH);
        panel.add(new JScrollPane(mutuelleTable), BorderLayout.CENTER);
        return panel;
    }

    private void remplirFormulaireDepuisSelection() {
        int row = mutuelleTable.getSelectedRow();
        if (row == -1) {
            return;
        }
        txtNom.setText(String.valueOf(mutuelleModel.getValueAt(row, 1)));
        txtTaux.setText(String.valueOf(mutuelleModel.getValueAt(row, 2)));
    }

    private void viderFormulaire() {
        txtNom.setText("");
        txtTaux.setText("");
    }

    /** Lit le formulaire ; retourne null (apres message) si les champs sont invalides. */
    private Mutuelle lireFormulaire() {
        String nom = txtNom.getText().trim();
        String tauxTexte = txtTaux.getText().trim().replace(',', '.');
        if (nom.isEmpty() || tauxTexte.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Veuillez renseigner le nom et le taux de couverture.");
            return null;
        }
        try {
            double taux = Double.parseDouble(tauxTexte);
            return Mutuelle.builder().nom(nom).tauxCouverture(taux).build();
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Le taux de couverture doit etre un nombre (ex : 70 ou 70.5).");
            return null;
        }
    }

    private void ajouterMutuelle() {
        Mutuelle mutuelle = lireFormulaire();
        if (mutuelle == null) {
            return;
        }
        try {
            mutuelleService.save(mutuelle);
            viderFormulaire();
            chargerMutuelles();
            JOptionPane.showMessageDialog(this, "Mutuelle ajoutee avec succes.");
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Erreur lors de l'ajout : " + ex.getMessage());
        }
    }

    private void modifierMutuelle() {
        int row = mutuelleTable.getSelectedRow();
        if (row == -1) {
            JOptionPane.showMessageDialog(this, "Veuillez selectionner une mutuelle dans le tableau.");
            return;
        }
        Mutuelle mutuelle = lireFormulaire();
        if (mutuelle == null) {
            return;
        }
        try {
            mutuelle.setIdMutuelle(((Number) mutuelleModel.getValueAt(row, 0)).longValue());
            boolean ok = mutuelleService.update(mutuelle);
            chargerMutuelles();
            chargerPatients();
            JOptionPane.showMessageDialog(this, ok ? "Mutuelle modifiee avec succes." : "Aucune modification effectuee.");
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Erreur lors de la modification : " + ex.getMessage());
        }
    }

    private void supprimerMutuelle() {
        int row = mutuelleTable.getSelectedRow();
        if (row == -1) {
            JOptionPane.showMessageDialog(this, "Veuillez selectionner une mutuelle dans le tableau.");
            return;
        }
        Long id = ((Number) mutuelleModel.getValueAt(row, 0)).longValue();
        String nom = String.valueOf(mutuelleModel.getValueAt(row, 1));

        int choix = JOptionPane.showConfirmDialog(
                this,
                "Supprimer la mutuelle « " + nom + " » ?\nLes patients rattaches passeront a « sans mutuelle ».",
                "Confirmation de suppression",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE
        );
        if (choix != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            mutuelleService.deleteById(id);
            viderFormulaire();
            chargerMutuelles();
            chargerPatients();
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Erreur lors de la suppression : " + ex.getMessage());
        }
    }

    private void chargerMutuelles() {
        try {
            mutuelleModel.setRowCount(0);
            List<Mutuelle> mutuelles = mutuelleService.getAll();
            DefaultComboBoxModel<Mutuelle> comboModel = new DefaultComboBoxModel<>();
            for (Mutuelle m : mutuelles) {
                mutuelleModel.addRow(new Object[]{m.getIdMutuelle(), m.getNom(), m.getTauxCouverture()});
                comboModel.addElement(m);
            }
            comboMutuelles.setModel(comboModel);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Erreur lors du chargement des mutuelles : " + ex.getMessage());
        }
    }

    // =====================================================================
    // Onglet 2 : rattachement patient -> mutuelle
    // =====================================================================
    private JPanel construireOngletRattachement() {
        comboMutuelles.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                          boolean isSelected, boolean cellHasFocus) {
                super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                if (value instanceof Mutuelle m) {
                    setText(m.getNom() + " (" + m.getTauxCouverture() + " %)");
                }
                return this;
            }
        });

        JButton btnRattacher = new JButton("Rattacher");
        JButton btnDetacher = new JButton("Detacher la mutuelle");
        JButton btnActualiser = new JButton("Actualiser");

        JPanel haut = new JPanel(new FlowLayout(FlowLayout.LEFT));
        haut.add(new JLabel("Mutuelle :"));
        haut.add(comboMutuelles);
        haut.add(btnRattacher);
        haut.add(btnDetacher);
        haut.add(btnActualiser);

        patientTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);

        btnRattacher.addActionListener(e -> rattacher());
        btnDetacher.addActionListener(e -> detacher());
        btnActualiser.addActionListener(e -> {
            chargerMutuelles();
            chargerPatients();
        });

        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        panel.add(new JLabel("1) Selectionnez un patient   2) Choisissez une mutuelle   3) Cliquez sur Rattacher"),
                BorderLayout.SOUTH);
        panel.add(haut, BorderLayout.NORTH);
        panel.add(new JScrollPane(patientTable), BorderLayout.CENTER);
        return panel;
    }

    private Long idPatientSelectionne() {
        int row = patientTable.getSelectedRow();
        if (row == -1) {
            JOptionPane.showMessageDialog(this, "Veuillez selectionner un patient dans le tableau.");
            return null;
        }
        return ((Number) patientModel.getValueAt(row, 0)).longValue();
    }

    private void rattacher() {
        Long idPatient = idPatientSelectionne();
        if (idPatient == null) {
            return;
        }
        Mutuelle mutuelle = (Mutuelle) comboMutuelles.getSelectedItem();
        if (mutuelle == null) {
            JOptionPane.showMessageDialog(this, "Aucune mutuelle disponible : creez-en une dans l'onglet Mutuelles.");
            return;
        }
        try {
            boolean ok = patientService.rattacherMutuelle(idPatient, mutuelle.getIdMutuelle());
            chargerPatients();
            JOptionPane.showMessageDialog(this, ok ? "Patient rattache a la mutuelle " + mutuelle.getNom() + "."
                    : "Aucune modification effectuee.");
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Erreur lors du rattachement : " + ex.getMessage());
        }
    }

    private void detacher() {
        Long idPatient = idPatientSelectionne();
        if (idPatient == null) {
            return;
        }
        try {
            patientService.rattacherMutuelle(idPatient, null);
            chargerPatients();
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Erreur lors du detachement : " + ex.getMessage());
        }
    }

    private void chargerPatients() {
        try {
            patientModel.setRowCount(0);
            for (Patient p : patientService.getPatientsSortedByName()) {
                patientModel.addRow(new Object[]{
                        p.getIdPatient(),
                        p.getNom(),
                        p.getPrenom(),
                        p.getMutuelle() == null
                                ? "-"
                                : p.getMutuelle().getNom() + " (" + p.getMutuelle().getTauxCouverture() + " %)"
                });
            }
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Erreur lors du chargement des patients : " + ex.getMessage());
        }
    }
}