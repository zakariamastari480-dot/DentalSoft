package ma.dentalPro.ui.security;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Supplier;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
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
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import ma.dentalPro.domain.enums.RoleType;
import ma.dentalPro.dto.security.authentication.UserPrincipal;
import ma.dentalPro.service.api.security.UserManagerService;
import ma.dentalPro.service.api.security.UserManagerService.CreateUserCommand;
import ma.dentalPro.service.api.security.UserManagerService.ManagedUserSummary;
import ma.dentalPro.service.api.security.UserManagerService.UpdateUserCommand;
import ma.dentalPro.ui.view.palette.Theme;

/**
 * Écran de gestion des comptes utilisateurs et des rôles (BF-04 à BF-06, BF-36, BNF-04).
 * Design aligné sur le thème DentalPro (Cabinet / Patients) sans chevauchement de boutons.
 */
public class UserManagerPanel extends JPanel {

    private static final int PAGE_SIZE = 10;
    private static final Font FONT_NORMAL = new Font("Segoe UI", Font.PLAIN, 13);
    private static final Font FONT_BOLD = new Font("Segoe UI", Font.BOLD, 13);

    private final UserManagerService userManagerService;
    private final Supplier<UserPrincipal> currentActorSupplier;

    private final DefaultTableModel tableModel;
    private final JTable usersTable;

    private final JTextField txtSearch = new JTextField(12);
    private final JComboBox<String> cbFilterRole = new JComboBox<>(new String[]{"TOUS", "ADMIN", "MEDECIN", "SECRETAIRE"});
    private final JButton btnFilter = new JButton("Filtrer");
    private final JButton btnPrevPage = new JButton("< Précédent");
    private final JButton btnNextPage = new JButton("Suivant >");
    private final JLabel lblPageInfo = new JLabel("Page 1 / 1 (0)");

    private final JTextField txtIdCabinet = new JTextField("1");
    private final JTextField txtNom = new JTextField();
    private final JTextField txtPrenom = new JTextField();
    private final JTextField txtEmail = new JTextField();
    private final JTextField txtLogin = new JTextField();
    private final JPasswordField txtPassword = new JPasswordField();
    private final JCheckBox chkActif = new JCheckBox("Compte actif", true);

    private final JCheckBox chkRoleAdmin = new JCheckBox("ADMIN");
    private final JCheckBox chkRoleMedecin = new JCheckBox("MEDECIN");
    private final JCheckBox chkRoleSecretaire = new JCheckBox("SECRETAIRE", true);

    private final JComboBox<RoleType> cbQuickRole = new JComboBox<>(RoleType.values());

    private final JButton btnRefresh = new JButton("Actualiser");
    private final JButton btnCreate = new JButton("Créer le compte");
    private final JButton btnUpdate = new JButton("Modifier");
    private final JButton btnToggleActif = new JButton("Activer / Désactiver");
    private final JButton btnAssignRoles = new JButton("Appliquer");

    private List<ManagedUserSummary> allUsers = List.of();
    private List<ManagedUserSummary> currentUsers = List.of();
    private int currentPage = 0;

    public UserManagerPanel(
            UserManagerService userManagerService,
            Supplier<UserPrincipal> currentActorSupplier
    ) {
        this.userManagerService = Objects.requireNonNull(userManagerService, "userManagerService est obligatoire");
        this.currentActorSupplier = Objects.requireNonNull(currentActorSupplier, "currentActorSupplier est obligatoire");

        setLayout(new BorderLayout(12, 12));
        setBorder(new EmptyBorder(14, 16, 12, 16));
        setBackground(Theme.BACKGROUND);

        String[] columns = {"ID", "Cabinet", "Nom", "Prénom", "Email", "Login", "État", "Rôles"};
        this.tableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        this.usersTable = new JTable(tableModel);
        this.usersTable.setRowHeight(28);
        this.usersTable.setFont(FONT_NORMAL);
        this.usersTable.getTableHeader().setFont(FONT_BOLD);
        this.usersTable.getTableHeader().setBackground(Theme.ACCENT_SOFT);
        this.usersTable.getTableHeader().setForeground(Theme.PRIMARY);
        this.usersTable.setSelectionBackground(new Color(224, 242, 248));
        this.usersTable.setSelectionForeground(Theme.TEXT);
        this.usersTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                populateFormFromSelectedRow();
            }
        });

        applyFieldStyles();
        add(buildHeader(), BorderLayout.NORTH);
        add(buildCenterSplit(), BorderLayout.CENTER);
        wireActions();

        chargerUtilisateurs();
    }

    private void applyFieldStyles() {
        for (JTextField field : new JTextField[]{
                txtSearch, txtIdCabinet, txtNom, txtPrenom, txtEmail, txtLogin, txtPassword
        }) {
            field.setFont(FONT_NORMAL);
            field.setForeground(Theme.TEXT);
            field.setBackground(Theme.FIELD_BACKGROUND);
            field.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(Theme.BORDER),
                    new EmptyBorder(5, 8, 5, 8)
            ));
        }
        cbFilterRole.setFont(FONT_NORMAL);
        cbQuickRole.setFont(FONT_NORMAL);
        chkActif.setFont(FONT_BOLD);
        chkActif.setBackground(Color.WHITE);
        chkActif.setForeground(Theme.TEXT);
        for (JCheckBox cb : new JCheckBox[]{chkRoleAdmin, chkRoleMedecin, chkRoleSecretaire}) {
            cb.setFont(new Font("Segoe UI", Font.BOLD, 12));
            cb.setBackground(Color.WHITE);
            cb.setForeground(Theme.PRIMARY);
        }

        styleButton(btnRefresh, true);
        styleButton(btnFilter, false);
        styleButton(btnCreate, true);
        styleButton(btnUpdate, false);
        styleButton(btnToggleActif, false);
        styleButton(btnAssignRoles, true);
        styleButton(btnPrevPage, false);
        styleButton(btnNextPage, false);
    }

    private void styleButton(JButton btn, boolean primary) {
        btn.setFont(new Font("Segoe UI", Font.BOLD, 12));
        btn.setFocusPainted(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setOpaque(true);
        if (primary) {
            btn.setBackground(Theme.PRIMARY);
            btn.setForeground(Color.WHITE);
            btn.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(Theme.PRIMARY),
                    new EmptyBorder(7, 13, 7, 13)
            ));
        } else {
            btn.setBackground(Theme.ACCENT_SOFT);
            btn.setForeground(Theme.PRIMARY);
            btn.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(Theme.BORDER),
                    new EmptyBorder(7, 12, 7, 12)
            ));
        }
    }

    private JPanel buildHeader() {
        JPanel header = new JPanel(new BorderLayout(12, 0));
        header.setBackground(Color.WHITE);
        header.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Theme.BORDER),
                new EmptyBorder(14, 18, 14, 18)
        ));

        JPanel titleBox = new JPanel();
        titleBox.setLayout(new BoxLayout(titleBox, BoxLayout.Y_AXIS));
        titleBox.setOpaque(false);

        JLabel title = new JLabel("Gestion des comptes et rôles");
        title.setFont(new Font("Segoe UI", Font.BOLD, 21));
        title.setForeground(Theme.PRIMARY);

        JLabel subtitle = new JLabel("Création des utilisateurs, activation/désactivation et attribution des rôles");
        subtitle.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        subtitle.setForeground(Theme.TEXT_MUTED);
        subtitle.setBorder(new EmptyBorder(3, 0, 0, 0));

        titleBox.add(title);
        titleBox.add(subtitle);

        JPanel rightButtons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        rightButtons.setOpaque(false);
        rightButtons.add(btnRefresh);

        header.add(titleBox, BorderLayout.CENTER);
        header.add(rightButtons, BorderLayout.EAST);
        return header;
    }

    private JPanel buildCenterSplit() {
        JPanel container = new JPanel(new BorderLayout(12, 0));
        container.setOpaque(false);

        // =============== LEFT: TABLE CARD ===============
        JPanel tableCard = new JPanel(new BorderLayout(0, 10));
        tableCard.setBackground(Color.WHITE);
        tableCard.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Theme.BORDER),
                new EmptyBorder(12, 12, 12, 12)
        ));

        // Clean single-row filter bar using GridBagLayout (no clipping/wrapping)
        JPanel filterBar = new JPanel(new GridBagLayout());
        filterBar.setOpaque(false);
        GridBagConstraints fg = new GridBagConstraints();
        fg.insets = new Insets(0, 0, 0, 8);
        fg.anchor = GridBagConstraints.WEST;
        fg.fill = GridBagConstraints.HORIZONTAL;

        fg.gridx = 0; fg.weightx = 0;
        JLabel lblSearch = new JLabel("Recherche :");
        lblSearch.setFont(FONT_BOLD);
        lblSearch.setForeground(Theme.TEXT_MUTED);
        filterBar.add(lblSearch, fg);

        fg.gridx = 1; fg.weightx = 1.0;
        filterBar.add(txtSearch, fg);

        fg.gridx = 2; fg.weightx = 0;
        JLabel lblRole = new JLabel("Rôle :");
        lblRole.setFont(FONT_BOLD);
        lblRole.setForeground(Theme.TEXT_MUTED);
        filterBar.add(lblRole, fg);

        fg.gridx = 3; fg.weightx = 0;
        cbFilterRole.setPreferredSize(new Dimension(115, 32));
        filterBar.add(cbFilterRole, fg);

        fg.gridx = 4; fg.weightx = 0; fg.insets = new Insets(0, 0, 0, 0);
        filterBar.add(btnFilter, fg);

        tableCard.add(filterBar, BorderLayout.NORTH);

        JScrollPane scrollPane = new JScrollPane(usersTable);
        scrollPane.setBorder(BorderFactory.createLineBorder(Theme.BORDER));
        tableCard.add(scrollPane, BorderLayout.CENTER);

        // Two stacked clean rows in SOUTH: Row 1 = actions, Row 2 = pagination (zero overlap!)
        JPanel southStack = new JPanel();
        southStack.setLayout(new BoxLayout(southStack, BoxLayout.Y_AXIS));
        southStack.setOpaque(false);

        JPanel selectionActions = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
        selectionActions.setOpaque(false);
        selectionActions.add(btnToggleActif);
        JLabel lblQuick = new JLabel("Rôle :");
        lblQuick.setFont(FONT_BOLD);
        lblQuick.setForeground(Theme.TEXT_MUTED);
        selectionActions.add(lblQuick);
        cbQuickRole.setPreferredSize(new Dimension(105, 30));
        selectionActions.add(cbQuickRole);
        selectionActions.add(btnAssignRoles);

        JPanel paginationBar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 2));
        paginationBar.setOpaque(false);
        lblPageInfo.setFont(FONT_BOLD);
        lblPageInfo.setForeground(Theme.TEXT_MUTED);
        paginationBar.add(btnPrevPage);
        paginationBar.add(lblPageInfo);
        paginationBar.add(btnNextPage);

        southStack.add(selectionActions);
        southStack.add(paginationBar);
        tableCard.add(southStack, BorderLayout.SOUTH);

        // =============== RIGHT: FORM CARD ===============
        JPanel formWrapper = new JPanel(new BorderLayout());
        formWrapper.setBackground(Color.WHITE);
        formWrapper.setPreferredSize(new Dimension(315, 0));
        formWrapper.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Theme.BORDER),
                new EmptyBorder(14, 14, 14, 14)
        ));

        JPanel formTop = new JPanel(new BorderLayout(0, 8));
        formTop.setOpaque(false);
        JLabel formHeading = new JLabel("Détails du compte");
        formHeading.setFont(new Font("Segoe UI", Font.BOLD, 15));
        formHeading.setForeground(Theme.PRIMARY);
        JPanel accentLine = new JPanel();
        accentLine.setBackground(Theme.ACCENT);
        accentLine.setPreferredSize(new Dimension(100, 3));
        formTop.add(formHeading, BorderLayout.NORTH);
        formTop.add(accentLine, BorderLayout.SOUTH);
        formTop.setBorder(new EmptyBorder(0, 0, 10, 0));

        JPanel formFields = new JPanel();
        formFields.setLayout(new BoxLayout(formFields, BoxLayout.Y_AXIS));
        formFields.setBackground(Color.WHITE);

        addLabeledField(formFields, "ID Cabinet", txtIdCabinet);
        addLabeledField(formFields, "Nom *", txtNom);
        addLabeledField(formFields, "Prénom *", txtPrenom);
        addLabeledField(formFields, "Email *", txtEmail);
        addLabeledField(formFields, "Login *", txtLogin);
        addLabeledField(formFields, "Mot de passe * (min. 8 car.)", txtPassword);

        chkActif.setAlignmentX(LEFT_ALIGNMENT);
        formFields.add(Box.createVerticalStrut(4));
        formFields.add(chkActif);
        formFields.add(Box.createVerticalStrut(8));

        JLabel rolesLbl = new JLabel("Rôles attribués");
        rolesLbl.setFont(FONT_BOLD);
        rolesLbl.setForeground(Theme.TEXT_MUTED);
        rolesLbl.setAlignmentX(LEFT_ALIGNMENT);
        formFields.add(rolesLbl);

        JPanel rolesPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 2));
        rolesPanel.setBackground(Color.WHITE);
        rolesPanel.setAlignmentX(LEFT_ALIGNMENT);
        rolesPanel.add(chkRoleAdmin);
        rolesPanel.add(chkRoleMedecin);
        rolesPanel.add(chkRoleSecretaire);
        formFields.add(rolesPanel);

        JScrollPane formScroll = new JScrollPane(formFields);
        formScroll.setBorder(null);
        formScroll.getViewport().setBackground(Color.WHITE);
        formScroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);

        JPanel formButtons = new JPanel(new GridLayout(1, 2, 8, 0));
        formButtons.setOpaque(false);
        formButtons.setBorder(new EmptyBorder(10, 0, 0, 0));
        formButtons.add(btnCreate);
        formButtons.add(btnUpdate);

        formWrapper.add(formTop, BorderLayout.NORTH);
        formWrapper.add(formScroll, BorderLayout.CENTER);
        formWrapper.add(formButtons, BorderLayout.SOUTH);

        container.add(tableCard, BorderLayout.CENTER);
        container.add(formWrapper, BorderLayout.EAST);
        return container;
    }

    private void addLabeledField(JPanel parent, String labelText, JTextField field) {
        JLabel lbl = new JLabel(labelText);
        lbl.setFont(new Font("Segoe UI", Font.BOLD, 12));
        lbl.setForeground(Theme.TEXT_MUTED);
        lbl.setAlignmentX(LEFT_ALIGNMENT);

        field.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
        field.setPreferredSize(new Dimension(260, 34));
        field.setAlignmentX(LEFT_ALIGNMENT);

        parent.add(lbl);
        parent.add(Box.createVerticalStrut(3));
        parent.add(field);
        parent.add(Box.createVerticalStrut(8));
    }

    private void wireActions() {
        btnRefresh.addActionListener(e -> chargerUtilisateurs());
        btnCreate.addActionListener(e -> creerCompte());
        btnUpdate.addActionListener(e -> modifierCompteSelectionne());
        btnToggleActif.addActionListener(e -> basculerEtatCompte());
        btnAssignRoles.addActionListener(e -> assignerRolesSelectionnes());
        btnFilter.addActionListener(e -> applyFilterAndPagination(0));
        txtSearch.addActionListener(e -> applyFilterAndPagination(0));
        cbFilterRole.addActionListener(e -> applyFilterAndPagination(0));
        btnPrevPage.addActionListener(e -> applyFilterAndPagination(Math.max(0, currentPage - 1)));
        btnNextPage.addActionListener(e -> applyFilterAndPagination(currentPage + 1));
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
                    "Sélectionnez d'abord un compte dans le tableau.",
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
        if (chkRoleAdmin.isSelected()) roles.add(RoleType.ADMIN);
        if (chkRoleMedecin.isSelected()) roles.add(RoleType.MEDECIN);
        if (chkRoleSecretaire.isSelected()) roles.add(RoleType.SECRETAIRE);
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
                    allUsers = get();
                    applyFilterAndPagination(0);
                } catch (Exception ex) {
                    showError("Chargement impossible", unwrapMessage(ex));
                }
            }
        }.execute();
    }

    private void applyFilterAndPagination(int requestedPage) {
        String q = txtSearch.getText().trim().toLowerCase();
        String roleFilter = String.valueOf(cbFilterRole.getSelectedItem());

        List<ManagedUserSummary> filtered = allUsers.stream()
                .filter(u -> q.isEmpty()
                        || (u.nom() != null && u.nom().toLowerCase().contains(q))
                        || (u.prenom() != null && u.prenom().toLowerCase().contains(q))
                        || (u.login() != null && u.login().toLowerCase().contains(q))
                        || (u.email() != null && u.email().toLowerCase().contains(q)))
                .filter(u -> "TOUS".equals(roleFilter)
                        || u.roles().stream().anyMatch(r -> r.name().equals(roleFilter)))
                .toList();

        int totalPages = Math.max(1, (int) Math.ceil((double) filtered.size() / PAGE_SIZE));
        currentPage = Math.max(0, Math.min(requestedPage, totalPages - 1));
        int start = currentPage * PAGE_SIZE;
        int end = Math.min(start + PAGE_SIZE, filtered.size());

        currentUsers = filtered.subList(start, end);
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
        lblPageInfo.setText("Page " + (currentPage + 1) + " / " + totalPages + " (" + filtered.size() + ")");
        btnPrevPage.setEnabled(currentPage > 0);
        btnNextPage.setEnabled(currentPage + 1 < totalPages);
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
                    JOptionPane.showMessageDialog(UserManagerPanel.this,
                            "Compte utilisateur créé avec succès.", "Succès", JOptionPane.INFORMATION_MESSAGE);
                    chargerUtilisateurs();
                } catch (Exception ex) {
                    showError("Création impossible", unwrapMessage(ex));
                }
            }
        }.execute();
    }

    private void modifierCompteSelectionne() {
        ManagedUserSummary selected = getSelectedUser();
        if (selected == null) return;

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
                    JOptionPane.showMessageDialog(UserManagerPanel.this,
                            "Compte modifié avec succès.", "Succès", JOptionPane.INFORMATION_MESSAGE);
                    chargerUtilisateurs();
                } catch (Exception ex) {
                    showError("Modification impossible", unwrapMessage(ex));
                }
            }
        }.execute();
    }

    private void basculerEtatCompte() {
        ManagedUserSummary selected = getSelectedUser();
        if (selected == null) return;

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
        if (selected == null) return;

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
