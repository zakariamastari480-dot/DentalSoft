package ma.dentalPro.ui.security;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Supplier;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingWorker;
import javax.swing.table.DefaultTableModel;
import ma.dentalPro.domain.enums.RoleType;
import ma.dentalPro.dto.security.authentication.UserPrincipal;
import ma.dentalPro.service.api.security.UserManagerService;
import ma.dentalPro.service.api.security.UserManagerService.CreateUserCommand;
import ma.dentalPro.service.api.security.UserManagerService.ManagedUserSummary;
import ma.dentalPro.service.api.security.UserManagerService.UpdateUserCommand;

public class UserManagerPanel extends JPanel {

    private final UserManagerService userManagerService;
    private final Supplier<UserPrincipal> currentActorSupplier;

    private final DefaultTableModel tableModel;
    private final JTable usersTable;

    private final JTextField txtIdCabinet = new JTextField("1", 8);
    private final JTextField txtNom = new JTextField(14);
    private final JTextField txtPrenom = new JTextField(14);
    private final JTextField txtEmail = new JTextField(18);
    private final JTextField txtLogin = new JTextField(14);
    private final JPasswordField txtPassword = new JPasswordField(14);
    private final JCheckBox chkActif = new JCheckBox("Compte actif", true);

    private final JCheckBox chkRoleAdmin = new JCheckBox("ADMIN");
    private final JCheckBox chkRoleMedecin = new JCheckBox("MEDECIN");
    private final JCheckBox chkRoleSecretaire = new JCheckBox("SECRETAIRE", true);

    private final JComboBox<RoleType> cbQuickRole = new JComboBox<>(RoleType.values());

    private final JButton btnRefresh = new JButton("Actualiser");
    private final JButton btnCreate = new JButton("Créer le compte");
    private final JButton btnUpdate = new JButton("Modifier sélectionné");
    private final JButton btnToggleActif = new JButton("Activer / Désactiver");
    private final JButton btnAssignRoles = new JButton("Appliquer rôles");

    private List<ManagedUserSummary> currentUsers = List.of();

    public UserManagerPanel(
            UserManagerService userManagerService,
            Supplier<UserPrincipal> currentActorSupplier
    ) {
        this.userManagerService = Objects.requireNonNull(userManagerService, "userManagerService est obligatoire");
        this.currentActorSupplier = Objects.requireNonNull(currentActorSupplier, "currentActorSupplier est obligatoire");

        setLayout(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        setBackground(new Color(241, 247, 250));

        String[] columns = {"ID", "Cabinet", "Nom", "Prénom", "Email", "Login", "État", "Rôles"};
        this.tableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        this.usersTable = new JTable(tableModel);
        this.usersTable.setRowHeight(24);
        this.usersTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                populateFormFromSelectedRow();
            }
        });

        add(buildHeader(), BorderLayout.NORTH);
        add(buildCenterSplit(), BorderLayout.CENTER);
        wireActions();

        chargerUtilisateurs();
    }

    private JPanel buildHeader() {
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(Color.WHITE);
        header.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(200, 218, 228)),
                BorderFactory.createEmptyBorder(10, 14, 10, 14)
        ));

        JLabel title = new JLabel("Gestion des comptes et rôles (UserManager)");
        title.setFont(new Font("SansSerif", Font.BOLD, 16));
        title.setForeground(new Color(11, 47, 89));

        JPanel rightButtons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        rightButtons.setOpaque(false);
        rightButtons.add(btnRefresh);

        header.add(title, BorderLayout.WEST);
        header.add(rightButtons, BorderLayout.EAST);
        return header;
    }

    private JPanel buildCenterSplit() {
        JPanel container = new JPanel(new BorderLayout(10, 10));
        container.setOpaque(false);

        JPanel tableCard = new JPanel(new BorderLayout(6, 6));
        tableCard.setBackground(Color.WHITE);
        tableCard.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(200, 218, 228)),
                BorderFactory.createEmptyBorder(10, 10, 10, 10)
        ));

        JScrollPane scrollPane = new JScrollPane(usersTable);
        tableCard.add(scrollPane, BorderLayout.CENTER);

        JPanel selectionActions = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        selectionActions.setOpaque(false);
        selectionActions.add(btnToggleActif);
        selectionActions.add(new JLabel("Rôle rapide :"));
        selectionActions.add(cbQuickRole);
        selectionActions.add(btnAssignRoles);
        tableCard.add(selectionActions, BorderLayout.SOUTH);

        container.add(tableCard, BorderLayout.CENTER);
        container.add(buildFormCard(), BorderLayout.EAST);
        return container;
    }

    private JPanel buildFormCard() {
        JPanel card = new JPanel(new GridBagLayout());
        card.setBackground(Color.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(200, 218, 228)),
                BorderFactory.createEmptyBorder(12, 12, 12, 12)
        ));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(4, 4, 4, 4);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.anchor = GridBagConstraints.WEST;

        int row = 0;
        addField(card, gbc, row++, "ID Cabinet :", txtIdCabinet);
        addField(card, gbc, row++, "Nom * :", txtNom);
        addField(card, gbc, row++, "Prénom * :", txtPrenom);
        addField(card, gbc, row++, "Email * :", txtEmail);
        addField(card, gbc, row++, "Login * :", txtLogin);
        addField(card, gbc, row++, "Mot de passe * :", txtPassword);

        gbc.gridx = 0;
        gbc.gridy = row;
        gbc.gridwidth = 2;
        card.add(chkActif, gbc);
        row++;

        JPanel rolesPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
        rolesPanel.setOpaque(false);
        rolesPanel.add(new JLabel("Rôles :"));
        rolesPanel.add(chkRoleAdmin);
        rolesPanel.add(chkRoleMedecin);
        rolesPanel.add(chkRoleSecretaire);

        gbc.gridx = 0;
        gbc.gridy = row;
        gbc.gridwidth = 2;
        card.add(rolesPanel, gbc);
        row++;

        JPanel buttonsPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
        buttonsPanel.setOpaque(false);
        buttonsPanel.add(btnCreate);
        buttonsPanel.add(btnUpdate);

        gbc.gridx = 0;
        gbc.gridy = row;
        gbc.gridwidth = 2;
        card.add(buttonsPanel, gbc);

        return card;
    }

    private void addField(JPanel panel, GridBagConstraints gbc, int row, String label, JTextField field) {
        gbc.gridwidth = 1;
        gbc.gridx = 0;
        gbc.gridy = row;
        panel.add(new JLabel(label), gbc);

        gbc.gridx = 1;
        panel.add(field, gbc);
    }

    private void wireActions() {
        btnRefresh.addActionListener(e -> chargerUtilisateurs());
        btnCreate.addActionListener(e -> creerCompte());
        btnUpdate.addActionListener(e -> modifierCompteSelectionne());
        btnToggleActif.addActionListener(e -> basculerEtatCompte());
        btnAssignRoles.addActionListener(e -> assignerRolesSelectionnes());
    }

    private void setBusy(boolean busy) {
        btnRefresh.setEnabled(!busy);
        btnCreate.setEnabled(!busy);
        btnUpdate.setEnabled(!busy);
        btnToggleActif.setEnabled(!busy);
        btnAssignRoles.setEnabled(!busy);
    }

    private ManagedUserSummary getSelectedUser() {
        int selectedRow = usersTable.getSelectedRow();
        if (selectedRow < 0 || selectedRow >= currentUsers.size()) {
            JOptionPane.showMessageDialog(
                    this,
                    "Sélectionne d'abord un compte dans le tableau.",
                    "Sélection requise",
                    JOptionPane.WARNING_MESSAGE
            );
            return null;
        }
        return currentUsers.get(selectedRow);
    }

    private void populateFormFromSelectedRow() {
        ManagedUserSummary selected = getSelectedUserNoAlert();
        if (selected == null) {
            return;
        }
        txtIdCabinet.setText(selected.idCabinet() != null ? String.valueOf(selected.idCabinet()) : "");
        txtNom.setText(selected.nom());
        txtPrenom.setText(selected.prenom());
        txtEmail.setText(selected.email());
        txtLogin.setText(selected.login());
        txtPassword.setText("");
        chkActif.setSelected(selected.actif());

        chkRoleAdmin.setSelected(selected.roles().contains(RoleType.ADMIN));
        chkRoleMedecin.setSelected(selected.roles().contains(RoleType.MEDECIN));
        chkRoleSecretaire.setSelected(selected.roles().contains(RoleType.SECRETAIRE));
    }

    private ManagedUserSummary getSelectedUserNoAlert() {
        int selectedRow = usersTable.getSelectedRow();
        if (selectedRow < 0 || selectedRow >= currentUsers.size()) {
            return null;
        }
        return currentUsers.get(selectedRow);
    }

    private Long parseOptionalLong(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        return Long.parseLong(raw.trim());
    }

    private List<RoleType> collectCheckedRoles() {
        List<RoleType> roles = new ArrayList<>();
        if (chkRoleAdmin.isSelected()) {
            roles.add(RoleType.ADMIN);
        }
        if (chkRoleMedecin.isSelected()) {
            roles.add(RoleType.MEDECIN);
        }
        if (chkRoleSecretaire.isSelected()) {
            roles.add(RoleType.SECRETAIRE);
        }
        return roles;
    }

    public void chargerUtilisateurs() {
        UserPrincipal actor = currentActorSupplier.get();
        setBusy(true);

        new SwingWorker<List<ManagedUserSummary>, Void>() {
            @Override
            protected List<ManagedUserSummary> doInBackground() {
                return userManagerService.listerComptes(actor);
            }

            @Override
            protected void done() {
                setBusy(false);
                try {
                    currentUsers = get();
                    tableModel.setRowCount(0);
                    for (ManagedUserSummary u : currentUsers) {
                        String rolesLabel = u.roles().stream()
                                .map(Enum::name)
                                .reduce((a, b) -> a + ", " + b)
                                .orElse("-");
                        tableModel.addRow(new Object[]{
                                u.id(),
                                u.idCabinet(),
                                u.nom(),
                                u.prenom(),
                                u.email(),
                                u.login(),
                                u.actif() ? "ACTIF" : "INACTIF",
                                rolesLabel
                        });
                    }
                } catch (Exception ex) {
                    showError("Chargement impossible", unwrapMessage(ex));
                }
            }
        }.execute();
    }

    private void creerCompte() {
        UserPrincipal actor = currentActorSupplier.get();
        final Long idCabinet;
        try {
            idCabinet = parseOptionalLong(txtIdCabinet.getText());
        } catch (NumberFormatException ex) {
            showError("Valeur invalide", "ID Cabinet doit être un nombre valide.");
            return;
        }

        CreateUserCommand cmd = new CreateUserCommand(
                idCabinet,
                txtNom.getText(),
                txtPrenom.getText(),
                txtEmail.getText(),
                txtLogin.getText(),
                new String(txtPassword.getPassword()),
                chkActif.isSelected(),
                collectCheckedRoles()
        );

        setBusy(true);
        new SwingWorker<ManagedUserSummary, Void>() {
            @Override
            protected ManagedUserSummary doInBackground() {
                return userManagerService.creerCompte(actor, cmd);
            }

            @Override
            protected void done() {
                setBusy(false);
                try {
                    get();
                    txtPassword.setText("");
                    chargerUtilisateurs();
                } catch (Exception ex) {
                    showError("Création impossible", unwrapMessage(ex));
                }
            }
        }.execute();
    }

    private void modifierCompteSelectionne() {
        ManagedUserSummary selected = getSelectedUser();
        if (selected == null) {
            return;
        }

        UserPrincipal actor = currentActorSupplier.get();
        final Long idCabinet;
        try {
            idCabinet = parseOptionalLong(txtIdCabinet.getText());
        } catch (NumberFormatException ex) {
            showError("Valeur invalide", "ID Cabinet doit être un nombre valide.");
            return;
        }

        UpdateUserCommand cmd = new UpdateUserCommand(
                selected.id(),
                idCabinet,
                txtNom.getText(),
                txtPrenom.getText(),
                txtEmail.getText(),
                chkActif.isSelected()
        );

        setBusy(true);
        new SwingWorker<ManagedUserSummary, Void>() {
            @Override
            protected ManagedUserSummary doInBackground() {
                return userManagerService.modifierCompte(actor, cmd);
            }

            @Override
            protected void done() {
                setBusy(false);
                try {
                    get();
                    chargerUtilisateurs();
                } catch (Exception ex) {
                    showError("Modification impossible", unwrapMessage(ex));
                }
            }
        }.execute();
    }

    private void basculerEtatCompte() {
        ManagedUserSummary selected = getSelectedUser();
        if (selected == null) {
            return;
        }

        UserPrincipal actor = currentActorSupplier.get();
        boolean nouvelEtat = !selected.actif();

        setBusy(true);
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() {
                userManagerService.changerEtatCompte(actor, selected.id(), nouvelEtat);
                return null;
            }

            @Override
            protected void done() {
                setBusy(false);
                try {
                    get();
                    chargerUtilisateurs();
                } catch (Exception ex) {
                    showError("Changement d'état impossible", unwrapMessage(ex));
                }
            }
        }.execute();
    }

    private void assignerRolesSelectionnes() {
        ManagedUserSummary selected = getSelectedUser();
        if (selected == null) {
            return;
        }

        List<RoleType> roles = collectCheckedRoles();
        if (roles.isEmpty()) {
            RoleType quick = (RoleType) cbQuickRole.getSelectedItem();
            if (quick != null) {
                roles = List.of(quick);
            }
        }

        final List<RoleType> finalRoles = roles;
        UserPrincipal actor = currentActorSupplier.get();

        setBusy(true);
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() {
                userManagerService.assignerRoles(actor, selected.id(), finalRoles);
                return null;
            }

            @Override
            protected void done() {
                setBusy(false);
                try {
                    get();
                    chargerUtilisateurs();
                } catch (Exception ex) {
                    showError("Attribution des rôles impossible", unwrapMessage(ex));
                }
            }
        }.execute();
    }

    private String unwrapMessage(Throwable ex) {
        Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
        return cause.getMessage() != null ? cause.getMessage() : cause.toString();
    }

    private void showError(String title, String message) {
        JOptionPane.showMessageDialog(this, message, title, JOptionPane.ERROR_MESSAGE);
    }
}