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
import ma.dentalPro.dto.patient.response.PatientPageDto;
import ma.dentalPro.dto.security.authentication.UserPrincipal;
import ma.dentalPro.service.api.cabinet.CabinetService;
import ma.dentalPro.service.api.rdv.RappelService;
import ma.dentalPro.service.api.rdv.RdvService;
import ma.dentalPro.service.api.security.UserManagerService;
import ma.dentalPro.service.security.authentication.api.AuthService;
import ma.dentalPro.service.security.authorization.api.AccessControlService;
import ma.dentalPro.ui.modules.authentication.controller.api.LoginController;
import ma.dentalPro.ui.modules.authentication.view.CurrentUserProfilePanel;
import ma.dentalPro.ui.modules.patient.controller.api.PatientController;
import ma.dentalPro.ui.rdv.CalendarFxAgendaView;
import ma.dentalPro.ui.rdv.FileAttentePanel;
import ma.dentalPro.ui.rdv.RappelPanel;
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
    private static final String USERS = "USERS";
    private static final String CABINET = "CABINET";

    private final PatientController controller;
    private final UserPrincipal principal;
    private final AuthService authService;
    private final AccessControlService accessControlService;
    private final CardLayout cards = new CardLayout();
    private final JPanel content = new JPanel(cards);
    private final ContextSidebar contextSidebar = new ContextSidebar();
    private final PatientsView patientsView;
    private final AppSidebar sidebar;
    private final javax.swing.Timer sessionTimer;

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
        shell.add(new AppHeader(principal, this::handleUserMenu), BorderLayout.NORTH);
        sidebar = new AppSidebar(principal != null ? principal.role() : null, this::navigateMain);
        shell.add(sidebar, BorderLayout.WEST);
        shell.add(content, BorderLayout.CENTER);
        shell.add(contextSidebar, BorderLayout.EAST);
        shell.add(new AppFooter(), BorderLayout.SOUTH);
        setContentPane(shell);
        configurePatientContext();
        sessionTimer = new javax.swing.Timer(30 * 60_000, event -> expireSession());
        sessionTimer.setRepeats(false);
        sessionTimer.start();
    }

    @Override
    public PatientPageDto loadPage(int page, String search) {
        return controller.loadPage(page, search);
    }

    @Override
    public PatientPageDto loadPage(int page, String search,
                                   ma.dentalPro.dto.patient.request.PatientSortField sortField,
                                   ma.dentalPro.dto.patient.request.SortDirection direction,
                                   ma.dentalPro.dto.patient.request.PatientGroupField groupField) {
        return controller.loadPage(page, search, sortField, direction, groupField);
    }

    @Override
    public void addPatient() {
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

    @Override
    public void editPatient(long patientId) {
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

    @Override
    public void deletePatient(long patientId) {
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

    @Override
    public void showDetails(long patientId) {
        showPage("DETAILS", new PatientDetailsPanel(controller.findById(patientId),
                this::showPatients, () -> showMedicalRecord(patientId), () -> editPatient(patientId)));
        configureBackContext();
    }

    @Override
    public void showMedicalRecord(long patientId) {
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
            case AGENDA -> showAgenda();
            case FILE_ATTENTE -> showFileAttente();
            case RAPPELS -> showRappels();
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

    private void showAgenda() {
        RdvService rdvService = resolveRdvService();
        if (rdvService == null) {
            Alert.error(this, "RdvService n'est pas disponible dans ApplicationContext.");
            return;
        }
        if (agendaPanel == null) {
            agendaPanel = new JPanel(new BorderLayout());
            agendaPanel.setBackground(Theme.BACKGROUND);
            JFXPanel jfxPanel = new JFXPanel();
            Platform.setImplicitExit(false);
            Platform.runLater(() -> {
                agendaFxView = new CalendarFxAgendaView(rdvService, principal);
                jfxPanel.setScene(new Scene(agendaFxView));
            });
            agendaPanel.add(jfxPanel, BorderLayout.CENTER);
            content.add(agendaPanel, AGENDA);
        } else if (agendaFxView != null) {
            Platform.runLater(agendaFxView::rafraichirTout);
        }
        cards.show(content, AGENDA);
        sidebar.select(AGENDA);
        configureModuleContext(AGENDA);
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

        refreshPreview.run();

        // =============== LOGO PICKER ===============
        btnChoisirLogo.addActionListener(e -> {
            JFileChooser chooser = new JFileChooser();
            chooser.setDialogTitle("Choisir le logo du cabinet");
            chooser.setFileFilter(new FileNameExtensionFilter(
                    "Images (PNG, JPG, JPEG)", "png", "jpg", "jpeg"));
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
                    Alert.error(this, "Impossible de charger l'image : " + ex.getMessage());
                }
                refreshPreview.run();
            }
        });

        // =============== LISTENERS ===============
        javax.swing.event.DocumentListener docListener = new javax.swing.event.DocumentListener() {
            @Override public void insertUpdate(javax.swing.event.DocumentEvent e) { refreshPreview.run(); }
            @Override public void removeUpdate(javax.swing.event.DocumentEvent e) { refreshPreview.run(); }
            @Override public void changedUpdate(javax.swing.event.DocumentEvent e) { refreshPreview.run(); }
        };
        for (JTextField field : new JTextField[]{
                txtNom, txtAdresse, txtSpecialite, txtTelephone, txtEmail,
                txtHoraires, txtVille, txtCodePostal, txtHeureDebut,
                txtHeureFin, txtTarifDefaut
        }) {
            field.getDocument().addDocumentListener(docListener);
        }
        cmbDureeConsult.addActionListener(e -> refreshPreview.run());
        cmbPause.addActionListener(e -> refreshPreview.run());
        cmbDevise.addActionListener(e -> refreshPreview.run());
        cmbStatut.addActionListener(e -> refreshPreview.run());

        // =============== CENTER GRID ===============
        JPanel leftColumn = new JPanel(new BorderLayout(0, 14));
        leftColumn.setBackground(bg);
        leftColumn.add(infoCard, BorderLayout.NORTH);
        leftColumn.add(paramsCard, BorderLayout.CENTER);

        JPanel centerPanel = new JPanel(new BorderLayout(14, 0));
        centerPanel.setBackground(bg);
        centerPanel.add(leftColumn, BorderLayout.CENTER);
        centerPanel.add(previewCard, BorderLayout.EAST);
        previewCard.setPreferredSize(new Dimension(350, 0));

        // =============== FOOTER ACTIONS ===============
        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        footer.setBackground(bg);

        JButton btnReset = new JButton("Réinitialiser");
        btnReset.setFont(bold);
        btnReset.setForeground(navy);
        btnReset.setBackground(white);
        btnReset.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(border),
                new EmptyBorder(10, 18, 10, 18)
        ));
        btnReset.setCursor(new Cursor(Cursor.HAND_CURSOR));

        JButton btnSave = new JButton("Enregistrer les modifications");
        btnSave.setFont(bold);
        btnSave.setForeground(white);
        btnSave.setBackground(teal);
        btnSave.setFocusPainted(false);
        btnSave.setBorderPainted(false);
        btnSave.setBorder(new EmptyBorder(10, 22, 10, 22));
        btnSave.setCursor(new Cursor(Cursor.HAND_CURSOR));

        btnReset.addActionListener(e -> {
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
            refreshPreview.run();
        });

        btnSave.addActionListener(e -> {
            String nom = txtNom.getText().trim();
            String adresse = txtAdresse.getText().trim();
            if (nom.isEmpty() || adresse.isEmpty()) {
                Alert.error(this, "Le nom du cabinet et l'adresse sont obligatoires.");
                return;
            }
            prefs.put("cabinet.nom", nom);
            prefs.put("cabinet.adresse", adresse);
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

            currentCabinet.setNom(nom);
            currentCabinet.setAdresse(adresse);

            CabinetService cabinetService = resolveCabinetService();
            if (cabinetService != null) {
                try {
                    cabinetService.mettreAJourCabinet(currentCabinet);
                } catch (Exception ex) {
                    Alert.error(this, "Sauvegarde locale OK, mais erreur base : " + ex.getMessage());
                    return;
                }
            }
            Alert.success(this, "Paramètres du cabinet enregistrés avec succès.");
        });

        footer.add(btnReset);
        footer.add(btnSave);

        root.add(header, BorderLayout.NORTH);
        root.add(new JScrollPane(centerPanel), BorderLayout.CENTER);
        root.add(footer, BorderLayout.SOUTH);

        return root;
    }

    private void configureModuleContext(String module) {
        contextSidebar.clearActions();
        switch (module) {
            case AGENDA -> contextSidebar.setSection("Agenda");
            case FILE_ATTENTE -> contextSidebar.setSection("File d'attente");
            case RAPPELS -> contextSidebar.setSection("Rappels");
            case USERS -> contextSidebar.setSection("Utilisateurs");
            case CABINET -> contextSidebar.setSection("Cabinet");
            default -> configurePatientContext();
        }
    }

    private void showPatients() {
        cards.show(content, PATIENTS);
        sidebar.select(PATIENTS);
        configurePatientContext();
    }

    private void showCurrentProfile() {
        try {
            showPage("PROFILE", new CurrentUserProfilePanel(authService, this::refreshHeader));
            sidebar.select("PROFILE");
            configureBackContext();
        } catch (RuntimeException exception) {
            Alert.error(this, errorMessage(exception, "Impossible d’ouvrir le profil utilisateur."));
        }
    }

    private void showPage(String name, JComponent page) {
        content.add(page, name);
        cards.show(content, name);
    }

    private void refreshHeader() {
        var shell = (JPanel) getContentPane();
        var layout = (BorderLayout) shell.getLayout();
        var previous = layout.getLayoutComponent(BorderLayout.NORTH);
        if (previous != null) {
            shell.remove(previous);
        }
        var current = authService.getCurrentPrincipal();
        shell.add(new AppHeader(current == null ? principal : current, this::handleUserMenu), BorderLayout.NORTH);
        shell.revalidate();
        shell.repaint();
    }

    private void configurePatientContext() {
        contextSidebar.setSection("Patients");
        contextSidebar.clearActions();
        if (patientsView.canCreate()) {
            contextSidebar.addAction("Nouveau patient", Theme.Symbol.ADD, this::addPatient);
        }
        contextSidebar.addAction("Actualiser la liste", Theme.Symbol.REFRESH, patientsView::refresh);
    }

    private void configureBackContext() {
        contextSidebar.setSection("Navigation");
        contextSidebar.clearActions();
        contextSidebar.addAction("Retour à la liste", Theme.Symbol.BACK, this::showPatients);
    }

    private void handleUserMenu(String action) {
        if ("PROFILE".equals(action)) {
            showCurrentProfile();
        } else if ("LOGOUT".equals(action)) {
            logout();
        }
    }

    private void expireSession() {
        Alert.info(this, "Session expirée après 30 minutes d’inactivité.");
        logout();
    }

    private void logout() {
        sessionTimer.stop();
        authService.logout();
        dispose();
        var loginController = ApplicationContext.getInstance().getBean(LoginController.class);
        if (loginController != null) {
            loginController.showLoginView();
        }
    }

    private String errorMessage(RuntimeException exception, String fallback) {
        var message = exception.getMessage();
        return (message == null || message.isBlank()) ? fallback : message;
    }

    @Override
    public void dispose() {
        if (sessionTimer != null) {
            sessionTimer.stop();
        }
        super.dispose();
    }
}