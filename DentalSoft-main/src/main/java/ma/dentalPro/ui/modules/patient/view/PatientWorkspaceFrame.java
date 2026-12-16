package ma.dentalPro.ui.modules.patient.view;

import java.awt.*;
import java.util.List;
import javax.swing.*;
import ma.dentalPro.config.ApplicationContext;
import ma.dentalPro.domain.enums.RoleType;
import ma.dentalPro.dto.patient.response.AntecedentDto;
import ma.dentalPro.dto.patient.response.PatientPageDto;
import ma.dentalPro.dto.security.authentication.UserPrincipal;
import ma.dentalPro.service.security.authentication.api.AuthService;
import ma.dentalPro.ui.modules.authentication.controller.api.LoginController;
import ma.dentalPro.ui.modules.authentication.view.CurrentUserProfilePanel;
import ma.dentalPro.ui.modules.medicament.controller.MedicamentController;
import ma.dentalPro.ui.modules.medicament.view.MedicamentView;
import ma.dentalPro.ui.modules.patient.controller.api.PatientController;
import ma.dentalPro.ui.modules.supplier.controller.SupplierController;
import ma.dentalPro.ui.modules.supplier.view.SupplierView;
import ma.dentalPro.ui.view.palette.Theme;
import ma.dentalPro.ui.view.palette.alert.Alert;
import ma.dentalPro.ui.view.palette.layout.AppFooter;
import ma.dentalPro.ui.view.palette.layout.AppHeader;
import ma.dentalPro.ui.view.palette.layout.AppSidebar;
import ma.dentalPro.ui.view.palette.layout.ContextSidebar;

/**
 * Shell plein ecran de DentalPro. Le header, les barres laterales et le footer
 * restent fixes tandis que la page metier centrale est remplacee.
 */
public class PatientWorkspaceFrame extends JFrame implements PatientsView.Actions {
    private static final String PATIENTS = "PATIENTS";
    private static final String SUPPLIERS = "SUPPLIERS";
    private static final String MEDICAMENTS = "MEDICAMENTS";

    private final PatientController controller;
    private final SupplierController supplierController;
    private final UserPrincipal principal;
    private final AuthService authService;
    private final CardLayout cards = new CardLayout();
    private final JPanel content = new JPanel(cards);
    private final ContextSidebar contextSidebar = new ContextSidebar();
    private final PatientsView patientsView;
    private final AppSidebar sidebar;
    private final javax.swing.Timer sessionTimer;

    public PatientWorkspaceFrame(PatientController controller, UserPrincipal principal) {
        this.controller = controller;
        this.supplierController = ApplicationContext.getInstance().getBean(SupplierController.class);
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
                        notifyPatientChange("Creation", created.nomComplet());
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
                    "Impossible d'ouvrir le formulaire d'ajout du patient."));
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
        if (Alert.confirm(this, "Supprimer definitivement ce patient et son dossier ?")) {
            var patient = controller.findById(patientId);
            controller.delete(patientId);
            notifyPatientChange("Suppression", patient.nomComplet());
            patientsView.refresh();
        }
    }

    private void notifyPatientChange(String action, String patientName) {
        Alert.info(this, action + " enregistree pour le patient « " + patientName + " ».");
    }

    @Override public void showDetails(long patientId) {
        showPage("DETAILS", new PatientDetailsPanel(controller.findById(patientId),
                this::showPatients, () -> showMedicalRecord(patientId), () -> editPatient(patientId)));
        configureBackContext();
    }

    @Override public void showMedicalRecord(long patientId) {
        var patient = controller.findById(patientId);
        Object ordonnanceService = resolveBeanSafely("OrdonnanceService");
        Object certificatService = resolveBeanSafely("CertificatService");
        Object medicamentService = resolveBeanSafely("MedicamentService");

        showPage("RECORD", new MedicalRecordPanel(
                patient,
                this::showPatients,
                () -> editMedicalRecord(patientId),
                ordonnanceService,
                certificatService,
                medicamentService
        ));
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
            case SUPPLIERS -> showSuppliers();
            case MEDICAMENTS -> showMedicaments();
            case "PROFILE" -> showCurrentProfile();
            default -> showPatients();
        }
    }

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

    private void showSuppliers() {
        var supplierView = new SupplierView(supplierController);
        showPage(SUPPLIERS, supplierView);
        sidebar.select(SUPPLIERS);
        configureBackContext();
    }

    private void showMedicaments() {
        var view = new MedicamentView();
        Object medicamentService = resolveBeanSafely("MedicamentService");
        new MedicamentController(view, medicamentService);
        showPage(MEDICAMENTS, view);
        configureBackContext();
    }

    private void showAntecedents() {
        var view = new AntecedentsView(new AntecedentsView.Actions() {
            @Override public List<AntecedentDto> load() {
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
                        "Supprimer l'antecedent « " + item.libelle() + " » ?")) {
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
        Alert.warning(this, "Votre session a expire. Veuillez vous reconnecter.");
        authService.logout(); dispose();
        ApplicationContext.getInstance().getBean(LoginController.class).showLoginView();
    }

    private void configurePatientContext() {
        var add = Theme.actionButton("Nouveau patient", Theme.Symbol.ADD, true);
        var antecedents = Theme.actionButton("Gerer les antecedents", Theme.Symbol.ANTECEDENT, false);
        var suppliers = Theme.actionButton("Fournisseurs", Theme.Symbol.ADD, false);
        var medicaments = Theme.actionButton("Medicaments", Theme.Symbol.ADD, false);
        var refresh = Theme.actionButton("Actualiser la liste", Theme.Symbol.REFRESH, false);
        add.addActionListener(e -> addPatient());
        antecedents.addActionListener(e -> showAntecedents());
        suppliers.addActionListener(e -> showSuppliers());
        medicaments.addActionListener(e -> showMedicaments());
        refresh.addActionListener(e -> patientsView.refresh());
        contextSidebar.setActions(add, antecedents, suppliers, medicaments, refresh);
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

    private Object resolveBeanSafely(String simpleClassName) {
        try {
            var ctx = ApplicationContext.getInstance();
            for (var method : ctx.getClass().getMethods()) {
                if (method.getName().equals("getBean") && method.getParameterCount() == 1) {
                    Class<?> paramType = method.getParameterTypes()[0];
                    if (paramType == Class.class) {
                        for (String pkg : List.of(
                                "ma.dentalPro.service.medical." + simpleClassName,
                                "ma.dentalPro.service." + simpleClassName,
                                "ma.dentalPro.service.api." + simpleClassName
                        )) {
                            try {
                                Class<?> targetClass = Class.forName(pkg);
                                Object bean = method.invoke(ctx, targetClass);
                                if (bean != null) {
                                    return bean;
                                }
                            } catch (Exception ignored) {
                            }
                        }
                    }
                }
            }
        } catch (Exception ignored) {
        }
        return null;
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