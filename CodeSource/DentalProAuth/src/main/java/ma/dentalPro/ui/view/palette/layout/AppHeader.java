package ma.dentalPro.ui.view.palette.layout;

import java.awt.*;
import java.util.function.Consumer;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import ma.dentalPro.dto.security.authentication.UserPrincipal;
import ma.dentalPro.ui.view.palette.Theme;

/** En-tête commun affichant l'identité visuelle, les notifications et la session active. */
public final class AppHeader extends JPanel {

    private final JButton notificationButton;

    public AppHeader(UserPrincipal principal) {
        this(principal, null);
    }

    public AppHeader(UserPrincipal principal, Consumer<String> menuAction) {
        this(principal, menuAction, true, true);
    }

    public AppHeader(UserPrincipal principal, Consumer<String> menuAction,
                     boolean showRole, boolean showEmail) {
        super(new BorderLayout());
        setBackground(Theme.SURFACE);
        setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.BORDER),
                BorderFactory.createEmptyBorder(10, Theme.SPACE_MD, 10, Theme.SPACE_LG)));

        var brand = new JPanel(new FlowLayout(FlowLayout.LEFT, Theme.SPACE_SM, 0));
        brand.setOpaque(false);
        var logo = new JLabel(Theme.logo(48));
        var names = new JPanel(new GridLayout(0, 1));
        names.setOpaque(false);
        var title = new JLabel("DentalPro");
        title.setFont(Theme.font(Font.BOLD, 23));
        title.setForeground(Theme.PRIMARY);
        var subtitle = new JLabel("Cabinet dentaire • Espace de gestion");
        subtitle.setFont(Theme.font(Font.PLAIN, 12));
        subtitle.setForeground(Theme.TEXT_MUTED);
        names.add(title);
        names.add(subtitle);
        brand.add(logo);
        brand.add(names);

        var user = new JPanel(new FlowLayout(FlowLayout.RIGHT, Theme.SPACE_SM, 0));
        user.setOpaque(false);

        // Bouton Notifications & Rappels directement dans l'en-tête (hors sidebar)
        notificationButton = new JButton("Notifications", Theme.symbol(Theme.Symbol.EMAIL, 17, Theme.PRIMARY));
        notificationButton.setFont(Theme.font(Font.BOLD, 12));
        notificationButton.setForeground(Theme.PRIMARY);
        notificationButton.setBackground(Theme.ACCENT_SOFT);
        notificationButton.setOpaque(true);
        notificationButton.setFocusPainted(false);
        notificationButton.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        notificationButton.setToolTipText("Consulter les notifications et rappels de rendez-vous");
        notificationButton.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Theme.BORDER),
                new EmptyBorder(7, 12, 7, 12)));
        if (menuAction != null) {
            notificationButton.addActionListener(e -> menuAction.accept("NOTIFICATIONS_POPUP"));
            user.add(notificationButton);
        }

        var identity = new JPanel(new GridLayout(0, 1));
        identity.setOpaque(false);
        var fullName = new JLabel(principal.nom(), JLabel.RIGHT);
        fullName.setFont(Theme.font(Font.BOLD, 15));
        fullName.setForeground(Theme.TEXT);
        var details = new java.util.ArrayList<String>();
        if (showRole) details.add(roleLabel(principal));
        if (showEmail) details.add(safe(principal.email()));
        var role = new JLabel(String.join(" • ", details), JLabel.RIGHT);
        role.setFont(Theme.font(Font.PLAIN, 12));
        role.setForeground(Theme.TEXT_MUTED);
        identity.add(fullName);
        if (!details.isEmpty()) identity.add(role);

        var avatar = new JButton(Theme.avatar(principal.role(), principal.sexe(), 54));
        avatar.setToolTipText("Ouvrir le menu du compte");
        avatar.setBorder(BorderFactory.createEmptyBorder());
        avatar.setContentAreaFilled(false);
        avatar.setFocusPainted(false);
        avatar.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        user.add(identity);
        user.add(avatar);

        if (menuAction != null) {
            var popup = accountMenu(menuAction);
            avatar.addActionListener(event -> popup.show(avatar, 0, avatar.getHeight()));
        }
        add(brand, BorderLayout.WEST);
        add(user, BorderLayout.EAST);
    }

    public void updateNotificationCount(int pendingCount) {
        if (pendingCount > 0) {
            notificationButton.setText("Notifications (" + pendingCount + ")");
            notificationButton.setBackground(new Color(255, 241, 224));
            notificationButton.setForeground(new Color(168, 86, 12));
            notificationButton.setIcon(Theme.symbol(Theme.Symbol.EMERGENCY, 17, new Color(186, 98, 12)));
        } else {
            notificationButton.setText("Notifications");
            notificationButton.setBackground(Theme.ACCENT_SOFT);
            notificationButton.setForeground(Theme.PRIMARY);
            notificationButton.setIcon(Theme.symbol(Theme.Symbol.EMAIL, 17, Theme.PRIMARY));
        }
    }

    private JPopupMenu accountMenu(Consumer<String> action) {
        var popup = new JPopupMenu();
        popup.setBorder(BorderFactory.createLineBorder(Theme.BORDER));
        popup.setBackground(Theme.SURFACE);
        addMenuItem(popup, "Mon profil", Theme.Symbol.PROFILE, "PROFILE", action);
        addMenuItem(popup, "Privilèges & Droits (M13)", Theme.Symbol.INSURANCE, "PRIVILEGES", action);
        popup.addSeparator();
        addMenuItem(popup, "Déconnexion", Theme.Symbol.LOGOUT, "LOGOUT", action);
        return popup;
    }

    private void addMenuItem(JPopupMenu popup, String text, Theme.Symbol symbol, String command,
                             Consumer<String> action) {
        var item = new JMenuItem(text, Theme.symbol(symbol, 18, Theme.PRIMARY));
        item.setFont(Theme.font(Font.BOLD, 14));
        item.setForeground(Theme.TEXT);
        item.setBackground(Theme.SURFACE);
        item.setIconTextGap(Theme.SPACE_SM);
        item.setBorder(BorderFactory.createEmptyBorder(10, 14, 10, 28));
        item.addActionListener(event -> action.accept(command));
        popup.add(item);
    }

    private String roleLabel(UserPrincipal principal) {
        if (principal.role() == null) return "Utilisateur";
        return switch (principal.role()) {
            case MEDECIN -> "Médecin";
            case SECRETAIRE -> "Secrétaire";
            case ADMIN -> "Administrateur";
        };
    }

    private String safe(String value) { return value == null ? "Email non renseigné" : value; }
}
