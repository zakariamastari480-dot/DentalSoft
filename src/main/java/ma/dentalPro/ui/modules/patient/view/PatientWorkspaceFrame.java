package ma.dentalPro.ui.modules.patient.view;

import java.awt.*;
import java.lang.reflect.Method;
import java.sql.Connection;
import java.time.LocalDate;
import java.util.List;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import ma.dentalPro.config.ApplicationContext;
import ma.dentalPro.domain.enums.RoleType;
import ma.dentalPro.domain.ordonnances.Ordonnance;
import ma.dentalPro.dto.patient.response.AntecedentDto;
import ma.dentalPro.dto.patient.response.PatientPageDto;
import ma.dentalPro.dto.security.authentication.UserPrincipal;
import ma.dentalPro.service.ordonnance.OrdonnanceService;
import ma.dentalPro.service.security.authentication.api.AuthService;
import ma.dentalPro.ui.billing.BillingModulePanel;
import ma.dentalPro.ui.billing.MainBillingFrame;
import ma.dentalPro.ui.modules.authentication.controller.api.LoginController;
import ma.dentalPro.ui.modules.authentication.view.CurrentUserProfilePanel;
import ma.dentalPro.ui.modules.consultation.ConsultationModuleLauncher;
import ma.dentalPro.ui.modules.patient.controller.api.PatientController;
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
    private static final String FACTURES = "FACTURES";
    private static final String ORDONNANCES = "ORDONNANCES";
    private final PatientController controller;
    private final OrdonnanceService ordonnanceService;
    private final UserPrincipal principal;
    private final AuthService authService;
    private final CardLayout cards = new CardLayout();
    private final JPanel content = new JPanel(cards);
    private final ContextSidebar contextSidebar = new ContextSidebar();
    private final PatientsView patientsView;
    private final BillingModulePanel billingModulePanel;
    private final AppSidebar sidebar;
    private final javax.swing.Timer sessionTimer;
    private DefaultTableModel ordonnancesModel;

    public PatientWorkspaceFrame(PatientController controller, UserPrincipal principal) {
        this.controller = controller;
        this.principal = principal;
        this.authService = ApplicationContext.getInstance().getBean(AuthService.class);
        this.ordonnanceService = ApplicationContext.getInstance().getBean(OrdonnanceService.class);
        setTitle("DentalPro — Espace de gestion");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(1120, 700));
        setExtendedState(JFrame.MAXIMIZED_BOTH);

        patientsView = new PatientsView(principal, this);
        billingModulePanel = new BillingModulePanel(MainBillingFrame::openConnection);
        content.setBackground(Theme.BACKGROUND);
        content.add(patientsView, PATIENTS);
        content.add(billingModulePanel, FACTURES);
        content.add(buildOrdonnancesPanel(), ORDONNANCES);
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
        // Remplacer par le constructeur à 5 arguments uniquement s'il existe déjà dans MedicalRecordPanel
        showPage("RECORD", new MedicalRecordPanel(patient, this::showPatients,
                () -> editMedicalRecord(patientId), ordonnanceService));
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
            case "CONSULTATIONS" -> openConsultationsModule();
            case FACTURES -> showFactures();
            case ORDONNANCES -> showOrdonnances();
            case "PROFILE" -> showCurrentProfile();
            default -> showPatients();
        }
    }

    private void openConsultationsModule() {
        boolean estMedecin = principal != null && principal.role() == RoleType.MEDECIN;
        Connection conn = resoudreConnexionDepuisContext(ApplicationContext.getInstance());
        ConsultationModuleLauncher.ouvrirFenetreModule(conn, estMedecin);
    }

    private Connection resoudreConnexionDepuisContext(ApplicationContext context) {
        if (context == null) {
            return null;
        }
        String[] candidats = {"getConnection", "getDbConnection", "getDataSourceConnection"};
        for (String nomMethode : candidats) {
            try {
                Method m = context.getClass().getMethod(nomMethode);
                Object res = m.invoke(context);
                if (res instanceof Connection c) {
                    return c;
                }
            } catch (ReflectiveOperationException ignored) {
                // Essaie le nom suivant
            }
        }
        try {
            Method getBean = context.getClass().getMethod("getBean", Class.class);
            Object bean = getBean.invoke(context, Connection.class);
            if (bean instanceof Connection c) {
                return c;
            }
        } catch (ReflectiveOperationException ignored) {
            // Aucune connexion exposée directement sous ce nom
        }
        return null;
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

    private void showFactures() {
        billingModulePanel.refreshAllAsync();
        cards.show(content, FACTURES);
        sidebar.select(FACTURES);
        configureBillingContext();
    }

    private void showOrdonnances() {
        reloadOrdonnances();
        cards.show(content, ORDONNANCES);
        sidebar.select(ORDONNANCES);
        configureOrdonnancesContext();
        content.revalidate();
        content.repaint();
    }

    private void reloadOrdonnances() {
        if (ordonnancesModel == null) return;
        ordonnancesModel.setRowCount(0);
        try {
            List<Ordonnance> items = ordonnanceService.listerTout();
            for (Ordonnance o : items) {
                ordonnancesModel.addRow(new Object[]{
                        o.getId(), o.getConsultationId(), o.getMedecinId(),
                        o.getReference(), o.getDateEmission(), o.isValidee()
                });
            }
        } catch (Exception ex) {
            Alert.error(this, errorMessage(ex, "Erreur lors du chargement des ordonnances."));
        }
    }

    private void configureOrdonnancesContext() {
        var add = Theme.actionButton("Nouvelle ordonnance", Theme.Symbol.ADD, true);
        var refresh = Theme.actionButton("Actualiser", Theme.Symbol.REFRESH, false);
        var back = Theme.actionButton("Retour aux patients", Theme.Symbol.BACK, false);
        add.addActionListener(e -> openAddOrdonnanceDialog());
        refresh.addActionListener(e -> reloadOrdonnances());
        back.addActionListener(e -> showPatients());
        contextSidebar.setActions(add, refresh, back);
        contextSidebar.setVisible(true);
    }

    private JPanel buildOrdonnancesPanel() {
        var panel = new JPanel(new BorderLayout(12, 12));
        panel.setBackground(Theme.BACKGROUND);
        panel.setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));

        var title = new JLabel("Ordonnances");
        title.setFont(Theme.font(Font.BOLD, 22));
        panel.add(title, BorderLayout.NORTH);

        String[] cols = {"ID", "Consultation ID", "Médecin ID", "Référence", "Date émission", "Validée"};
        ordonnancesModel = new DefaultTableModel(cols, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        var table = new JTable(ordonnancesModel);
        panel.add(new JScrollPane(table), BorderLayout.CENTER);

        var bottom = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        bottom.setOpaque(false);
        var reloadBtn = Theme.actionButton("Charger la liste", Theme.Symbol.REFRESH, false);
        var deleteBtn = Theme.actionButton("Supprimer sélection", Theme.Symbol.BACK, false);
        bottom.add(reloadBtn);
        bottom.add(deleteBtn);
        panel.add(bottom, BorderLayout.SOUTH);

        reloadBtn.addActionListener(e -> reloadOrdonnances());
        deleteBtn.addActionListener(e -> {
            int row = table.getSelectedRow();
            if (row < 0) return;
            Long id = (Long) ordonnancesModel.getValueAt(row, 0);
            try {
                ordonnanceService.supprimer(id);
                reloadOrdonnances();
            } catch (Exception ex) {
                Alert.error(this, errorMessage(ex, "Erreur lors de la suppression."));
            }
        });

        reloadOrdonnances();
        return panel;
    }

    private void openAddOrdonnanceDialog() {
        var consultationTxt = new JTextField();
        var medTxt = new JTextField();
        var refTxt = new JTextField();
        var dateTxt = new JTextField(LocalDate.now().toString());
        var valideeCheck = new JCheckBox("Validée", false);

        Object[] fields = {
                "Consultation ID:", consultationTxt,
                "Médecin ID:", medTxt,
                "Référence:", refTxt,
                "Date émission (YYYY-MM-DD):", dateTxt,
                valideeCheck
        };
        int res = JOptionPane.showConfirmDialog(this, fields, "Nouvelle ordonnance", JOptionPane.OK_CANCEL_OPTION);
        if (res != JOptionPane.OK_OPTION) return;

        try {
            var o = new Ordonnance();
            o.setConsultationId(Long.parseLong(consultationTxt.getText().trim()));
            o.setMedecinId(Long.parseLong(medTxt.getText().trim()));
            o.setReference(refTxt.getText().trim());
            String rawDate = dateTxt.getText().trim();
            o.setDateEmission(rawDate.isEmpty() ? LocalDate.now() : LocalDate.parse(rawDate));
            o.setValidee(valideeCheck.isSelected());
            ordonnanceService.ajouter(o);
            showOrdonnances();
        } catch (Exception ex) {
            Alert.error(this, errorMessage(ex, "Impossible d'ajouter l'ordonnance."));
        }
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

    private void configureBillingContext() {
        var refresh = Theme.actionButton("Actualiser", Theme.Symbol.REFRESH, true);
        var back = Theme.actionButton("Retour aux patients", Theme.Symbol.BACK, false);
        refresh.addActionListener(e -> billingModulePanel.refreshAllAsync());
        back.addActionListener(e -> showPatients());
        contextSidebar.setActions(refresh, back);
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