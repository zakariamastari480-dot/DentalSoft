package ma.dentalPro.ui.modules.users;

import java.awt.*;
import java.util.ArrayList;
import java.util.List;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import ma.dentalPro.config.ApplicationContext;
import ma.dentalPro.dto.security.authentication.UserPrincipal;
import ma.dentalPro.service.security.authentication.api.AuthService;
import ma.dentalPro.service.security.users.UserManagementService;
import ma.dentalPro.service.security.users.UserManagementService.Compte;
import ma.dentalPro.ui.modules.authentication.controller.api.LoginController;
import ma.dentalPro.ui.modules.authentication.view.CurrentUserProfilePanel;
import ma.dentalPro.ui.view.palette.Theme;
import ma.dentalPro.ui.view.palette.alert.Alert;
import ma.dentalPro.ui.view.palette.layout.AppHeader;

/** Espace de l'administrateur : gestion des comptes utilisateurs. */
public final class UserManagementFrame extends JFrame {

    private final UserManagementService service =
            ApplicationContext.getInstance().getBean(UserManagementService.class);
    private final AuthService authService =
            ApplicationContext.getInstance().getBean(AuthService.class);
    private final CardLayout cards = new CardLayout();
    private final JPanel content = new JPanel(cards);
    private final DefaultTableModel model = new DefaultTableModel(
            new String[]{"Nom", "Prénom", "Login", "Email", "Rôle", "État"}, 0) {
        @Override public boolean isCellEditable(int row, int column) { return false; }
    };
    private final JTable table = new JTable(model);
    private static final int PAR_PAGE = 10;

    private final List<Compte> tous = new ArrayList<>();
    /** Comptes de la page affichée. */
    private final List<Compte> comptes = new ArrayList<>();
    private final JTextField recherche = new JTextField(20);
    private final JComboBox<Object> filtreRole = new JComboBox<>(new Object[]{"Tous les rôles",
            ma.dentalPro.domain.enums.RoleType.ADMIN, ma.dentalPro.domain.enums.RoleType.MEDECIN,
            ma.dentalPro.domain.enums.RoleType.SECRETAIRE});
    private final JComboBox<String> filtreEtat =
            new JComboBox<>(new String[]{"Tous les états", "Actif", "Désactivé"});
    private final JLabel info = new JLabel();
    private final JButton precedent = new JButton("Précédent");
    private final JButton suivant = new JButton("Suivant");
    private int page;

    public UserManagementFrame(UserPrincipal principal) {
        super("DentalPro — Gestion des comptes");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(1100, 700);
        setLocationRelativeTo(null);

        table.setRowHeight(30);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);

        var actions = new JPanel(new FlowLayout(FlowLayout.LEFT, Theme.SPACE_SM, Theme.SPACE_SM));
        actions.setBackground(Theme.SURFACE);
        button(actions, "Nouveau compte", Theme.Symbol.ADD, () -> form(UserFormDialog.Mode.CREATION, null));
        button(actions, "Modifier", Theme.Symbol.EDIT, () -> onSelected(
                c -> form(UserFormDialog.Mode.MODIFICATION, c)));
        button(actions, "Activer / Désactiver", Theme.Symbol.SAVE, () -> onSelected(this::toggle));
        button(actions, "Attribuer un rôle", Theme.Symbol.PROFILE, () -> onSelected(
                c -> form(UserFormDialog.Mode.ROLE, c)));
        button(actions, "Retirer le rôle", Theme.Symbol.CANCEL_ACTION, () -> onSelected(this::removeRole));
        button(actions, "Actualiser", Theme.Symbol.REFRESH, this::refresh);

        var accounts = new JPanel(new BorderLayout());
        var filtres = new JPanel(new FlowLayout(FlowLayout.LEFT, Theme.SPACE_SM, Theme.SPACE_XS));
        filtres.add(new JLabel("Rechercher (nom, login, email)"));
        filtres.add(recherche);
        filtres.add(filtreRole);
        filtres.add(filtreEtat);
        recherche.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            @Override public void insertUpdate(javax.swing.event.DocumentEvent e) { filtrer(); }
            @Override public void removeUpdate(javax.swing.event.DocumentEvent e) { filtrer(); }
            @Override public void changedUpdate(javax.swing.event.DocumentEvent e) { filtrer(); }
        });
        filtreRole.addActionListener(e -> filtrer());
        filtreEtat.addActionListener(e -> filtrer());

        var general = new JPanel(new FlowLayout(FlowLayout.RIGHT, Theme.SPACE_SM, Theme.SPACE_XS));
        button(general, "Paramètres du cabinet", Theme.Symbol.EDIT,
                () -> ma.dentalPro.ui.modules.cabinet.CabinetDialog.open(this));

        var haut = new JPanel(new GridLayout(0, 1));
        haut.add(general);
        haut.add(actions);
        haut.add(filtres);
        accounts.add(haut, BorderLayout.NORTH);

        var pagination = new JPanel(new FlowLayout(FlowLayout.CENTER));
        precedent.addActionListener(e -> { page--; afficher(); });
        suivant.addActionListener(e -> { page++; afficher(); });
        pagination.add(precedent);
        pagination.add(info);
        pagination.add(suivant);
        accounts.add(pagination, BorderLayout.SOUTH);
        accounts.add(new JScrollPane(table), BorderLayout.CENTER);
        content.add(accounts, "COMPTES");

        var timer = new javax.swing.Timer(30 * 60_000, null);
        timer.setRepeats(false);
        timer.addActionListener(e -> {
            Alert.warning(this, "Votre session a expiré. Veuillez vous reconnecter.");
            close(timer);
        });
        timer.start();

        add(new AppHeader(principal, command -> {
            if ("LOGOUT".equals(command)) {
                if (Alert.confirm(this, "Voulez-vous fermer votre session ?")) close(timer);
            } else {
                showProfile();
            }
        }), BorderLayout.NORTH);
        add(content, BorderLayout.CENTER);
        refresh();
    }

    private void showProfile() {
        var page = new JPanel(new BorderLayout());
        var back = Theme.actionButton("Retour aux comptes", Theme.Symbol.BACK, false);
        back.addActionListener(e -> {
            cards.show(content, "COMPTES");
            content.remove(page);
            refresh();
        });
        page.add(back, BorderLayout.NORTH);
        page.add(new CurrentUserProfilePanel(authService, () -> { }), BorderLayout.CENTER);
        content.add(page, "PROFIL");
        cards.show(content, "PROFIL");
    }

    private void close(javax.swing.Timer timer) {
        timer.stop();
        authService.logout();
        dispose();
        ApplicationContext.getInstance().getBean(LoginController.class).showLoginView();
    }

    private void refresh() {
        run(() -> {
            var liste = new ArrayList<>(service.findAll());
            // ordre déterministe : l'identifiant départage les homonymes
            liste.sort(java.util.Comparator
                    .comparing((Compte c) -> texte(c.nom()))
                    .thenComparing(c -> texte(c.prenom()))
                    .thenComparing(Compte::id));
            tous.clear();
            tous.addAll(liste);
            afficher();
        });
    }

    private void filtrer() {
        page = 0;
        afficher();
    }

    private void afficher() {
        var mot = texte(recherche.getText().trim());
        var resultats = tous.stream()
                .filter(c -> texte(c.nom() + " " + c.prenom() + " " + c.nom() + " "
                        + c.login() + " " + c.email()).contains(mot))
                .filter(c -> filtreRole.getSelectedIndex() == 0
                        || c.role() == filtreRole.getSelectedItem())
                .filter(c -> filtreEtat.getSelectedIndex() == 0
                        || c.actif() == (filtreEtat.getSelectedIndex() == 1))
                .toList();
        int pages = Math.max(1, (resultats.size() + PAR_PAGE - 1) / PAR_PAGE);
        page = Math.max(0, Math.min(page, pages - 1));
        comptes.clear();
        comptes.addAll(resultats.subList(page * PAR_PAGE,
                Math.min(resultats.size(), (page + 1) * PAR_PAGE)));
        model.setRowCount(0);
        comptes.forEach(c -> model.addRow(new Object[]{c.nom(), c.prenom(), c.login(), c.email(),
                c.role() == null ? "Aucun" : c.role(), c.actif() ? "Actif" : "Désactivé"}));
        info.setText("Page " + (page + 1) + " / " + pages + "  (" + resultats.size() + " comptes)");
        precedent.setEnabled(page > 0);
        suivant.setEnabled(page < pages - 1);
    }

    private String texte(String valeur) {
        return valeur == null ? "" : valeur.toLowerCase(java.util.Locale.ROOT);
    }

    private void form(UserFormDialog.Mode mode, Compte compte) {
        new UserFormDialog(this, mode, compte, saisie -> {
            switch (mode) {
                case CREATION -> service.create(saisie);
                case MODIFICATION -> service.update(compte.id(), saisie);
                case ROLE -> service.assignRole(compte.id(), saisie);
            }
        }).setVisible(true);
        refresh();
    }

    private void toggle(Compte c) {
        var verbe = c.actif() ? "Désactiver" : "Activer";
        if (!Alert.confirm(this, verbe + " le compte « " + c.login() + " » ?")) return;
        run(() -> service.setActive(c.id(), !c.actif()));
        refresh();
    }

    private void removeRole(Compte c) {
        if (!Alert.confirm(this, "Retirer le rôle de « " + c.login()
                + " » ? Ce compte ne pourra plus se connecter.")) return;
        run(() -> service.removeRole(c.id()));
        refresh();
    }

    private void onSelected(java.util.function.Consumer<Compte> action) {
        int row = table.getSelectedRow();
        if (row < 0) {
            Alert.warning(this, "Sélectionnez d'abord un compte.");
            return;
        }
        action.accept(comptes.get(table.convertRowIndexToModel(row)));
    }

    private void run(Runnable action) {
        try {
            action.run();
        } catch (RuntimeException exception) {
            Alert.error(this, exception.getMessage());
        }
    }

    private void button(JPanel panel, String text, Theme.Symbol symbol, Runnable action) {
        var button = Theme.actionButton(text, symbol, false);
        button.addActionListener(e -> action.run());
        panel.add(button);
    }
}