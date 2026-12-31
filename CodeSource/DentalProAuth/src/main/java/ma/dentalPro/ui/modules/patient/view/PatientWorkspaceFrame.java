package ma.dentalPro.ui.modules.patient.view;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.prefs.Preferences;
import javax.imageio.ImageIO;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.filechooser.FileNameExtensionFilter;
import javafx.application.Platform;
import javafx.embed.swing.JFXPanel;
import javafx.scene.Scene;
import ma.dentalPro.config.ApplicationContext;
import ma.dentalPro.domain.cabinet.Cabinet;
import ma.dentalPro.domain.enums.RoleType;
import ma.dentalPro.dto.patient.response.AntecedentDto;
import ma.dentalPro.dto.patient.response.PatientPageDto;
import ma.dentalPro.dto.security.authentication.UserPrincipal;
import ma.dentalPro.domain.rdv.Rappel;
import ma.dentalPro.repository.api.security.RoleRepo;
import ma.dentalPro.service.api.cabinet.CabinetService;
import ma.dentalPro.service.api.rdv.RappelService;
import ma.dentalPro.service.api.rdv.RdvService;
import ma.dentalPro.service.api.security.UserManagerService;
import ma.dentalPro.service.security.authentication.api.AuthService;
import ma.dentalPro.service.security.authorization.api.AccessControlService;
import ma.dentalPro.ui.modules.authentication.controller.api.LoginController;
import ma.dentalPro.ui.modules.authentication.view.CurrentUserProfilePanel;
import ma.dentalPro.ui.modules.patient.controller.api.PatientController;
import ma.dentalPro.ui.rdv.AgendaHubPanel;
import ma.dentalPro.ui.rdv.CalendarFxAgendaView;
import ma.dentalPro.ui.rdv.FileAttentePanel;
import ma.dentalPro.ui.rdv.RappelPanel;
import ma.dentalPro.ui.security.PrivilegesPanel;
import ma.dentalPro.ui.security.UserManagerPanel;
import ma.dentalPro.ui.view.palette.Theme;
import ma.dentalPro.ui.view.palette.alert.Alert;
import ma.dentalPro.ui.view.palette.layout.AppFooter;
import ma.dentalPro.ui.view.palette.layout.AppHeader;
import ma.dentalPro.ui.view.palette.layout.AppSidebar;
import ma.dentalPro.ui.view.palette.layout.ContextSidebar;

/**
 * Shell plein écran de DentalPro. Le header, les barres latérales et le footer
 * restent fixes tandis que la page métier centrale est remplacée.
 */
public class PatientWorkspaceFrame extends JFrame implements PatientsView.Actions {
    private static final String PATIENTS = "PATIENTS";
    private static final String AGENDA = "AGENDA";
    private static final String FILE_ATTENTE = "FILE_ATTENTE";
    private static final String RAPPELS = "RAPPELS";
    private static final String PRIVILEGES = "PRIVILEGES";
    private static final String USERS = "USERS";
    private static final String CABINET = "CABINET";

    private final PatientController controller;
    private final UserPrincipal principal;
    private final AuthService authService;
    private final AccessControlService accessControlService;
    private final CardLayout cards = new CardLayout();
    private final JPanel content = new JPanel(cards);
    private final ContextSidebar contextSidebar = new ContextSidebar();
    private PatientsView patientsView;
    private final AppHeader header;
    private final AppSidebar sidebar;
    private final javax.swing.Timer sessionTimer;

    private AgendaHubPanel agendaHubPanel;
    private PrivilegesPanel privilegesPanel;
    private JPanel agendaPanel;
    private CalendarFxAgendaView agendaFxView;
    private FileAttentePanel fileAttentePanel;
    private RappelPanel rappelPanel;
    private UserManagerPanel userManagerPanel;
    private JPanel cabinetPanel;
    private final Cabinet currentCabinet = new Cabinet(1L, "Cabinet Dentaire DentalPro", "Rabat");

    public PatientWorkspaceFrame(PatientController controller, UserPrincipal principal) {
        this.controller = controller;
        this.principal = principal;
        this.authService = ApplicationContext.getInstance().getBean(AuthService.class);
        this.accessControlService = ApplicationContext.getInstance().getBean(AccessControlService.class);
        setTitle("DentalPro — Espace de gestion");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(1120, 700));
        setExtendedState(JFrame.MAXIMIZED_BOTH);

        patientsView = new PatientsView(principal, this);
        content.setBackground(Theme.BACKGROUND);
        content.add(patientsView, PATIENTS);
        var shell = new JPanel(new BorderLayout());
        shell.setBackground(Theme.BACKGROUND);
        header = new AppHeader(principal, this::handleUserMenu);
        shell.add(header, BorderLayout.NORTH);
        sidebar = new AppSidebar(principal != null ? principal.role() : null, this::navigateMain);
        shell.add(sidebar, BorderLayout.WEST);
        shell.add(content, BorderLayout.CENTER);
        shell.add(contextSidebar, BorderLayout.EAST);
        shell.add(new AppFooter(), BorderLayout.SOUTH);
        setContentPane(shell);
        configurePatientContext();
        refreshNotificationBadge();
        sessionTimer = new javax.swing.Timer(30 * 60_000, event -> expireSession());
        sessionTimer.setRepeats(false);
        sessionTimer.start();
    }

    @Override public PatientPageDto loadPage(int page, String search) {
        return controller.loadPage(page, search);
    }

    @Override public PatientPageDto loadPage(int page, String search,
                                             ma.dentalPro.dto.patient.request.PatientSortField sortField,
                                             ma.dentalPro.dto.patient.request.SortDirection direction,
                                             ma.dentalPro.dto.patient.request.PatientGroupField groupField) {
        return controller.loadPage(page, search, sortField, direction, groupField);
    }

    @Override public void addPatient() {
        try {
            var doctorId = principal.role() == RoleType.MEDECIN ? principal.id() : null;
            var form = PatientFormPanel.create(
                    doctorId,
                    controller.getAntecedentsDisponibles(),
                    request -> {
                        var created = controller.save(request);
                        notifyPatientChange("Création", created.nomComplet());
                        patientsView.refresh();
                        showPatients();
                    },
                    controller::saveAntecedent,
                    this::showPatients);
            showPage("PATIENT_FORM", form);
            sidebar.select(PATIENTS);
            configureBackContext();
        } catch (RuntimeException exception) {
            Alert.error(this, errorMessage(exception,
                    "Impossible d’ouvrir le formulaire d’ajout du patient."));
        }
    }

    @Override public void editPatient(long patientId) {
        var form = PatientFormPanel.edit(
                controller.findById(patientId),
                controller.getAntecedentsDisponibles(),
                request -> {
                    var updated = controller.update(request);
                    notifyPatientChange("Modification", updated.nomComplet());
                    patientsView.refresh();
                    showPatients();
                },
                controller::saveAntecedent,
                this::showPatients);
        showPage("PATIENT_FORM", form);
        sidebar.select(PATIENTS);
        configureBackContext();
    }

    @Override public void deletePatient(long patientId) {
        if (Alert.confirm(this, "Supprimer définitivement ce patient et son dossier ?")) {
            var patient = controller.findById(patientId);
            controller.delete(patientId);
            notifyPatientChange("Suppression", patient.nomComplet());
            patientsView.refresh();
        }
    }

    private void notifyPatientChange(String action, String patientName) {
        Alert.info(this, action + " enregistrée pour le patient « " + patientName + " ».");
    }

    @Override public void showDetails(long patientId) {
        showPage("DETAILS", new PatientDetailsPanel(controller.findById(patientId),
                this::showPatients, () -> showMedicalRecord(patientId), () -> editPatient(patientId)));
        configureBackContext();
    }

    @Override public void showMedicalRecord(long patientId) {
        var patient = controller.findById(patientId);
        var patientRdvs = controller.getRendezVousByPatient(patientId);
        showPage("RECORD", new MedicalRecordPanel(
                patient,
                patientRdvs,
                this::showPatients,
                () -> editMedicalRecord(patientId)));
        configureBackContext();
    }

    private void editMedicalRecord(long patientId) {
        var dossier = controller.getDossierMedical(patientId);
        DossierMedicalFormDialog.show(this, dossier, request -> {
            controller.updateDossierMedical(request);
            showMedicalRecord(patientId);
        });
    }

    private void navigateMain(String page) {
        switch (page) {
            case PATIENTS -> showPatients();
            case AGENDA -> showAgendaTab(AgendaHubPanel.TAB_AGENDA);
            case FILE_ATTENTE -> showAgendaTab(AgendaHubPanel.TAB_SALLE_ATTENTE);
            case RAPPELS -> showAgendaTab(AgendaHubPanel.TAB_NOTIFICATIONS);
            case "NOTIFICATIONS_POPUP" -> showNotificationsPopup();
            case PRIVILEGES -> showPrivileges();
            case USERS -> showUserManager();
            case CABINET -> showCabinet();
            case "PROFILE" -> showCurrentProfile();
            case "LOGOUT" -> logout();
            default -> showPatients();
        }
    }

    private boolean verifyAccess(RoleType... allowedRoles) {
        if (accessControlService == null) {
            return true;
        }
        try {
            accessControlService.checkRole(principal, allowedRoles);
            return true;
        } catch (RuntimeException ex) {
            Alert.error(this, ex.getMessage());
            return false;
        }
    }

    private RappelService resolveRappelService() {
        try {
            return ApplicationContext.getInstance().getBean(RappelService.class);
        } catch (Exception ex) {
            return null;
        }
    }

    private UserManagerService resolveUserManagerService() {
        try {
            return ApplicationContext.getInstance().getBean(UserManagerService.class);
        } catch (Exception ex) {
            return null;
        }
    }

    private RdvService resolveRdvService() {
        try {
            return ApplicationContext.getInstance().getBean(RdvService.class);
        } catch (Exception ex) {
            return null;
        }
    }

    private CabinetService resolveCabinetService() {
        try {
            return ApplicationContext.getInstance().getBean(CabinetService.class);
        } catch (Exception ex) {
            return null;
        }
    }

    private void showAgendaTab(String initialTab) {
        RdvService rdvService = resolveRdvService();
        if (rdvService == null) {
            Alert.error(this, "RdvService n'est pas disponible dans ApplicationContext.");
            return;
        }
        if (agendaHubPanel == null) {
            agendaHubPanel = new AgendaHubPanel(
                    rdvService,
                    resolveRappelService(),
                    () -> authService.getCurrentPrincipal(),
                    this::refreshNotificationBadge
            );
            content.add(agendaHubPanel, AGENDA);
        }
        agendaHubPanel.selectTab(initialTab);
        cards.show(content, AGENDA);
        sidebar.select(AGENDA);
        // Masquer le panneau droit pour offrir toute la largeur à CalendarFX et la Salle d'attente 2 colonnes
        contextSidebar.setVisible(false);
        content.revalidate();
        content.repaint();
    }

    private void showNotificationsPopup() {
        RappelService rappelService = resolveRappelService();
        if (rappelService == null) {
            Alert.info(this, "Service de notifications indisponible.");
            return;
        }
        new SwingWorker<java.util.List<Rappel>, Void>() {
            @Override
            protected java.util.List<Rappel> doInBackground() {
                return rappelService.listerTousLesRappels(authService.getCurrentPrincipal());
            }

            @Override
            protected void done() {
                try {
                    java.util.List<Rappel> rappels = get();
                    java.util.List<Rappel> pending = rappels.stream().filter(r -> !r.isEnvoye()).toList();
                    header.updateNotificationCount(pending.size());

                    StringBuilder msg = new StringBuilder();
                    if (pending.isEmpty()) {
                        msg.append("Aucune notification en attente.\n");
                        msg.append("Total des rappels enregistrés : ").append(rappels.size());
                    } else {
                        msg.append("Rappels en attente d'envoi (").append(pending.size()).append(") :\n\n");
                        int max = Math.min(5, pending.size());
                        for (int i = 0; i < max; i++) {
                            Rappel r = pending.get(i);
                            msg.append("• [").append(r.getCanal()).append("] RDV #").append(r.getIdRdv())
                                    .append(" — ").append(r.getMessage()).append("\n");
                        }
                    }

                    Object[] options = {"Ouvrir Notifications & Rappels", "OK"};
                    int choice = JOptionPane.showOptionDialog(
                            PatientWorkspaceFrame.this,
                            msg.toString(),
                            "Notifications & Rappels (M15)",
                            JOptionPane.YES_NO_OPTION,
                            pending.isEmpty() ? JOptionPane.INFORMATION_MESSAGE : JOptionPane.WARNING_MESSAGE,
                            null,
                            options,
                            options[1]
                    );
                    if (choice == 0) {
                        showAgendaTab(AgendaHubPanel.TAB_NOTIFICATIONS);
                    }
                } catch (Exception ex) {
                    Alert.error(PatientWorkspaceFrame.this, errorMessage(ex, "Impossible de charger les notifications."));
                }
            }
        }.execute();
    }

    private void refreshNotificationBadge() {
        RappelService rappelService = resolveRappelService();
        if (rappelService == null || header == null) {
            return;
        }
        new SwingWorker<Integer, Void>() {
            @Override
            protected Integer doInBackground() {
                try {
                    return (int) rappelService.listerTousLesRappels(authService.getCurrentPrincipal())
                            .stream().filter(r -> !r.isEnvoye()).count();
                } catch (Exception ex) {
                    return 0;
                }
            }

            @Override
            protected void done() {
                try {
                    header.updateNotificationCount(get());
                } catch (Exception ignored) {
                }
            }
        }.execute();
    }

    private void showPrivileges() {
        RoleRepo roleRepo = null;
        try {
            roleRepo = ApplicationContext.getInstance().getBean(RoleRepo.class);
        } catch (Exception ignored) {
        }
        if (roleRepo == null) {
            Alert.error(this, "RoleRepo n'est pas disponible dans ApplicationContext.");
            return;
        }
        if (privilegesPanel == null) {
            privilegesPanel = new PrivilegesPanel(roleRepo, principal);
            content.add(privilegesPanel, PRIVILEGES);
        } else {
            privilegesPanel.chargerRoles();
        }
        cards.show(content, PRIVILEGES);
        sidebar.select(PRIVILEGES);
        configureBackContext();
        contextSidebar.setVisible(true);
    }

    private void showAgenda() {
        showAgendaTab(AgendaHubPanel.TAB_AGENDA);
    }

    private void showFileAttente() {
        RdvService rdvService = resolveRdvService();
        if (rdvService == null) {
            Alert.error(this, "RdvService n'est pas disponible dans ApplicationContext.");
            return;
        }
        if (fileAttentePanel == null) {
            fileAttentePanel = new FileAttentePanel(rdvService);
            fileAttentePanel.setBackground(Theme.BACKGROUND);
            content.add(fileAttentePanel, FILE_ATTENTE);
        }
        cards.show(content, FILE_ATTENTE);
        sidebar.select(FILE_ATTENTE);
        configureModuleContext(FILE_ATTENTE);
    }

    private void showRappels() {
        RappelService rappelService = resolveRappelService();
        if (rappelService == null) {
            Alert.error(this, "RappelService n'est pas disponible dans ApplicationContext.");
            return;
        }
        if (rappelPanel == null) {
            rappelPanel = new RappelPanel(rappelService, () -> authService.getCurrentPrincipal());
            content.add(rappelPanel, RAPPELS);
        } else {
            rappelPanel.chargerRappels();
        }
        cards.show(content, RAPPELS);
        sidebar.select(RAPPELS);
        configureModuleContext(RAPPELS);
    }

    private void showUserManager() {
        if (!verifyAccess(RoleType.ADMIN)) {
            return;
        }
        UserManagerService userManagerService = resolveUserManagerService();
        if (userManagerService == null) {
            Alert.error(this, "UserManagerService n'est pas disponible dans ApplicationContext.");
            return;
        }
        if (userManagerPanel == null) {
            userManagerPanel = new UserManagerPanel(userManagerService, () -> authService.getCurrentPrincipal());
            content.add(userManagerPanel, USERS);
        } else {
            userManagerPanel.chargerUtilisateurs();
        }
        cards.show(content, USERS);
        sidebar.select(USERS);
        configureModuleContext(USERS);
    }

    private void showCabinet() {
        if (!verifyAccess(RoleType.ADMIN)) {
            return;
        }
        CabinetService cabinetService = resolveCabinetService();
        if (cabinetService != null) {
            cabinetService.getCabinetActuel().ifPresent(dbCabinet -> {
                currentCabinet.setIdCabinet(dbCabinet.getIdCabinet());
                currentCabinet.setNom(dbCabinet.getNom());
                currentCabinet.setAdresse(dbCabinet.getAdresse());
            });
        }
        if (cabinetPanel != null) {
            content.remove(cabinetPanel);
        }
        cabinetPanel = buildCabinetPanel();
        content.add(cabinetPanel, CABINET);
        cards.show(content, CABINET);
        sidebar.select(CABINET);
        configureModuleContext(CABINET);
        content.revalidate();
        content.repaint();
    }

    private JPanel buildCabinetPanel() {
        Preferences prefs = Preferences.userNodeForPackage(PatientWorkspaceFrame.class);

        // =============== COLORS ===============
        Color navy = new Color(15, 43, 75);
        Color teal = new Color(0, 166, 160);
        Color bg = new Color(244, 248, 252);
        Color white = Color.WHITE;
        Color text = new Color(48, 63, 80);
        Color muted = new Color(115, 130, 148);
        Color border = new Color(225, 233, 241);
        Color lightBlue = new Color(237, 245, 252);

        Font normal = new Font("Segoe UI", Font.PLAIN, 13);
        Font bold = new Font("Segoe UI", Font.BOLD, 13);

        // =============== ROOT ===============
        JPanel root = new JPanel(new BorderLayout(0, 14));
        root.setBackground(bg);
        root.setBorder(new EmptyBorder(16, 18, 12, 18));

        // =============== HEADER ===============
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(white);
        header.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(border),
                new EmptyBorder(17, 22, 17, 22)
        ));

        JPanel headerText = new JPanel();
        headerText.setLayout(new BoxLayout(headerText, BoxLayout.Y_AXIS));
        headerText.setBackground(white);

        JLabel title = new JLabel("Gestion du Cabinet Dentaire");
        title.setFont(new Font("Segoe UI", Font.BOLD, 23));
        title.setForeground(navy);

        JLabel subtitle = new JLabel("Gérez les informations et les paramètres de votre établissement");
        subtitle.setFont(normal);
        subtitle.setForeground(muted);
        subtitle.setBorder(new EmptyBorder(5, 0, 0, 0));

        headerText.add(title);
        headerText.add(subtitle);

        JLabel badge = new JLabel("CABINET  |  ID #" + currentCabinet.getIdCabinet());
        badge.setFont(bold);
        badge.setForeground(navy);
        badge.setOpaque(true);
        badge.setBackground(lightBlue);
        badge.setBorder(new EmptyBorder(11, 15, 11, 15));

        header.add(headerText, BorderLayout.CENTER);
        header.add(badge, BorderLayout.EAST);

        // =============== LOAD SAVED VALUES ===============
        String defaultNom = currentCabinet.getNom() != null ? currentCabinet.getNom() : "Cabinet Dentaire DentalPro";
        String defaultAdresse = currentCabinet.getAdresse() != null ? currentCabinet.getAdresse() : "Rabat";

        String savedNom = prefs.get("cabinet.nom", defaultNom);
        String savedAdresse = prefs.get("cabinet.adresse", defaultAdresse);
        String savedSpecialite = prefs.get("cabinet.specialite", "Chirurgie dentaire");
        String savedTelephone = prefs.get("cabinet.telephone", "+212 5 37 00 00 00");
        String savedEmail = prefs.get("cabinet.email", "contact@dentalpro.ma");
        String savedHoraires = prefs.get("cabinet.horaires", "Lun-Sam : 09h00-13h00 / 14h30-19h00");
        String savedVille = prefs.get("cabinet.ville", "Rabat");
        String savedCodePostal = prefs.get("cabinet.cp", "10000");
        String savedLogoPath = prefs.get("cabinet.logo", "");
        String savedDuree = prefs.get("cabinet.duree", "30 min");
        String savedPause = prefs.get("cabinet.pause", "15 min");
        String savedJours = prefs.get("cabinet.jours", "Lundi - Samedi");
        String savedDebut = prefs.get("cabinet.debut", "09:00");
        String savedFin = prefs.get("cabinet.fin", "19:00");
        String savedDevise = prefs.get("cabinet.devise", "MAD");
        String savedTarif = prefs.get("cabinet.tarif", "300");
        String savedStatut = prefs.get("cabinet.statut", "Actif");

        // =============== FIELDS ===============
        JTextField txtNom = new JTextField(savedNom);
        JTextField txtAdresse = new JTextField(savedAdresse);
        JTextField txtSpecialite = new JTextField(savedSpecialite);
        JTextField txtTelephone = new JTextField(savedTelephone);
        JTextField txtEmail = new JTextField(savedEmail);
        JTextField txtHoraires = new JTextField(savedHoraires);
        JTextField txtVille = new JTextField(savedVille);
        JTextField txtCodePostal = new JTextField(savedCodePostal);

        JTextField txtLogoPath = new JTextField(savedLogoPath);
        txtLogoPath.setEditable(false);

        JComboBox<String> cmbDureeConsult = new JComboBox<>(
                new String[]{"15 min", "20 min", "30 min", "45 min", "60 min"}
        );
        cmbDureeConsult.setSelectedItem(savedDuree);

        JComboBox<String> cmbPause = new JComboBox<>(
                new String[]{"10 min", "15 min", "30 min", "45 min", "60 min"}
        );
        cmbPause.setSelectedItem(savedPause);

        JTextField txtJoursTravail = new JTextField(savedJours);
        JTextField txtHeureDebut = new JTextField(savedDebut);
        JTextField txtHeureFin = new JTextField(savedFin);

        JComboBox<String> cmbDevise = new JComboBox<>(
                new String[]{"MAD", "EUR", "USD"}
        );
        cmbDevise.setSelectedItem(savedDevise);

        JTextField txtTarifDefaut = new JTextField(savedTarif);

        JComboBox<String> cmbStatut = new JComboBox<>(
                new String[]{"Actif", "Inactif"}
        );
        cmbStatut.setSelectedItem(savedStatut);

        // =============== FIELD STYLE ===============
        for (JTextField field : new JTextField[]{
                txtNom, txtAdresse, txtSpecialite, txtTelephone,
                txtEmail, txtHoraires, txtVille, txtCodePostal,
                txtLogoPath, txtJoursTravail, txtHeureDebut,
                txtHeureFin, txtTarifDefaut
        }) {
            field.setFont(normal);
            field.setForeground(text);
            field.setBackground(new Color(249, 251, 253));
            field.setCaretColor(teal);
            field.setPreferredSize(new Dimension(200, 38));
            field.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(border),
                    new EmptyBorder(7, 10, 7, 10)
            ));
        }

        for (JComboBox<?> combo : new JComboBox<?>[]{
                cmbDureeConsult, cmbPause, cmbDevise, cmbStatut
        }) {
            combo.setFont(normal);
            combo.setBackground(white);
            combo.setForeground(text);
            combo.setPreferredSize(new Dimension(200, 38));
        }

        // =============== CARD HELPER ===============
        java.util.function.Function<String, JPanel> createCard = name -> {
            JPanel card = new JPanel(new BorderLayout(0, 15));
            card.setBackground(white);
            card.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(border),
                    new EmptyBorder(18, 18, 18, 18)
            ));

            JLabel heading = new JLabel(name);
            heading.setFont(new Font("Segoe UI", Font.BOLD, 16));
            heading.setForeground(navy);

            JPanel top = new JPanel(new BorderLayout(0, 10));
            top.setBackground(white);
            top.add(heading, BorderLayout.NORTH);

            JPanel accent = new JPanel();
            accent.setBackground(teal);
            accent.setPreferredSize(new Dimension(100, 3));
            top.add(accent, BorderLayout.SOUTH);

            card.add(top, BorderLayout.NORTH);
            return card;
        };

        // =============== GENERAL INFORMATION ===============
        JPanel infoCard = createCard.apply("01  |  Informations générales");
        JPanel infoGrid = new JPanel(new GridLayout(0, 2, 12, 12));
        infoGrid.setBackground(white);

        java.util.function.BiConsumer<String, JComponent> addInfo = (labelText, component) -> {
            JPanel fieldPanel = new JPanel(new BorderLayout(0, 6));
            fieldPanel.setBackground(white);

            JLabel label = new JLabel(labelText);
            label.setFont(bold);
            label.setForeground(muted);

            fieldPanel.add(label, BorderLayout.NORTH);
            fieldPanel.add(component, BorderLayout.CENTER);
            infoGrid.add(fieldPanel);
        };

        addInfo.accept("Nom du cabinet *", txtNom);
        addInfo.accept("Adresse complète *", txtAdresse);
        addInfo.accept("Spécialité", txtSpecialite);
        addInfo.accept("Téléphone", txtTelephone);
        addInfo.accept("Email professionnel", txtEmail);
        addInfo.accept("Horaires d'ouverture", txtHoraires);
        addInfo.accept("Ville", txtVille);
        addInfo.accept("Code postal", txtCodePostal);

        JButton btnChoisirLogo = new JButton("+  Choisir un logo");
        btnChoisirLogo.setFont(bold);
        btnChoisirLogo.setForeground(white);
        btnChoisirLogo.setBackground(navy);
        btnChoisirLogo.setFocusPainted(false);
        btnChoisirLogo.setBorderPainted(false);
        btnChoisirLogo.setCursor(new Cursor(Cursor.HAND_CURSOR));

        JPanel logoPanel = new JPanel(new BorderLayout(6, 0));
        logoPanel.setBackground(white);
        logoPanel.add(txtLogoPath, BorderLayout.CENTER);
        logoPanel.add(btnChoisirLogo, BorderLayout.EAST);

        addInfo.accept("Logo du cabinet", logoPanel);
        infoCard.add(infoGrid, BorderLayout.CENTER);

        // =============== CABINET SETTINGS ===============
        JPanel paramsCard = createCard.apply("02  |  Paramètres du cabinet");
        JPanel paramsGrid = new JPanel(new GridLayout(0, 2, 12, 12));
        paramsGrid.setBackground(white);

        java.util.function.BiConsumer<String, JComponent> addParam = (labelText, component) -> {
            JPanel fieldPanel = new JPanel(new BorderLayout(0, 6));
            fieldPanel.setBackground(white);

            JLabel label = new JLabel(labelText);
            label.setFont(bold);
            label.setForeground(muted);

            fieldPanel.add(label, BorderLayout.NORTH);
            fieldPanel.add(component, BorderLayout.CENTER);
            paramsGrid.add(fieldPanel);
        };

        addParam.accept("Durée de consultation", cmbDureeConsult);
        addParam.accept("Durée de pause", cmbPause);
        addParam.accept("Jours de travail", txtJoursTravail);
        addParam.accept("Heure de début", txtHeureDebut);
        addParam.accept("Heure de fin", txtHeureFin);
        addParam.accept("Devise", cmbDevise);
        addParam.accept("Tarif par défaut", txtTarifDefaut);

        paramsCard.add(paramsGrid, BorderLayout.CENTER);

        // =============== PREVIEW ===============
        JPanel previewCard = createCard.apply("03  |  Aperçu du cabinet");

        JLabel lblLogoPreview = new JLabel("DENTALPRO", SwingConstants.CENTER);
        lblLogoPreview.setPreferredSize(new Dimension(120, 100));
        lblLogoPreview.setOpaque(true);
        lblLogoPreview.setBackground(lightBlue);
        lblLogoPreview.setForeground(navy);
        lblLogoPreview.setFont(new Font("Segoe UI", Font.BOLD, 14));
        lblLogoPreview.setBorder(BorderFactory.createLineBorder(border));

        if (!savedLogoPath.isBlank()) {
            try {
                BufferedImage img = ImageIO.read(new File(savedLogoPath));
                if (img != null) {
                    Image scaled = img.getScaledInstance(110, 90, Image.SCALE_SMOOTH);
                    lblLogoPreview.setText("");
                    lblLogoPreview.setIcon(new ImageIcon(scaled));
                }
            } catch (Exception ignored) {
            }
        }

        JPanel logoBox = new JPanel(new FlowLayout(FlowLayout.CENTER));
        logoBox.setBackground(white);
        logoBox.add(lblLogoPreview);

        JPanel statusBox = new JPanel(new BorderLayout(10, 0));
        statusBox.setBackground(new Color(238, 249, 247));
        statusBox.setBorder(new EmptyBorder(12, 12, 12, 12));

        JLabel statusTitle = new JLabel("Statut du cabinet");
        statusTitle.setFont(bold);
        statusTitle.setForeground(navy);

        cmbStatut.setPreferredSize(new Dimension(115, 36));
        statusBox.add(statusTitle, BorderLayout.WEST);
        statusBox.add(cmbStatut, BorderLayout.EAST);

        JPanel previewGrid = new JPanel(new GridLayout(0, 1, 0, 0));
        previewGrid.setBackground(white);

        Map<String, JLabel> previewFields = new LinkedHashMap<>();

        String[] keys = {
                "Nom de l'établissement",
                "Adresse",
                "Spécialité",
                "Téléphone",
                "Email",
                "Horaires",
                "Logo",
                "Statut du cabinet"
        };

        for (String key : keys) {
            JPanel row = new JPanel(new BorderLayout(0, 5));
            row.setBackground(white);
            row.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, border));

            JLabel keyLabel = new JLabel(key);
            keyLabel.setFont(bold);
            keyLabel.setForeground(muted);

            JLabel valueLabel = new JLabel("—");
            valueLabel.setFont(normal);
            valueLabel.setForeground(text);
            valueLabel.setBorder(new EmptyBorder(0, 0, 9, 0));

            previewFields.put(key, valueLabel);
            row.add(keyLabel, BorderLayout.NORTH);
            row.add(valueLabel, BorderLayout.CENTER);
            previewGrid.add(row);
        }

        JPanel previewContent = new JPanel(new BorderLayout(0, 14));
        previewContent.setBackground(white);
        previewContent.add(logoBox, BorderLayout.NORTH);

        JPanel previewDetails = new JPanel(new BorderLayout(0, 12));
        previewDetails.setBackground(white);
        previewDetails.add(statusBox, BorderLayout.NORTH);
        previewDetails.add(previewGrid, BorderLayout.CENTER);

        previewContent.add(previewDetails, BorderLayout.CENTER);
        previewCard.add(previewContent, BorderLayout.CENTER);

        // =============== PREVIEW UPDATE ===============
        Runnable refreshPreview = () -> {
            String nom = txtNom.getText().trim();
            String adresse = txtAdresse.getText().trim();
            String ville = txtVille.getText().trim();
            String cp = txtCodePostal.getText().trim();

            StringBuilder fullAddress = new StringBuilder();
            if (!adresse.isEmpty()) {
                fullAddress.append(adresse);
            }
            if (!cp.isEmpty() || !ville.isEmpty()) {
                if (fullAddress.length() > 0) {
                    fullAddress.append(", ");
                }
                if (!cp.isEmpty()) {
                    fullAddress.append(cp).append(" ");
                }
                fullAddress.append(ville);
            }

            previewFields.get("Nom de l'établissement").setText(nom.isEmpty() ? "—" : nom);
            previewFields.get("Adresse").setText(fullAddress.length() == 0 ? "—" : fullAddress.toString());
            previewFields.get("Spécialité").setText(
                    txtSpecialite.getText().trim().isEmpty() ? "—" : txtSpecialite.getText().trim());
            previewFields.get("Téléphone").setText(
                    txtTelephone.getText().trim().isEmpty() ? "—" : txtTelephone.getText().trim());
            previewFields.get("Email").setText(
                    txtEmail.getText().trim().isEmpty() ? "—" : txtEmail.getText().trim());

            String horaires = txtHoraires.getText().trim()
                    + " (" + txtHeureDebut.getText().trim()
                    + " - " + txtHeureFin.getText().trim()
                    + ", " + cmbDureeConsult.getSelectedItem()
                    + ", pause " + cmbPause.getSelectedItem()
                    + ", " + txtTarifDefaut.getText().trim()
                    + " " + cmbDevise.getSelectedItem() + ")";

            previewFields.get("Horaires").setText(horaires);

            String logo = txtLogoPath.getText().trim();
            previewFields.get("Logo").setText(logo.isEmpty() ? "Aucun" : new File(logo).getName());
            previewFields.get("Statut du cabinet").setText(String.valueOf(cmbStatut.getSelectedItem()));
        };

        // =============== LIVE PREVIEW ===============
        javax.swing.event.DocumentListener liveSync = new javax.swing.event.DocumentListener() {
            @Override public void insertUpdate(javax.swing.event.DocumentEvent e) { refreshPreview.run(); }
            @Override public void removeUpdate(javax.swing.event.DocumentEvent e) { refreshPreview.run(); }
            @Override public void changedUpdate(javax.swing.event.DocumentEvent e) { refreshPreview.run(); }
        };

        for (JTextField field : new JTextField[]{
                txtNom, txtAdresse, txtSpecialite, txtTelephone,
                txtEmail, txtHoraires, txtVille, txtCodePostal,
                txtJoursTravail, txtHeureDebut, txtHeureFin,
                txtTarifDefaut
        }) {
            field.getDocument().addDocumentListener(liveSync);
        }

        cmbStatut.addActionListener(e -> refreshPreview.run());
        cmbDureeConsult.addActionListener(e -> refreshPreview.run());
        cmbPause.addActionListener(e -> refreshPreview.run());
        cmbDevise.addActionListener(e -> refreshPreview.run());

        // =============== EDITABLE STATE ===============
        AtomicBoolean editingEnabled = new AtomicBoolean(false);
        JComponent[] editableControls = new JComponent[]{
                txtNom, txtAdresse, txtSpecialite, txtTelephone,
                txtEmail, txtHoraires, txtVille, txtCodePostal,
                txtJoursTravail, txtHeureDebut, txtHeureFin,
                txtTarifDefaut, cmbDureeConsult, cmbPause,
                cmbDevise, cmbStatut, btnChoisirLogo
        };

        Runnable applyEditableState = () -> {
            boolean editable = editingEnabled.get();
            for (JComponent comp : editableControls) {
                if (comp instanceof JTextField tf) {
                    tf.setEditable(editable);
                    tf.setBackground(editable ? white : new Color(236, 241, 246));
                    tf.setBorder(BorderFactory.createCompoundBorder(
                            BorderFactory.createLineBorder(editable ? teal : border, editable ? 2 : 1),
                            new EmptyBorder(7, 10, 7, 10)
                    ));
                }
                comp.setEnabled(editable);
            }
            if (editable) {
                SwingUtilities.invokeLater(txtNom::requestFocusInWindow);
            }
        };

        // =============== CHOOSE LOGO ===============
        btnChoisirLogo.addActionListener(e -> {
            JFileChooser chooser = new JFileChooser();
            chooser.setFileFilter(new FileNameExtensionFilter("Images PNG, JPG, JPEG", "png", "jpg", "jpeg"));
            if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
                File selected = chooser.getSelectedFile();
                txtLogoPath.setText(selected.getAbsolutePath());
                try {
                    BufferedImage img = ImageIO.read(selected);
                    if (img != null) {
                        Image scaled = img.getScaledInstance(110, 90, Image.SCALE_SMOOTH);
                        lblLogoPreview.setText("");
                        lblLogoPreview.setIcon(new ImageIcon(scaled));
                    }
                } catch (Exception ex) {
                    lblLogoPreview.setIcon(null);
                    lblLogoPreview.setText("Image");
                }
                refreshPreview.run();
            }
        });

        // =============== ACTION BUTTONS ===============
        JButton btnEnregistrer = new JButton("Enregistrer");
        btnEnregistrer.setFont(bold);
        btnEnregistrer.setForeground(white);
        btnEnregistrer.setBackground(navy);
        btnEnregistrer.setOpaque(true);
        btnEnregistrer.setFocusPainted(false);
        btnEnregistrer.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnEnregistrer.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(navy),
                new EmptyBorder(9, 14, 9, 14)
        ));

        JButton btnModifier = new JButton("Modifier les informations");
        btnModifier.setFont(bold);
        btnModifier.setForeground(navy);
        btnModifier.setBackground(lightBlue);
        btnModifier.setOpaque(true);
        btnModifier.setFocusPainted(false);
        btnModifier.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnModifier.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(navy),
                new EmptyBorder(9, 14, 9, 14)
        ));

        JButton btnReinitialiser = new JButton("Réinitialiser");
        btnReinitialiser.setFont(bold);
        btnReinitialiser.setForeground(navy);
        btnReinitialiser.setBackground(white);
        btnReinitialiser.setOpaque(true);
        btnReinitialiser.setFocusPainted(false);
        btnReinitialiser.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnReinitialiser.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(border),
                new EmptyBorder(9, 14, 9, 14)
        ));

        JButton btnImprimer = new JButton("Imprimer la fiche cabinet");
        btnImprimer.setFont(bold);
        btnImprimer.setForeground(navy);
        btnImprimer.setBackground(white);
        btnImprimer.setOpaque(true);
        btnImprimer.setFocusPainted(false);
        btnImprimer.setCursor(new Cursor(Cursor.HAND_CURSOR));
        btnImprimer.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(border),
                new EmptyBorder(9, 14, 9, 14)
        ));

        JPanel actionsBar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 5));
        actionsBar.setBackground(bg);

        actionsBar.add(btnEnregistrer);
        actionsBar.add(btnModifier);
        actionsBar.add(btnReinitialiser);
        actionsBar.add(btnImprimer);

        // =============== MODIFY ===============
        btnModifier.addActionListener(e -> {
            boolean nextState = !editingEnabled.get();
            editingEnabled.set(nextState);
            applyEditableState.run();
            btnModifier.setText(nextState ? "Édition activée" : "Modifier les informations");
            badge.setText("CABINET  |  ID #" + currentCabinet.getIdCabinet()
                    + (nextState ? "  • Édition" : "  • Lecture"));
            refreshPreview.run();
        });

        // =============== SAVE ===============
        btnEnregistrer.addActionListener(e -> {
            if (!editingEnabled.get()) {
                Alert.warning(this, "Cliquez d'abord sur « Modifier les informations » pour activer la modification.");
                return;
            }

            String nom = txtNom.getText().trim();
            String adresse = txtAdresse.getText().trim();

            if (nom.isEmpty() || adresse.isEmpty()) {
                Alert.warning(this, "Le nom du cabinet et l'adresse complète sont obligatoires.");
                return;
            }

            currentCabinet.setNom(nom);
            currentCabinet.setAdresse(adresse);

            try {
                CabinetService cabinetService = resolveCabinetService();
                if (cabinetService != null) {
                    Cabinet saved = cabinetService.enregistrerOuMettreAJour(currentCabinet);
                    currentCabinet.setIdCabinet(saved.getIdCabinet());
                    currentCabinet.setNom(saved.getNom());
                    currentCabinet.setAdresse(saved.getAdresse());
                    badge.setText("CABINET  |  ID #" + currentCabinet.getIdCabinet() + "  • Lecture");
                    txtNom.setText(currentCabinet.getNom());
                    txtAdresse.setText(currentCabinet.getAdresse());
                }

                prefs.put("cabinet.nom", currentCabinet.getNom());
                prefs.put("cabinet.adresse", currentCabinet.getAdresse());
                prefs.put("cabinet.specialite", txtSpecialite.getText().trim());
                prefs.put("cabinet.telephone", txtTelephone.getText().trim());
                prefs.put("cabinet.email", txtEmail.getText().trim());
                prefs.put("cabinet.horaires", txtHoraires.getText().trim());
                prefs.put("cabinet.ville", txtVille.getText().trim());
                prefs.put("cabinet.cp", txtCodePostal.getText().trim());
                prefs.put("cabinet.logo", txtLogoPath.getText().trim());
                prefs.put("cabinet.duree", String.valueOf(cmbDureeConsult.getSelectedItem()));
                prefs.put("cabinet.pause", String.valueOf(cmbPause.getSelectedItem()));
                prefs.put("cabinet.jours", txtJoursTravail.getText().trim());
                prefs.put("cabinet.debut", txtHeureDebut.getText().trim());
                prefs.put("cabinet.fin", txtHeureFin.getText().trim());
                prefs.put("cabinet.devise", String.valueOf(cmbDevise.getSelectedItem()));
                prefs.put("cabinet.tarif", txtTarifDefaut.getText().trim());
                prefs.put("cabinet.statut", String.valueOf(cmbStatut.getSelectedItem()));

                editingEnabled.set(false);
                btnModifier.setText("Modifier les informations");
                applyEditableState.run();
                refreshPreview.run();
                Alert.info(this, "Informations du cabinet enregistrées avec succès.");
            } catch (Exception ex) {
                Alert.error(this, "Erreur lors de l'enregistrement : " + ex.getMessage());
            }
        });

        // =============== RESET ===============
        btnReinitialiser.addActionListener(e -> {
            prefs.remove("cabinet.nom");
            prefs.remove("cabinet.adresse");
            prefs.remove("cabinet.specialite");
            prefs.remove("cabinet.telephone");
            prefs.remove("cabinet.email");
            prefs.remove("cabinet.horaires");
            prefs.remove("cabinet.ville");
            prefs.remove("cabinet.cp");
            prefs.remove("cabinet.logo");
            prefs.remove("cabinet.duree");
            prefs.remove("cabinet.pause");
            prefs.remove("cabinet.jours");
            prefs.remove("cabinet.debut");
            prefs.remove("cabinet.fin");
            prefs.remove("cabinet.devise");
            prefs.remove("cabinet.tarif");
            prefs.remove("cabinet.statut");

            txtNom.setText(defaultNom);
            txtAdresse.setText(defaultAdresse);
            txtSpecialite.setText("Chirurgie dentaire");
            txtTelephone.setText("+212 5 37 00 00 00");
            txtEmail.setText("contact@dentalpro.ma");
            txtHoraires.setText("Lun-Sam : 09h00-13h00 / 14h30-19h00");
            txtVille.setText("Rabat");
            txtCodePostal.setText("10000");
            txtLogoPath.setText("");

            lblLogoPreview.setIcon(null);
            lblLogoPreview.setText("DENTALPRO");

            cmbDureeConsult.setSelectedItem("30 min");
            cmbPause.setSelectedItem("15 min");
            txtJoursTravail.setText("Lundi - Samedi");
            txtHeureDebut.setText("09:00");
            txtHeureFin.setText("19:00");
            cmbDevise.setSelectedItem("MAD");
            txtTarifDefaut.setText("300");
            cmbStatut.setSelectedItem("Actif");

            editingEnabled.set(true);
            btnModifier.setText("Édition activée");
            badge.setText("CABINET  |  ID #" + currentCabinet.getIdCabinet() + "  • Édition");
            applyEditableState.run();
            refreshPreview.run();
        });

        // =============== PRINT ===============
        btnImprimer.addActionListener(e -> {
            refreshPreview.run();
            JTextArea printArea = new JTextArea();
            printArea.setText(
                    "FICHE CABINET DENTAIRE\n" +
                            "======================\n" +
                            "Nom de l'établissement : " + previewFields.get("Nom de l'établissement").getText() + "\n" +
                            "Adresse : " + previewFields.get("Adresse").getText() + "\n" +
                            "Spécialité : " + previewFields.get("Spécialité").getText() + "\n" +
                            "Téléphone : " + previewFields.get("Téléphone").getText() + "\n" +
                            "Email : " + previewFields.get("Email").getText() + "\n" +
                            "Horaires : " + previewFields.get("Horaires").getText() + "\n" +
                            "Jours de travail : " + txtJoursTravail.getText().trim() + "\n" +
                            "Statut : " + previewFields.get("Statut du cabinet").getText() + "\n"
            );
            try {
                printArea.print();
            } catch (Exception ex) {
                Alert.error(this, "Impression impossible : " + ex.getMessage());
            }
        });

        // =============== LEFT COLUMN ===============
        JPanel leftColumn = new JPanel(new BorderLayout(0, 15));
        leftColumn.setBackground(bg);

        JPanel leftContent = new JPanel();
        leftContent.setLayout(new BoxLayout(leftContent, BoxLayout.Y_AXIS));
        leftContent.setBackground(bg);

        infoCard.setAlignmentX(Component.LEFT_ALIGNMENT);
        paramsCard.setAlignmentX(Component.LEFT_ALIGNMENT);

        leftContent.add(infoCard);
        leftContent.add(Box.createVerticalStrut(15));
        leftContent.add(paramsCard);

        leftColumn.add(leftContent, BorderLayout.NORTH);

        // =============== BODY ===============
        JPanel centerBody = new JPanel(new GridLayout(1, 2, 15, 0));
        centerBody.setBackground(bg);
        centerBody.add(leftColumn);
        centerBody.add(previewCard);

        JScrollPane bodyScroll = new JScrollPane(centerBody);
        bodyScroll.setBorder(null);
        bodyScroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        bodyScroll.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED);
        bodyScroll.getVerticalScrollBar().setUnitIncrement(18);
        bodyScroll.getViewport().setBackground(bg);

        // =============== FINAL ASSEMBLY ===============
        root.add(header, BorderLayout.NORTH);
        root.add(bodyScroll, BorderLayout.CENTER);
        root.add(actionsBar, BorderLayout.SOUTH);

        applyEditableState.run();
        refreshPreview.run();

        return root;
    }

    private void configureModuleContext(String module) {
        var back = Theme.actionButton("Retour aux patients", Theme.Symbol.BACK, false);
        back.addActionListener(e -> showPatients());
        if (AGENDA.equals(module) && agendaFxView != null) {
            var refreshAgenda = Theme.actionButton("Actualiser l'agenda", Theme.Symbol.REFRESH, true);
            refreshAgenda.addActionListener(e -> Platform.runLater(agendaFxView::rafraichirTout));
            contextSidebar.setActions(refreshAgenda, back);
        } else {
            contextSidebar.setActions(back);
        }
        contextSidebar.setVisible(true);
    }

    private void handleUserMenu(String command) {
        if ("LOGOUT".equals(command)) logout();
        else navigateMain(command);
    }

    private void showPatients() {
        if (patientsView == null) {
            patientsView = new PatientsView(principal, this);
            content.add(patientsView, PATIENTS);
        } else {
            patientsView.refresh();
        }
        cards.show(content, PATIENTS);
        sidebar.select(PATIENTS);
        configurePatientContext();
    }

    private void showAntecedents() {
        var view = new AntecedentsView(new AntecedentsView.Actions() {
            @Override public java.util.List<AntecedentDto> load() {
                return controller.getAllAntecedents();
            }
            @Override public void add() {
                AntecedentFormDialog.show(PatientWorkspaceFrame.this, null,
                        item -> { controller.saveAntecedent(item); showAntecedents(); });
            }
            @Override public void edit(AntecedentDto item) {
                AntecedentFormDialog.show(PatientWorkspaceFrame.this, item,
                        updated -> { controller.updateAntecedent(updated); showAntecedents(); });
            }
            @Override public void delete(AntecedentDto item) {
                if (Alert.confirm(PatientWorkspaceFrame.this,
                        "Supprimer l'antécédent « " + item.libelle() + " » ?")) {
                    controller.deleteAntecedent(item.id());
                    showAntecedents();
                }
            }
            @Override public void back() { showPatients(); }
        });
        showPage("ANTECEDENTS", view);
        configureBackContext();
    }

    private void showCurrentProfile() {
        var profile = new CurrentUserProfilePanel(authService, () -> {
            var updatedPrincipal = authService.getCurrentPrincipal();
            var refreshed = new PatientWorkspaceFrame(controller, updatedPrincipal);
            refreshed.setVisible(true); dispose();
        });
        showPage("PROFILE", profile); sidebar.select("PROFILE"); configureBackContext();
    }

    private void logout() {
        if (!Alert.confirm(this, "Voulez-vous fermer votre session ?")) return;
        sessionTimer.stop();
        authService.logout(); dispose();
        ApplicationContext.getInstance().getBean(LoginController.class).showLoginView();
    }

    private void expireSession() {
        Alert.warning(this, "Votre session a expiré. Veuillez vous reconnecter.");
        authService.logout(); dispose();
        ApplicationContext.getInstance().getBean(LoginController.class).showLoginView();
    }

    private void configurePatientContext() {
        var add = Theme.actionButton("Nouveau patient", Theme.Symbol.ADD, true);
        var antecedents = Theme.actionButton("Gérer les antécédents", Theme.Symbol.ANTECEDENT, false);
        var refresh = Theme.actionButton("Actualiser la liste", Theme.Symbol.REFRESH, false);
        add.addActionListener(e -> addPatient());
        antecedents.addActionListener(e -> showAntecedents());
        refresh.addActionListener(e -> patientsView.refresh());
        contextSidebar.setActions(add, antecedents, refresh);
        contextSidebar.setVisible(true);
    }

    private void configureBackContext() {
        var back = Theme.actionButton("Retour aux patients", Theme.Symbol.BACK, false);
        back.addActionListener(e -> showPatients());
        contextSidebar.setActions(back);
        contextSidebar.setVisible(true);
    }

    private void showPage(String name, JPanel panel) {
        content.add(panel, name);
        cards.show(content, name);
        content.revalidate();
        content.repaint();
    }

    private String errorMessage(Throwable error, String fallback) {
        var current = error;
        while (current != null) {
            if (current.getMessage() != null && !current.getMessage().isBlank()) {
                return current.getMessage();
            }
            current = current.getCause();
        }
        return fallback;
    }
}