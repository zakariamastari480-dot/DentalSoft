package ma.dentalPro.ui.security;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.util.List;
import java.util.Objects;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingWorker;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import ma.dentalPro.domain.enums.RoleType;
import ma.dentalPro.domain.users.Role;
import ma.dentalPro.dto.security.authentication.UserPrincipal;
import ma.dentalPro.repository.api.security.RoleRepo;
import ma.dentalPro.ui.view.palette.Theme;

/**
 * Module M13 (Référentiel Privilèges) & Contrôle central des droits (BNF-01, RG-02).
 * Permet de consulter les rôles et privilèges enregistrés en base (roles, privileges, role_privileges)
 * ainsi que la matrice des privilèges de la session connectée.
 */
public class PrivilegesPanel extends JPanel {

    private static final Font FONT_REGULAR = new Font("Segoe UI", Font.PLAIN, 13);
    private static final Font FONT_BOLD = new Font("Segoe UI", Font.BOLD, 13);

    private final RoleRepo roleRepo;
    private final UserPrincipal principal;
    private final boolean canManage;

    private final JComboBox<RoleItem> cbRoles = new JComboBox<>();
    private final JTextField txtNewCode = new JTextField(20);
    private final JButton btnRefresh = new JButton("Actualiser");
    private final JButton btnAddPrivilege = new JButton("Ajouter privilège");
    private final JButton btnRemovePrivilege = new JButton("Retirer sélection");

    private final DefaultTableModel privModel;
    private final JTable privTable;
    private final JLabel lblCount = new JLabel("0 privilège(s)");

    public PrivilegesPanel(RoleRepo roleRepo, UserPrincipal principal) {
        this.roleRepo = Objects.requireNonNull(roleRepo, "roleRepo est obligatoire");
        this.principal = principal;
        this.canManage = (principal != null && principal.role() == RoleType.ADMIN);

        setLayout(new BorderLayout(12, 12));
        setBackground(Theme.BACKGROUND);
        setBorder(new EmptyBorder(14, 16, 12, 16));

        String[] cols = {"Code privilège", "Description métier"};
        privModel = new DefaultTableModel(cols, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        privTable = new JTable(privModel);
        privTable.setRowHeight(30);
        privTable.setFont(FONT_REGULAR);
        privTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        privTable.setSelectionBackground(new Color(224, 242, 248));
        privTable.setSelectionForeground(Theme.TEXT);
        privTable.getTableHeader().setFont(FONT_BOLD);
        privTable.getTableHeader().setBackground(Theme.ACCENT_SOFT);
        privTable.getTableHeader().setForeground(Theme.PRIMARY);
        privTable.getColumnModel().getColumn(0).setPreferredWidth(230);
        privTable.getColumnModel().getColumn(1).setPreferredWidth(440);

        add(buildHeader(), BorderLayout.NORTH);
        add(buildCenter(), BorderLayout.CENTER);

        wireActions();
        chargerRoles();
    }

    private JPanel buildHeader() {
        JPanel card = new JPanel(new BorderLayout(10, 8));
        card.setBackground(Color.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Theme.BORDER),
                new EmptyBorder(14, 18, 14, 18)
        ));

        JPanel titles = new JPanel();
        titles.setLayout(new BoxLayout(titles, BoxLayout.Y_AXIS));
        titles.setOpaque(false);

        JLabel title = new JLabel("Référentiel des Privilèges & Droits d'accès (M13 / BNF-01)");
        title.setFont(new Font("Segoe UI", Font.BOLD, 19));
        title.setForeground(Theme.PRIMARY);

        String roleInfo = principal != null && principal.role() != null
                ? "Session active : " + principal.nom() + " (" + principal.role().name() + ") — Héritage RG-02 : Médecin généralise Secrétaire"
                : "Matrice des privilèges par rôle appliquée côté services (AccessControlService)";
        JLabel sub = new JLabel(roleInfo);
        sub.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        sub.setForeground(Theme.TEXT_MUTED);

        titles.add(title);
        titles.add(sub);

        styleButton(btnRefresh, true);
        card.add(titles, BorderLayout.CENTER);
        card.add(btnRefresh, BorderLayout.EAST);
        return card;
    }

    private JPanel buildCenter() {
        JPanel center = new JPanel(new BorderLayout(12, 12));
        center.setOpaque(false);

        // Top selector card
        JPanel topBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 6));
        topBar.setBackground(Color.WHITE);
        topBar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Theme.BORDER),
                new EmptyBorder(8, 12, 8, 12)
        ));

        JLabel lblRole = new JLabel("Rôle sélectionné :");
        lblRole.setFont(FONT_BOLD);
        lblRole.setForeground(Theme.PRIMARY);
        cbRoles.setFont(FONT_REGULAR);
        cbRoles.setPreferredSize(new Dimension(240, 34));

        lblCount.setFont(new Font("Segoe UI", Font.BOLD, 12));
        lblCount.setForeground(Theme.ACCENT);

        topBar.add(lblRole);
        topBar.add(cbRoles);
        topBar.add(lblCount);

        // Table card
        JPanel tableCard = new JPanel(new BorderLayout(0, 10));
        tableCard.setBackground(Color.WHITE);
        tableCard.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Theme.BORDER),
                new EmptyBorder(12, 14, 12, 14)
        ));
        tableCard.add(new JScrollPane(privTable), BorderLayout.CENTER);

        // Admin edit bar (2 stacked rows so nothing clips on laptop screens)
        JPanel manageWrap = new JPanel();
        manageWrap.setLayout(new BoxLayout(manageWrap, BoxLayout.Y_AXIS));
        manageWrap.setOpaque(false);

        JPanel manageBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 2));
        manageBar.setOpaque(false);
        manageBar.setAlignmentX(LEFT_ALIGNMENT);
        JLabel lblCode = new JLabel("Code privilège :");
        lblCode.setFont(new Font("Segoe UI", Font.BOLD, 12));
        lblCode.setForeground(Theme.TEXT_MUTED);

        txtNewCode.setColumns(14);
        txtNewCode.setFont(FONT_REGULAR);
        txtNewCode.setBackground(Theme.FIELD_BACKGROUND);
        txtNewCode.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Theme.BORDER),
                new EmptyBorder(5, 8, 5, 8)));
        txtNewCode.setToolTipText("Ex: RDV_RAPPEL_MANAGE");

        styleButton(btnAddPrivilege, true);
        styleButton(btnRemovePrivilege, false);
        txtNewCode.setEnabled(canManage);
        btnAddPrivilege.setEnabled(canManage);
        btnRemovePrivilege.setEnabled(canManage);

        manageBar.add(lblCode);
        manageBar.add(txtNewCode);
        manageBar.add(btnAddPrivilege);
        manageBar.add(btnRemovePrivilege);
        manageWrap.add(manageBar);

        if (!canManage) {
            JLabel ro = new JLabel("  Consultation seule — modification réservée à l'Administrateur");
            ro.setFont(new Font("Segoe UI", Font.ITALIC, 11));
            ro.setForeground(Theme.TEXT_MUTED);
            ro.setAlignmentX(LEFT_ALIGNMENT);
            manageWrap.add(ro);
        }
        tableCard.add(manageWrap, BorderLayout.SOUTH);

        // Right summary card wrapped in JScrollPane so it never clips vertically
        JPanel infoCard = new JPanel();
        infoCard.setLayout(new BoxLayout(infoCard, BoxLayout.Y_AXIS));
        infoCard.setBackground(Color.WHITE);
        infoCard.setBorder(new EmptyBorder(12, 12, 12, 12));
        infoCard.add(infoBlock("BNF-01 — Contrôle central",
                "Chaque service métier (RdvService, RappelService, AuthService) vérifie les droits via AccessControlService."));
        infoCard.add(javax.swing.Box.createVerticalStrut(10));
        infoCard.add(infoBlock("RG-02 — Héritage Médecin",
                "Le rôle Médecin hérite automatiquement des droits opérationnels de la Secrétaire et ajoute les Indisponibilités (BF-16)."));
        infoCard.add(javax.swing.Box.createVerticalStrut(10));
        infoCard.add(infoBlock("Sécurité Session (RG-03)",
                "Toute déconnexion ou expiration (30 min) invalide la session et bloque les appels protégés."));

        JScrollPane infoScroll = new JScrollPane(infoCard);
        infoScroll.setPreferredSize(new Dimension(285, 0));
        infoScroll.setBorder(BorderFactory.createLineBorder(Theme.BORDER));
        infoScroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        infoScroll.getViewport().setBackground(Color.WHITE);

        center.add(topBar, BorderLayout.NORTH);
        center.add(tableCard, BorderLayout.CENTER);
        center.add(infoScroll, BorderLayout.EAST);
        return center;
    }

    private JPanel infoBlock(String title, String body) {
        JPanel p = new JPanel(new BorderLayout(0, 4));
        p.setAlignmentX(LEFT_ALIGNMENT);
        p.setMaximumSize(new Dimension(Integer.MAX_VALUE, 130));
        p.setBackground(Theme.FIELD_BACKGROUND);
        p.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Theme.BORDER),
                new EmptyBorder(10, 12, 10, 12)
        ));
        JLabel t = new JLabel(title);
        t.setFont(new Font("Segoe UI", Font.BOLD, 13));
        t.setForeground(Theme.PRIMARY);
        JLabel b = new JLabel("<html>" + body + "</html>");
        b.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        b.setForeground(Theme.TEXT);
        p.add(t, BorderLayout.NORTH);
        p.add(b, BorderLayout.CENTER);
        return p;
    }

    private void wireActions() {
        btnRefresh.addActionListener(e -> chargerRoles());
        cbRoles.addActionListener(e -> chargerPrivilegesSelection());
        btnAddPrivilege.addActionListener(e -> ajouterPrivilege());
        btnRemovePrivilege.addActionListener(e -> retirerPrivilege());
    }

    public void chargerRoles() {
        btnRefresh.setEnabled(false);
        new SwingWorker<List<Role>, Void>() {
            @Override
            protected List<Role> doInBackground() {
                return roleRepo.findAll();
            }

            @Override
            protected void done() {
                btnRefresh.setEnabled(true);
                try {
                    List<Role> roles = get();
                    RoleItem prev = (RoleItem) cbRoles.getSelectedItem();
                    cbRoles.removeAllItems();
                    RoleItem toSelect = null;
                    for (Role r : roles) {
                        RoleItem item = new RoleItem(r);
                        cbRoles.addItem(item);
                        if (prev != null && Objects.equals(prev.role.getId(), r.getId())) {
                            toSelect = item;
                        } else if (toSelect == null && principal != null && principal.role() == r.getType()) {
                            toSelect = item;
                        }
                    }
                    if (toSelect != null) {
                        cbRoles.setSelectedItem(toSelect);
                    }
                    chargerPrivilegesSelection();
                } catch (Exception ex) {
                    Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
                    JOptionPane.showMessageDialog(PrivilegesPanel.this,
                            cause.getMessage(), "Erreur", JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }

    private void chargerPrivilegesSelection() {
        RoleItem selected = (RoleItem) cbRoles.getSelectedItem();
        if (selected == null || selected.role.getId() == null) {
            privModel.setRowCount(0);
            lblCount.setText("0 privilège(s)");
            return;
        }
        Long roleId = selected.role.getId();
        new SwingWorker<List<String[]>, Void>() {
            @Override
            protected List<String[]> doInBackground() {
                List<String> codes = roleRepo.getPrivileges(roleId);
                List<String> labels = roleRepo.getPrivilegeLabels(roleId);
                java.util.ArrayList<String[]> rows = new java.util.ArrayList<>();
                for (int i = 0; i < codes.size(); i++) {
                    String label = i < labels.size() ? labels.get(i) : codes.get(i);
                    rows.add(new String[]{codes.get(i), label});
                }
                return rows;
            }

            @Override
            protected void done() {
                try {
                    List<String[]> rows = get();
                    privModel.setRowCount(0);
                    for (String[] row : rows) {
                        privModel.addRow(row);
                    }
                    lblCount.setText(rows.size() + " privilège(s) actifs");
                } catch (Exception ex) {
                    Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
                    JOptionPane.showMessageDialog(PrivilegesPanel.this,
                            cause.getMessage(), "Erreur", JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }

    private void ajouterPrivilege() {
        RoleItem selected = (RoleItem) cbRoles.getSelectedItem();
        String code = txtNewCode.getText().trim().toUpperCase();
        if (selected == null || code.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Saisissez un code privilège (ex: RDV_RAPPEL_MANAGE).",
                    "Validation", JOptionPane.WARNING_MESSAGE);
            return;
        }
        btnAddPrivilege.setEnabled(false);
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() {
                roleRepo.addPrivilege(selected.role.getId(), code);
                return null;
            }

            @Override
            protected void done() {
                btnAddPrivilege.setEnabled(canManage);
                try {
                    get();
                    txtNewCode.setText("");
                    chargerPrivilegesSelection();
                } catch (Exception ex) {
                    Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
                    JOptionPane.showMessageDialog(PrivilegesPanel.this,
                            cause.getMessage(), "Erreur", JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }

    private void retirerPrivilege() {
        RoleItem selected = (RoleItem) cbRoles.getSelectedItem();
        int row = privTable.getSelectedRow();
        if (selected == null || row == -1) {
            JOptionPane.showMessageDialog(this, "Sélectionnez un privilège dans la table.",
                    "Sélection requise", JOptionPane.WARNING_MESSAGE);
            return;
        }
        String code = privModel.getValueAt(row, 0).toString();
        btnRemovePrivilege.setEnabled(false);
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() {
                roleRepo.removePrivilege(selected.role.getId(), code);
                return null;
            }

            @Override
            protected void done() {
                btnRemovePrivilege.setEnabled(canManage);
                try {
                    get();
                    chargerPrivilegesSelection();
                } catch (Exception ex) {
                    Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
                    JOptionPane.showMessageDialog(PrivilegesPanel.this,
                            cause.getMessage(), "Erreur", JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }

    private static void styleButton(JButton btn, boolean primary) {
        btn.setFont(new Font("Segoe UI", Font.BOLD, 12));
        btn.setFocusPainted(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setOpaque(true);
        if (primary) {
            btn.setBackground(Theme.PRIMARY);
            btn.setForeground(Color.WHITE);
        } else {
            btn.setBackground(Theme.ACCENT_SOFT);
            btn.setForeground(Theme.PRIMARY);
        }
        btn.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(primary ? Theme.PRIMARY : Theme.BORDER),
                new EmptyBorder(7, 12, 7, 12)
        ));
    }

    private record RoleItem(Role role) {
        @Override
        public String toString() {
            return role.getLibelle() + " (" + role.getType() + ")";
        }
    }
}
