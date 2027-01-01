package ma.dentalPro.ui.modules.patient.view.dialog;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Frame;
import java.awt.GridLayout;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;
import ma.dentalPro.domain.Medicament;
import ma.dentalPro.shared.RoleGuard;

public class MedicamentFormDialog<T> extends JDialog {

    private final JTextField nomCommercialField = new JTextField(24);
    private final JTextField moleculeField = new JTextField(24);
    private final JTextField dosageField = new JTextField(24);
    private final JTextField formeField = new JTextField(24);
    private final JCheckBox actifCheckBox = new JCheckBox("Actif", true);

    private T result;
    private final Class<T> entityClass;
    private final boolean canEditMedicament;

    public MedicamentFormDialog(Frame owner, Class<T> entityClass, T existing) {
        super(owner, existing == null ? "Ajouter un médicament" : "Modifier le médicament", true);
        this.entityClass = entityClass;
        this.canEditMedicament = RoleGuard.isMedecin(RoleGuard.getCurrentRole());
        setLayout(new BorderLayout(10, 10));

        JPanel form = new JPanel(new GridLayout(0, 2, 8, 8));
        form.setBorder(BorderFactory.createEmptyBorder(12, 12, 8, 12));

        form.add(new JLabel("Nom commercial * :"));
        form.add(nomCommercialField);

        form.add(new JLabel("Molécule :"));
        form.add(moleculeField);

        form.add(new JLabel("Dosage :"));
        form.add(dosageField);

        form.add(new JLabel("Forme :"));
        form.add(formeField);

        form.add(new JLabel("Statut :"));
        form.add(actifCheckBox);

        populateFromExisting(existing);

        JButton saveBtn = new JButton("Enregistrer");
        JButton cancelBtn = new JButton("Annuler");

        applyRoleLock(saveBtn);

        saveBtn.addActionListener(e -> onSave(existing));
        cancelBtn.addActionListener(e -> dispose());

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 8));
        buttons.add(cancelBtn);
        buttons.add(saveBtn);

        add(form, BorderLayout.CENTER);
        add(buttons, BorderLayout.SOUTH);

        pack();
        setMinimumSize(getSize());
        setLocationRelativeTo(owner);
    }

    private void applyRoleLock(JButton saveBtn) {
        nomCommercialField.setEditable(canEditMedicament);
        moleculeField.setEditable(canEditMedicament);
        dosageField.setEditable(canEditMedicament);
        formeField.setEditable(canEditMedicament);
        actifCheckBox.setEnabled(canEditMedicament);

        saveBtn.setEnabled(canEditMedicament);
        if (!canEditMedicament) {
            String msg = "Accès refusé : réservé au médecin (rôle : " + RoleGuard.getCurrentRole() + ").";
            saveBtn.setToolTipText(msg);
            setTitle("Consultation médicament (lecture seule)");
        }
    }

    private void populateFromExisting(T existing) {
        if (existing instanceof Medicament m) {
            nomCommercialField.setText(nullToEmpty(m.getNomCommercial()));
            moleculeField.setText(nullToEmpty(m.getMolecule()));
            dosageField.setText(nullToEmpty(m.getDosage()));
            formeField.setText(nullToEmpty(m.getForme()));
            actifCheckBox.setSelected(m.isActif());
        }
    }

    private void onSave(T existing) {
        if (!canEditMedicament) {
            JOptionPane.showMessageDialog(
                    this,
                    "Action réservée au médecin.",
                    "Accès refusé",
                    JOptionPane.WARNING_MESSAGE
            );
            return;
        }

        String nomCommercial = nomCommercialField.getText().trim();
        if (nomCommercial.isEmpty()) {
            JOptionPane.showMessageDialog(
                    this,
                    "Le nom commercial est obligatoire.",
                    "Validation",
                    JOptionPane.WARNING_MESSAGE
            );
            nomCommercialField.requestFocusInWindow();
            return;
        }

        try {
            T instance = existing != null
                    ? existing
                    : entityClass.getDeclaredConstructor().newInstance();

            if (instance instanceof Medicament m) {
                m.setNomCommercial(nomCommercial);
                m.setMolecule(blankToNull(moleculeField.getText()));
                m.setDosage(blankToNull(dosageField.getText()));
                m.setForme(blankToNull(formeField.getText()));
                m.setActif(actifCheckBox.isSelected());
            }

            this.result = instance;
            dispose();
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(
                    this,
                    "Erreur instanciation : " + ex.getMessage(),
                    "Erreur",
                    JOptionPane.ERROR_MESSAGE
            );
        }
    }

    public T getResult() {
        return result;
    }

    private String nullToEmpty(String value) {
        return value == null ? "" : value;
    }

    private String blankToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}