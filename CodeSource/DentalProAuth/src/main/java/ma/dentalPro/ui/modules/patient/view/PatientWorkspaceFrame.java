package ma.dentalPro.ui.modules.patient.view;

import java.awt.*;
import javax.swing.*;
<<<<<<< HEAD
import javafx.application.Platform;
import javafx.embed.swing.JFXPanel;
import javafx.scene.Scene;
import ma.dentalPro.config.ApplicationContext;
import ma.dentalPro.domain.cabinet.Cabinet;
=======
import ma.dentalPro.config.ApplicationContext;
>>>>>>> 5a750d599c03c6af8a1d381523c14a17a381fd8e
import ma.dentalPro.domain.enums.RoleType;
import ma.dentalPro.dto.patient.response.AntecedentDto;
import ma.dentalPro.dto.patient.response.PatientPageDto;
import ma.dentalPro.dto.security.authentication.UserPrincipal;
<<<<<<< HEAD
import ma.dentalPro.service.api.rdv.RdvService;
=======
>>>>>>> 5a750d599c03c6af8a1d381523c14a17a381fd8e
import ma.dentalPro.service.security.authentication.api.AuthService;
import ma.dentalPro.ui.modules.authentication.controller.api.LoginController;
import ma.dentalPro.ui.modules.authentication.view.CurrentUserProfilePanel;
import ma.dentalPro.ui.modules.patient.controller.api.PatientController;
<<<<<<< HEAD
import ma.dentalPro.ui.rdv.CalendarFxAgendaView;
import ma.dentalPro.ui.rdv.FileAttentePanel;
=======
>>>>>>> 5a750d599c03c6af8a1d381523c14a17a381fd8e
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
<<<<<<< HEAD
    private static final String AGENDA = "AGENDA";
    private static final String FILE_ATTENTE = "FILE_ATTENTE";
    private static final String CABINET = "CABINET";

=======
>>>>>>> 5a750d599c03c6af8a1d381523c14a17a381fd8e
    private final PatientController controller;
    private final UserPrincipal principal;
    private final AuthService authService;
    private final CardLayout cards = new CardLayout();
    private final JPanel content = new JPanel(cards);
    private final ContextSidebar contextSidebar = new ContextSidebar();
    private final PatientsView patientsView;
    private final AppSidebar sidebar;
    private final javax.swing.Timer sessionTimer;

<<<<<<< HEAD
    private JPanel agendaPanel;
    private CalendarFxAgendaView agendaFxView;
    private FileAttentePanel fileAttentePanel;
    private JPanel cabinetPanel;
    private final Cabinet currentCabinet = new Cabinet(1L, "Cabinet Dentaire DentalPro", "Rabat");

=======
>>>>>>> 5a750d599c03c6af8a1d381523c14a17a381fd8e
    public PatientWorkspaceFrame(PatientController controller, UserPrincipal principal) {
        this.controller = controller;
        this.principal = principal;
        this.authService = ApplicationContext.getInstance().getBean(AuthService.class);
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
        sidebar = new AppSidebar(this::navigateMain);
        shell.add(sidebar, BorderLayout.WEST);
        shell.add(content, BorderLayout.CENTER);
        shell.add(contextSidebar, BorderLayout.EAST);
        shell.add(new AppFooter(), BorderLayout.SOUTH);
        setContentPane(shell);
        configurePatientContext();
        sessionTimer = new javax.swing.Timer(30 * 60_000,
                event -> expireSession());
        sessionTimer.setRepeats(false);
        sessionTimer.start();
    }

    @Override public PatientPageDto loadPage(int page, String search) {
        return controller.loadPage(page, search);
    }

    @Override public PatientPageDto loadPage(int page, String search,
<<<<<<< HEAD
                                             ma.dentalPro.dto.patient.request.PatientSortField sortField,
                                             ma.dentalPro.dto.patient.request.SortDirection direction,
                                             ma.dentalPro.dto.patient.request.PatientGroupField groupField) {
=======
                                              ma.dentalPro.dto.patient.request.PatientSortField sortField,
                                              ma.dentalPro.dto.patient.request.SortDirection direction,
                                              ma.dentalPro.dto.patient.request.PatientGroupField groupField) {
>>>>>>> 5a750d599c03c6af8a1d381523c14a17a381fd8e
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
        showPage("RECORD", new MedicalRecordPanel(patient, this::showPatients,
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
<<<<<<< HEAD
            case AGENDA -> showAgenda();
            case FILE_ATTENTE -> showFileAttente();
            case CABINET -> showCabinet();
=======
>>>>>>> 5a750d599c03c6af8a1d381523c14a17a381fd8e
            case "PROFILE" -> showCurrentProfile();
            default -> showPatients();
        }
    }

<<<<<<< HEAD
    private RdvService resolveRdvService() {
        try {
            return ApplicationContext.getInstance().getBean(RdvService.class);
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
                agendaFxView = new CalendarFxAgendaView(rdvService);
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
            fileAttentePanel.setBackground(Theme.SURFACE);
            content.add(fileAttentePanel, FILE_ATTENTE);
        }
        cards.show(content, FILE_ATTENTE);
        sidebar.select(FILE_ATTENTE);
        configureModuleContext(FILE_ATTENTE);
    }

    private void showCabinet() {
        if (cabinetPanel == null) {
            cabinetPanel = buildCabinetPanel();
            content.add(cabinetPanel, CABINET);
        }
        cards.show(content, CABINET);
        sidebar.select(CABINET);
        configureModuleContext(CABINET);
    }

    private JPanel buildCabinetPanel() {
        JPanel wrapper = new JPanel(new BorderLayout(Theme.SPACE_MD, Theme.SPACE_MD));
        wrapper.setBackground(Theme.BACKGROUND);
        wrapper.setBorder(BorderFactory.createEmptyBorder(Theme.SPACE_MD, Theme.SPACE_MD, Theme.SPACE_MD, Theme.SPACE_MD));

        JPanel card = new JPanel(new GridLayout(0, 1, Theme.SPACE_SM, Theme.SPACE_SM));
        card.setBackground(Theme.SURFACE);
        card.setBorder(Theme.cardBorder());

        JLabel title = new JLabel("Informations du Cabinet");
        title.setFont(Theme.font(Font.BOLD, 22));
        title.setForeground(Theme.PRIMARY);

        JTextField txtNom = new JTextField(currentCabinet.getNom() != null ? currentCabinet.getNom() : "");
        txtNom.setFont(Theme.fieldFont());

        JTextField txtAdresse = new JTextField(currentCabinet.getAdresse() != null ? currentCabinet.getAdresse() : "");
        txtAdresse.setFont(Theme.fieldFont());

        JButton btnSave = Theme.actionButton("Enregistrer le cabinet", Theme.Symbol.SAVE, true);
        btnSave.addActionListener(e -> {
            currentCabinet.setNom(txtNom.getText().trim());
            currentCabinet.setAdresse(txtAdresse.getText().trim());
            Alert.info(this, "Informations du cabinet mises à jour : " + currentCabinet.getNom());
        });

        card.add(title);
        card.add(new JLabel("Nom du cabinet :"));
        card.add(txtNom);
        card.add(new JLabel("Adresse :"));
        card.add(txtAdresse);
        card.add(btnSave);

        wrapper.add(card, BorderLayout.NORTH);
        return wrapper;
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

=======
>>>>>>> 5a750d599c03c6af8a1d381523c14a17a381fd8e
    private void handleUserMenu(String command) {
        if ("LOGOUT".equals(command)) logout();
        else navigateMain(command);
    }

    private void showPatients() {
        patientsView.refresh();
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
<<<<<<< HEAD
}
=======
}
>>>>>>> 5a750d599c03c6af8a1d381523c14a17a381fd8e
