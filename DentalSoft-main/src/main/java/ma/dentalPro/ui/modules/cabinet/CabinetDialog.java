package ma.dentalPro.ui.modules.cabinet;

import java.awt.*;
import javax.swing.*;
import ma.dentalPro.config.ApplicationContext;
import ma.dentalPro.service.cabinet.CabinetService;
import ma.dentalPro.service.cabinet.CabinetService.Cabinet;
import ma.dentalPro.ui.view.palette.alert.Alert;

/** Écran « Paramètres du cabinet ». */
public final class CabinetDialog extends JDialog {

    private final JTextField nom = new JTextField(28);
    private final JTextField adresse = new JTextField(28);
    private final JTextField telephone = new JTextField(28);
    private final JTextField email = new JTextField(28);
    private final JTextField ice = new JTextField(28);

    private CabinetDialog(Window owner, CabinetService service, Cabinet cabinet) {
        super(owner, "Paramètres du cabinet", ModalityType.APPLICATION_MODAL);
        var form = new JPanel(new GridLayout(0, 2, 10, 8));
        form.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
        line(form, "Nom du cabinet *", nom, cabinet.nom());
        line(form, "Adresse", adresse, cabinet.adresse());
        line(form, "Téléphone", telephone, cabinet.telephone());
        line(form, "Email", email, cabinet.email());
        line(form, "ICE", ice, cabinet.ice());

        var save = new JButton("Enregistrer");
        var cancel = new JButton("Annuler");
        cancel.addActionListener(e -> dispose());
        save.addActionListener(e -> {
            try {
                service.save(new Cabinet(nom.getText(), adresse.getText(), telephone.getText(),
                        email.getText(), ice.getText()));
                Alert.success(this, "Paramètres enregistrés.");
                dispose();
            } catch (RuntimeException exception) {
                Alert.error(this, exception.getMessage());
            }
        });
        var buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        buttons.add(cancel);
        buttons.add(save);
        add(form, BorderLayout.CENTER);
        add(buttons, BorderLayout.SOUTH);
        getRootPane().setDefaultButton(save);
        pack();
        setLocationRelativeTo(owner);
    }

    public static void open(Window owner) {
        try {
            var service = ApplicationContext.getInstance().getBean(CabinetService.class);
            new CabinetDialog(owner, service, service.get()).setVisible(true);
        } catch (RuntimeException exception) {
            Alert.error(owner, exception.getMessage());
        }
    }

    private void line(JPanel form, String label, JTextField field, String value) {
        field.setText(value == null ? "" : value);
        form.add(new JLabel(label));
        form.add(field);
    }
}