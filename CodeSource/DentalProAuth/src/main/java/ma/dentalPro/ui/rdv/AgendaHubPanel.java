package ma.dentalPro.ui.rdv;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.FlowLayout;
import java.awt.Font;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.function.Supplier;
import javafx.application.Platform;
import javafx.embed.swing.JFXPanel;
import javafx.scene.Scene;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.border.EmptyBorder;
import ma.dentalPro.dto.security.authentication.UserPrincipal;
import ma.dentalPro.service.api.rdv.RappelService;
import ma.dentalPro.service.api.rdv.RdvService;
import ma.dentalPro.ui.view.palette.Theme;

/**
 * Espace unifié Agenda & Flux Patients (navigation interne par onglets).
 * Regroupe à l'intérieur d'un seul module de la sidebar :
 *  - M3 : Agenda RDV (CalendarFX)
 *  - M4 : Agenda Médecin (Indisponibilités multi-jours & CA-16)
 *  - M5 : Salle d'attente (2 colonnes : RDV du jour -> Enregistrer l'arrivée -> Salle d'attente)
 *  - M15 : Notifications & Rappels (ECRAN / EMAIL / SMS simulé)
 */
public class AgendaHubPanel extends JPanel {

    public static final String TAB_AGENDA = "TAB_AGENDA";
    public static final String TAB_INDISPO = "TAB_INDISPO";
    public static final String TAB_SALLE_ATTENTE = "TAB_SALLE_ATTENTE";
    public static final String TAB_NOTIFICATIONS = "TAB_NOTIFICATIONS";

    private final RdvService rdvService;
    private final RappelService rappelService;
    private final Supplier<UserPrincipal> principalSupplier;
    private final Runnable onNotificationsChanged;

    private final CardLayout cardLayout = new CardLayout();
    private final JPanel tabContent = new JPanel(cardLayout);
    private final Map<String, JButton> tabButtons = new LinkedHashMap<>();

    private CalendarFxAgendaView agendaFxView;
    private IndisponibilitePanel indispoPanel;
    private FileAttentePanel salleAttentePanel;
    private RappelPanel rappelPanel;
    private String activeTab = TAB_AGENDA;

    public AgendaHubPanel(
            RdvService rdvService,
            RappelService rappelService,
            Supplier<UserPrincipal> principalSupplier,
            Runnable onNotificationsChanged
    ) {
        this.rdvService = Objects.requireNonNull(rdvService, "rdvService est obligatoire");
        this.rappelService = rappelService;
        this.principalSupplier = Objects.requireNonNull(principalSupplier, "principalSupplier est obligatoire");
        this.onNotificationsChanged = onNotificationsChanged;

        setLayout(new BorderLayout(0, 0));
        setBackground(Theme.BACKGROUND);

        add(buildInternalTabBar(), BorderLayout.NORTH);

        tabContent.setBackground(Theme.BACKGROUND);
        initTabs();
        add(tabContent, BorderLayout.CENTER);

        selectTab(TAB_AGENDA);
    }

    private JPanel buildInternalTabBar() {
        JPanel bar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 8));
        bar.setBackground(Color.WHITE);
        bar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.BORDER),
                new EmptyBorder(4, 14, 4, 14)
        ));

        addTabButton(bar, TAB_AGENDA, "Agenda RDV", Theme.Symbol.APPOINTMENT);
        addTabButton(bar, TAB_INDISPO, "Agenda Médecin", Theme.Symbol.CALENDAR);
        addTabButton(bar, TAB_SALLE_ATTENTE, "Salle d'attente", Theme.Symbol.CLOCK);
        if (rappelService != null) {
            addTabButton(bar, TAB_NOTIFICATIONS, "Notifications & Rappels", Theme.Symbol.EMAIL);
        }
        return bar;
    }

    private void addTabButton(JPanel bar, String tabId, String label, Theme.Symbol icon) {
        JButton btn = new JButton(label, Theme.symbol(icon, 16, Theme.PRIMARY));
        btn.setFont(new Font("Segoe UI", Font.BOLD, 13));
        btn.setFocusPainted(false);
        btn.setOpaque(true);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setIconTextGap(8);
        btn.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Theme.BORDER),
                new EmptyBorder(8, 14, 8, 14)
        ));
        btn.addActionListener(e -> selectTab(tabId));
        tabButtons.put(tabId, btn);
        bar.add(btn);
    }

    private void initTabs() {
        UserPrincipal principal = principalSupplier.get();

        // Tab 1 : M3 Agenda RDV (CalendarFX)
        JPanel fxContainer = new JPanel(new BorderLayout());
        fxContainer.setBackground(Theme.BACKGROUND);
        JFXPanel jfxPanel = new JFXPanel();
        Platform.setImplicitExit(false);
        Platform.runLater(() -> {
            agendaFxView = new CalendarFxAgendaView(rdvService, principal);
            jfxPanel.setScene(new Scene(agendaFxView));
        });
        fxContainer.add(jfxPanel, BorderLayout.CENTER);
        tabContent.add(fxContainer, TAB_AGENDA);

        // Tab 2 : M4 Agenda Médecin (Indisponibilités)
        indispoPanel = new IndisponibilitePanel(rdvService, principal, this::refreshCalendarFx);
        tabContent.add(indispoPanel, TAB_INDISPO);

        // Tab 3 : M5 Salle d'attente (2 colonnes : RDV du jour -> Salle d'attente)
        salleAttentePanel = new FileAttentePanel(rdvService, principal, this::refreshCalendarFx);
        tabContent.add(salleAttentePanel, TAB_SALLE_ATTENTE);

        // Tab 4 : M15 Notifications & Rappels
        if (rappelService != null) {
            rappelPanel = new RappelPanel(rappelService, principalSupplier, onNotificationsChanged);
            tabContent.add(rappelPanel, TAB_NOTIFICATIONS);
        }
    }

    public void selectTab(String tabId) {
        if (!tabButtons.containsKey(tabId)) {
            tabId = TAB_AGENDA;
        }
        activeTab = tabId;
        cardLayout.show(tabContent, tabId);
        updateTabStyles();
        refreshCurrentTab();
    }

    public void refreshCurrentTab() {
        switch (activeTab) {
            case TAB_AGENDA -> refreshCalendarFx();
            case TAB_INDISPO -> {
                if (indispoPanel != null) indispoPanel.chargerIndisponibilites();
            }
            case TAB_SALLE_ATTENTE -> {
                if (salleAttentePanel != null) salleAttentePanel.chargerTout();
            }
            case TAB_NOTIFICATIONS -> {
                if (rappelPanel != null) rappelPanel.chargerRappels();
                if (onNotificationsChanged != null) onNotificationsChanged.run();
            }
            default -> refreshCalendarFx();
        }
    }

    private void refreshCalendarFx() {
        if (agendaFxView != null) {
            Platform.runLater(agendaFxView::rafraichirTout);
        }
    }

    private void updateTabStyles() {
        tabButtons.forEach((id, btn) -> {
            boolean active = id.equals(activeTab);
            if (active) {
                btn.setBackground(Theme.PRIMARY);
                btn.setForeground(Color.WHITE);
                btn.setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createLineBorder(Theme.PRIMARY),
                        new EmptyBorder(8, 14, 8, 14)));
                btn.setIcon(Theme.symbol(iconFor(id), 16, Color.WHITE));
            } else {
                btn.setBackground(Theme.FIELD_BACKGROUND);
                btn.setForeground(Theme.PRIMARY);
                btn.setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createLineBorder(Theme.BORDER),
                        new EmptyBorder(8, 14, 8, 14)));
                btn.setIcon(Theme.symbol(iconFor(id), 16, Theme.PRIMARY));
            }
        });
    }

    private Theme.Symbol iconFor(String tabId) {
        return switch (tabId) {
            case TAB_INDISPO -> Theme.Symbol.CALENDAR;
            case TAB_SALLE_ATTENTE -> Theme.Symbol.CLOCK;
            case TAB_NOTIFICATIONS -> Theme.Symbol.EMAIL;
            default -> Theme.Symbol.APPOINTMENT;
        };
    }
}
