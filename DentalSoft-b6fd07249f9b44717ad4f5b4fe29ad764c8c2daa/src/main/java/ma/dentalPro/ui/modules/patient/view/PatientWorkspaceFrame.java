package ma.dentalPro.ui.modules.patient.view;

import java.awt.*;
import java.util.List;
import javax.swing.*;
import ma.dentalPro.config.ApplicationContext;
import ma.dentalPro.domain.Medicament;
import ma.dentalPro.domain.enums.RoleType;
import ma.dentalPro.dto.patient.response.AntecedentDto;
import ma.dentalPro.dto.patient.response.PatientPageDto;
import ma.dentalPro.dto.security.authentication.UserPrincipal;
import ma.dentalPro.service.security.authentication.api.AuthService;
import ma.dentalPro.ui.modules.authentication.controller.api.LoginController;
import ma.dentalPro.ui.modules.authentication.view.CurrentUserProfilePanel;
import ma.dentalPro.ui.modules.patient.controller.api.PatientController;
import ma.dentalPro.ui.modules.patient.controller.impl.PatientControllerImpl;
import ma.dentalPro.ui.modules.patient.view.dialog.MedicamentFormDialog;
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
    private final PatientController controller;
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
        MedicalRecordPanel panel = createMedicalRecordPanel(patient, patientId);
        showPage("RECORD", panel);
        configureBackContext();
    }

    private MedicalRecordPanel createMedicalRecordPanel(
            ma.dentalPro.dto.patient.response.PatientDetailsDto patient,
            long patientId
    ) {
        // Essaye d'abord un constructeur acceptant le controller si présent
        if (controller instanceof PatientControllerImpl impl) {
            for (var ctor : MedicalRecordPanel.class.getConstructors()) {
                var params = ctor.getParameterTypes();
                if (params.length == 4 && PatientController.class.isAssignableFrom(params[3])) {
                    try {
                        return (MedicalRecordPanel) ctor.newInstance(
                                patient,
                                (Runnable) this::showPatients,
                                (Runnable) () -> editMedicalRecord(patientId),
                                impl
                        );
                    } catch (ReflectiveOperationException ignored) {
                    }
                }
            }
        }
        return new MedicalRecordPanel(patient, this::showPatients, () -> editMedicalRecord(patientId));
    }

    private void showStockCatalog() {
        PatientControllerImpl impl = (controller instanceof PatientControllerImpl p) ? p : null;

        StockCrudPanel<Medicament> medPanel = new StockCrudPanel<>(
                new String[]{"ID", "Nom commercial", "Molécule", "Dosage", "Forme", "Actif"},
                () -> impl != null ? impl.getAllMedicaments() : List.of(),
                m -> new Object[]{m.getIdMedicament(), m.getNomCommercial(),
                        m.getMolecule(), m.getDosage(), m.getForme(), m.isActif()},
                ignored -> {
                    var dlg = new MedicamentFormDialog<>(this, Medicament.class, null);
                    dlg.setVisible(true);
                    Medicament created = dlg.getResult();
                    if (created != null) {
                        Alert.info(this, "Médicament prêt : " + formatMedicament(created));
                    }
                    return created;
                },
                selected -> {
                    var dlg = new MedicamentFormDialog<>(this, Medicament.class, selected);
                    dlg.setVisible(true);
                    Medicament updated = dlg.getResult();
                    if (updated != null) {
                        Alert.info(this, "Médicament mis à jour : " + formatMedicament(updated));
                    }
                    return updated;
                }
        );

        var panel = new JPanel(new BorderLayout(0, 8));
        panel.setBackground(Theme.BACKGROUND);
        panel.add(medPanel, BorderLayout.CENTER);
        showPage("STOCK_CATALOG", panel);
        configureBackContext();
    }

    private String formatMedicament(Medicament m) {
        String nom = m.getNomCommercial() != null ? m.getNomCommercial() : "";
        String dosage = m.getDosage() != null ? " " + m.getDosage() : "";
        return (nom + dosage).isBlank() ? ("ID #" + m.getIdMedicament()) : (nom + dosage).trim();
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
        var stock = Theme.actionButton("Médicaments", Theme.Symbol.REFRESH, false);
        var refresh = Theme.actionButton("Actualiser la liste", Theme.Symbol.REFRESH, false);
        add.addActionListener(e -> addPatient());
        antecedents.addActionListener(e -> showAntecedents());
        stock.addActionListener(e -> showStockCatalog());
        refresh.addActionListener(e -> patientsView.refresh());
        contextSidebar.setActions(add, antecedents, stock, refresh);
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
}