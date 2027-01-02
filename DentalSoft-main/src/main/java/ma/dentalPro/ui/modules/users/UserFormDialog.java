package ma.dentalPro.ui.modules.users;

import java.awt.*;
import java.util.function.Consumer;
import javax.swing.*;
import ma.dentalPro.domain.enums.RoleType;
import ma.dentalPro.service.security.users.UserManagementService.Compte;
import ma.dentalPro.service.security.users.UserManagementService.Saisie;
import ma.dentalPro.ui.view.palette.alert.Alert;

/** Formulaire : nouveau compte, modification, ou attribution d'un rôle. */
final class UserFormDialog extends JDialog {

    enum Mode { CREATION, MODIFICATION, ROLE }

    private final JTextField nom = new JTextField(24);
    private final JTextField prenom = new JTextField(24);
    private final JTextField login = new JTextField(24);
    private final JTextField email = new JTextField(24);
    private final JTextField tel = new JTextField(24);
    private final JPasswordField motDePasse = new JPasswordField(24);
    private final JComboBox<RoleType> role = new JComboBox<>(RoleType.values());
    private final JTextField specialite = new JTextField(24);
    private final JTextField numeroOrdre = new JTextField(24);
    private final JTextField poste = new JTextField(24);

    UserFormDialog(Window owner, Mode mode, Compte compte, Consumer<Saisie> action) {
        super(owner, mode == Mode.CREATION ? "Nouveau compte"
                : mode == Mode.MODIFICATION ? "Modifier le compte" : "Attribuer un rôle",
                ModalityType.APPLICATION_MODAL);
        var form = new JPanel(new GridLayout(0, 2, 10, 8));
        form.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
        if (compte != null) {
            nom.setText(compte.nom());
            prenom.setText(compte.prenom());
            login.setText(compte.login());
            email.setText(compte.email());
            tel.setText(compte.tel() == null ? "" : compte.tel());
            if (compte.role() != null) role.setSelectedItem(compte.role());
        }
        if (mode != Mode.ROLE) {
            line(form, "Nom *", nom);
            line(form, "Prénom *", prenom);
            line(form, "Login *", login);
            line(form, "Email *", email);
            line(form, "Téléphone", tel);
            line(form, mode == Mode.CREATION ? "Mot de passe * (8 min., Aa1@)"
                    : "Nouveau mot de passe (facultatif)", motDePasse);
        }
        if (mode != Mode.MODIFICATION) {
            line(form, "Rôle *", role);
            line(form, "Spécialité (médecin)", specialite);
            line(form, "N° d'ordre (médecin)", numeroOrdre);
            line(form, "Poste (secrétaire)", poste);
            role.addActionListener(e -> updateRoleFields());
            updateRoleFields();
        }

        var save = new JButton("Enregistrer");
        var cancel = new JButton("Annuler");
        cancel.addActionListener(e -> dispose());
        save.addActionListener(e -> {
            try {
                action.accept(new Saisie(nom.getText(), prenom.getText(), login.getText(),
                        email.getText(), tel.getText(), new String(motDePasse.getPassword()),
                        (RoleType) role.getSelectedItem(), specialite.getText(),
                        numeroOrdre.getText(), poste.getText()));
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

    private void updateRoleFields() {
        var selected = role.getSelectedItem();
        specialite.setEnabled(selected == RoleType.MEDECIN);
        numeroOrdre.setEnabled(selected == RoleType.MEDECIN);
        poste.setEnabled(selected == RoleType.SECRETAIRE);
    }

    private void line(JPanel form, String label, JComponent field) {
        form.add(new JLabel(label));
        form.add(field);
    }
}
