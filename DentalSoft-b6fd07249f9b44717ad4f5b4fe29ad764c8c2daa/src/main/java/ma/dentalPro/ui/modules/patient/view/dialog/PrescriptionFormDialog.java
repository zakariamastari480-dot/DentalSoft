package ma.dentalPro.ui.modules.patient.view.dialog;

import java.awt.*;
import java.util.List;
import javax.swing.*;
import ma.dentalPro.domain.Medicament;
import ma.dentalPro.domain.Prescription;

public class PrescriptionFormDialog extends JDialog {

    private final JComboBox<Medicament> medicamentCombo;
    private final JSpinner quantiteSpinner;
    private final JTextField posologieField;
    private Prescription result;

    public PrescriptionFormDialog(Window owner, List<Medicament> medicamentsActifs) {
        super(owner, "Ajouter une prescription", ModalityType.APPLICATION_MODAL);
        setSize(440, 230);
        setLocationRelativeTo(owner);

        medicamentCombo = new JComboBox<>(medicamentsActifs.toArray(new Medicament[0]));
        medicamentCombo.setRenderer((list, value, index, isSelected, cellHasFocus) -> {
            String text = value == null
                    ? ""
                    : value.getNomCommercial() + " (" + value.getDosage() + ")";
            JLabel label = new JLabel(text);
            label.setOpaque(true);
            if (isSelected) {
                label.setBackground(list.getSelectionBackground());
                label.setForeground(list.getSelectionForeground());
            }
            return label;
        });

        quantiteSpinner = new JSpinner(new SpinnerNumberModel(1, 1, 1000, 1));
        posologieField = new JTextField();

        JPanel form = new JPanel(new GridLayout(3, 2, 8, 10));
        form.setBorder(BorderFactory.createEmptyBorder(14, 14, 8, 14));
        form.add(new JLabel("Médicament (actif) :"));
        form.add(medicamentCombo);
        form.add(new JLabel("Quantité :"));
        form.add(quantiteSpinner);
        form.add(new JLabel("Posologie :"));
        form.add(posologieField);

        JButton btnOk = new JButton("Ajouter");
        JButton btnCancel = new JButton("Annuler");
        btnOk.addActionListener(e -> onSave());
        btnCancel.addActionListener(e -> dispose());

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 8));
        buttons.add(btnCancel);
        buttons.add(btnOk);

        setLayout(new BorderLayout());
        add(form, BorderLayout.CENTER);
        add(buttons, BorderLayout.SOUTH);
    }

    private void onSave() {
        Medicament med = (Medicament) medicamentCombo.getSelectedItem();
        if (med == null) {
            JOptionPane.showMessageDialog(this, "Sélectionnez un médicament actif.");
            return;
        }
        String posologie = posologieField.getText().trim();
        if (posologie.isEmpty()) {
            JOptionPane.showMessageDialog(this, "La posologie est obligatoire.");
            return;
        }

        Prescription p = new Prescription();
        p.setMedicamentId(med.getIdMedicament());
        p.setQuantite((Integer) quantiteSpinner.getValue());
        p.setPosologie(posologie);
        this.result = p;
        dispose();
    }

    public Prescription getResult() {
        return result;
    }
}