package ma.dentalPro.ui.modules.patient.view.dialog;

import java.awt.*;
import java.time.LocalDate;
import javax.swing.*;
import ma.dentalPro.domain.Certificat;

public class CertificatFormDialog extends JDialog {

    private final JTextField dateEmissionField;
    private final JSpinner dureeSpinner;
    private final JTextArea motifArea;
    private Certificat result;

    public CertificatFormDialog(Window owner, Long dossierMedicalId, Certificat existing) {
        super(owner, existing == null ? "Nouveau certificat" : "Modifier certificat",
                ModalityType.APPLICATION_MODAL);
        setSize(460, 270);
        setLocationRelativeTo(owner);

        LocalDate dateInit = (existing != null && existing.getDateEmission() != null)
                ? existing.getDateEmission()
                : LocalDate.now();
        int dureeInit = existing != null ? existing.getDureeReposJours() : 3;
        String motifInit = existing != null && existing.getMotif() != null ? existing.getMotif() : "";

        dateEmissionField = new JTextField(dateInit.toString());
        dureeSpinner = new JSpinner(new SpinnerNumberModel(Math.max(0, dureeInit), 0, 365, 1));
        motifArea = new JTextArea(motifInit, 3, 24);
        motifArea.setLineWrap(true);
        motifArea.setWrapStyleWord(true);

        JPanel form = new JPanel(new GridBagLayout());
        form.setBorder(BorderFactory.createEmptyBorder(14, 14, 8, 14));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 5, 5, 5);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        gbc.gridx = 0; gbc.gridy = 0; gbc.weightx = 0.35;
        form.add(new JLabel("Date émission (AAAA-MM-JJ) :"), gbc);
        gbc.gridx = 1; gbc.weightx = 0.65;
        form.add(dateEmissionField, gbc);

        gbc.gridx = 0; gbc.gridy = 1; gbc.weightx = 0.35;
        form.add(new JLabel("Durée repos (jours) :"), gbc);
        gbc.gridx = 1; gbc.weightx = 0.65;
        form.add(dureeSpinner, gbc);

        gbc.gridx = 0; gbc.gridy = 2; gbc.weightx = 0.35;
        form.add(new JLabel("Motif :"), gbc);
        gbc.gridx = 1; gbc.weightx = 0.65;
        form.add(new JScrollPane(motifArea), gbc);

        JButton btnOk = new JButton("Enregistrer");
        JButton btnCancel = new JButton("Annuler");
        btnOk.addActionListener(e -> onSave(dossierMedicalId, existing));
        btnCancel.addActionListener(e -> dispose());

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 8));
        buttons.add(btnCancel);
        buttons.add(btnOk);

        setLayout(new BorderLayout());
        add(form, BorderLayout.CENTER);
        add(buttons, BorderLayout.SOUTH);
    }

    private void onSave(Long dossierMedicalId, Certificat existing) {
        LocalDate dateEmission;
        try {
            dateEmission = LocalDate.parse(dateEmissionField.getText().trim());
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Format de date invalide (attendu : AAAA-MM-JJ).");
            return;
        }

        Certificat cert = existing != null ? existing : new Certificat();
        cert.setDossierMedicalId(dossierMedicalId);
        cert.setDateEmission(dateEmission);
        cert.setDureeReposJours((Integer) dureeSpinner.getValue());
        cert.setMotif(motifArea.getText().trim());

        this.result = cert;
        dispose();
    }

    public Certificat getResult() {
        return result;
    }
}