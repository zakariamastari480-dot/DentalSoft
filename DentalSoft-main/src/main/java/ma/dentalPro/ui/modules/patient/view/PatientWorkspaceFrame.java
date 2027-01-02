package ma.dentalPro.ui.modules.patient.view;

import java.awt.*;
import javax.swing.*;
import ma.dentalPro.config.ApplicationContext;
import ma.dentalPro.domain.enums.RoleType;
import ma.dentalPro.dto.patient.request.DossierAntecedentAddRequest;
import ma.dentalPro.dto.patient.response.AntecedentDto;
import ma.dentalPro.dto.patient.response.DossierAntecedentDto;
import ma.dentalPro.dto.patient.response.MutuelleDto;
import ma.dentalPro.dto.patient.response.PatientPageDto;
import ma.dentalPro.dto.security.authentication.UserPrincipal;
import ma.dentalPro.service.security.authentication.api.AuthService;
import ma.dentalPro.service.shared.security.AccessControl;
import ma.dentalPro.ui.modules.authentication.controller.api.LoginController;
import ma.dentalPro.ui.modules.authentication.view.CurrentUserProfilePanel;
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
    private final PatientController controller;
    private final UserPrincipal principal;
    private final AuthService authService;
    private final CardLayout cards = new CardLayout();
    private final JPanel content = new JPanel(cards);
    private final java.util.Map<String, JPanel> pages = new java.util.HashMap<>();
    private MedicalRecordPanel recordPanel;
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

    @Override public PatientPageDto loadPage(int page, String search,
                                             ma.dentalPro.dto.patient.request.PatientSortField sortField,
                                             ma.dentalPro.dto.patient.request.SortDirection direction,
                                             ma.dentalPro.dto.patient.request.PatientGroupField groupField,
                                             ma.dentalPro.dto.patient.request.PatientStatusFilter statut) {
        return controller.loadPage(page, search, sortField, direction, groupField, statut);
    }

    @Override public PatientPageDto search(ma.dentalPro.dto.patient.request.PatientSearchRequest request) {
        return controller.search(request);
    }

    @Override public void addPatient() {
        try {
            var doctorId = principal.role() == RoleType.MEDECIN ? principal.id() : null;
            var form = PatientFormPanel.create(
                    doctorId,
                    controller.getAntecedentsDisponibles(),
                    controller.getMutuelles(),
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
                controller.getMutuelles(),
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

    @Override public void archivePatient(long patientId) {
        try {
            var patient = controller.findById(patientId);
            if (!Alert.confirm(this, "Archiver le patient « " + patient.nomComplet()
                    + " » ? Son dossier médical est conservé et il pourra être désarchivé.")) return;
            controller.archive(patientId);
            Alert.success(this, "Le patient « " + patient.nomComplet() + " » a été archivé.");
            patientsView.refresh();
        } catch (RuntimeException exception) {
            Alert.error(this, errorMessage(exception, "Impossible d'archiver ce patient."));
        }
    }

    @Override public void unarchivePatient(long patientId) {
        try {
            var patient = controller.findById(patientId);
            if (!Alert.confirm(this, "Désarchiver le patient « " + patient.nomComplet() + " » ?")) return;
            controller.unarchive(patientId);
            Alert.success(this, "Le patient « " + patient.nomComplet() + " » est de nouveau actif.");
            patientsView.refresh();
        } catch (RuntimeException exception) {
            Alert.error(this, errorMessage(exception, "Impossible de désarchiver ce patient."));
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
        var cliniqueAutorise = cliniqueAutorise();
        var antecedents = cliniqueAutorise ? controller.getDossierAntecedents(patientId) : null;
        java.util.function.Consumer<DossierAntecedentDto> modifier =
                cliniqueAutorise ? item -> editDossierAntecedent(patientId, item) : null;
        Runnable ajouter =
                cliniqueAutorise ? () -> addDossierAntecedent(patientId, antecedents) : null;
        recordPanel = new MedicalRecordPanel(patient, antecedents, this::showPatients,
                () -> editMedicalRecord(patientId),
                modifier, ajouter,
                buildExtraTabs(patientId, patient.archive()));
        showPage("RECORD", recordPanel);
        configureBackContext();
    }

    /** Médecin et administrateur : accès complet aux données cliniques ; secrétaire : non. */
    private boolean cliniqueAutorise() {
        return ApplicationContext.getInstance().getBean(AccessControl.class).canAccessClinicalData();
    }

    /** Onglets « Documents et radios » (tous les rôles) et « Historique » (médecin et secrétaire). */
    private java.util.List<MedicalRecordPanel.ExtraTab> buildExtraTabs(long patientId, boolean archive) {
        var tabs = new java.util.ArrayList<MedicalRecordPanel.ExtraTab>();
        if (cliniqueAutorise()) {
            tabs.add(new MedicalRecordPanel.ExtraTab("Documents et radios", Theme.Symbol.DOSSIER,
                    new DocumentsPanel(controller, patientId, archive), false));
        }
        tabs.add(new MedicalRecordPanel.ExtraTab("Mutuelle", Theme.Symbol.INSURANCE,
                buildMutuellePanel(patientId), false));
        if (principal.role() == RoleType.MEDECIN || principal.role() == RoleType.SECRETAIRE) {
            tabs.add(new MedicalRecordPanel.ExtraTab("Historique", Theme.Symbol.CLOCK,
                    new HistoriquePanel(controller, patientId), true));
        }
        return tabs;
    }

    private MutuellePanel buildMutuellePanel(long patientId) {
        return new MutuellePanel(controller.findById(patientId), controller.getMutuelles(),
                new MutuellePanel.Actions() {
                    @Override public void attach(MutuelleDto item, String numero) {
                        changeMutuelle(patientId,
                                () -> controller.attachMutuelle(patientId, item.id(), numero));
                    }
                    @Override public void detach() {
                        if (!Alert.confirm(PatientWorkspaceFrame.this,
                                "Détacher la mutuelle de ce patient ? Le numéro d'assurance sera effacé.")) return;
                        changeMutuelle(patientId, () -> controller.detachMutuelle(patientId));
                    }
                    @Override public void create() {
                        MutuelleFormDialog.show(PatientWorkspaceFrame.this, null, item -> {
                            controller.saveMutuelle(item);
                            refreshMutuelleTab(patientId);
                        });
                    }
                    @Override public void edit(MutuelleDto item) {
                        MutuelleFormDialog.show(PatientWorkspaceFrame.this, item, updated -> {
                            controller.updateMutuelle(updated);
                            refreshMutuelleTab(patientId);
                        });
                    }
                    @Override public void delete(MutuelleDto item) {
                        if (!Alert.confirm(PatientWorkspaceFrame.this,
                                "Supprimer définitivement la mutuelle « " + item.nom()
                                        + " » du référentiel ?")) return;
                        changeMutuelle(patientId, () -> controller.deleteMutuelle(item.id()));
                    }
                });
    }

    private void changeMutuelle(long patientId, Runnable action) {
        try {
            action.run();
            refreshMutuelleTab(patientId);
        } catch (RuntimeException exception) {
            Alert.error(this, errorMessage(exception, "Impossible d'effectuer cette opération."));
        }
    }

    /** Recharge le dossier (profil compris) et reste sur l'onglet « Mutuelle ». */
    private void refreshMutuelleTab(long patientId) {
        showMedicalRecord(patientId);
        recordPanel.selectTab("Mutuelle");
    }

    /** Ajoute au dossier un antécédent du référentiel qui n'y figure pas encore. */
    private void addDossierAntecedent(long patientId, java.util.List<DossierAntecedentDto> existants) {
        var dejaPresents = existants.stream()
                .map(item -> item.antecedent().id())
                .collect(java.util.stream.Collectors.toSet());
        var disponibles = controller.getAntecedentsDisponibles().stream()
                .filter(antecedent -> !dejaPresents.contains(antecedent.id()))
                .toList();
        if (disponibles.isEmpty()) {
            Alert.info(this, "Tous les antécédents actifs figurent déjà dans ce dossier.");
            return;
        }
        DossierAntecedentAddDialog.show(this, disponibles, (idAntecedent, niveau, commentaire) -> {
            try {
                controller.addDossierAntecedent(
                        new DossierAntecedentAddRequest(patientId, idAntecedent, niveau, commentaire));
                showMedicalRecord(patientId);
            } catch (RuntimeException exception) {
                Alert.error(this, errorMessage(exception,
                        "Impossible d'ajouter cet antécédent au dossier."));
            }
        });
    }

    private void editDossierAntecedent(long patientId,
                                       ma.dentalPro.dto.patient.response.DossierAntecedentDto item) {
        DossierAntecedentFormDialog.show(this, item, request -> {
            try {
                controller.updateDossierAntecedent(request);
                showMedicalRecord(patientId);
            } catch (RuntimeException exception) {
                Alert.error(this, errorMessage(exception,
                        "Impossible de modifier cet antécédent du dossier."));
            }
        });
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
            @Override public java.util.List<AntecedentDto> load() {
                return controller.getAllAntecedents();
            }
            @Override public void add() {
                AntecedentFormDialog.show(PatientWorkspaceFrame.this, null, item -> {
                    try {
                        controller.saveAntecedent(item);
                        showAntecedents();
                    } catch (RuntimeException exception) {
                        Alert.error(PatientWorkspaceFrame.this, errorMessage(exception,
                                "Impossible d'ajouter cet antécédent."));
                    }
                });
            }
            @Override public void edit(AntecedentDto item) {
                AntecedentFormDialog.show(PatientWorkspaceFrame.this, item, updated -> {
                    try {
                        controller.updateAntecedent(updated);
                        showAntecedents();
                    } catch (RuntimeException exception) {
                        Alert.error(PatientWorkspaceFrame.this, errorMessage(exception,
                                "Impossible de modifier cet antécédent."));
                    }
                });
            }
            @Override public void delete(AntecedentDto item) {
                if (!Alert.confirm(PatientWorkspaceFrame.this,
                        "Supprimer l'antécédent « " + item.libelle() + " » ?")) return;
                try {
                    controller.deleteAntecedent(item.id());
                    showAntecedents();
                } catch (RuntimeException exception) {
                    Alert.error(PatientWorkspaceFrame.this, errorMessage(exception,
                            "Impossible de supprimer cet antécédent."));
                }
            }
            @Override public void back() { showPatients(); }
        });
        showPage("ANTECEDENTS", view);
        configureBackContext();
    }

    private void showMutuelles() {
        var view = new MutuellesView(new MutuellesView.Actions() {
            @Override public java.util.List<MutuelleDto> load() {
                return controller.getMutuelles();
            }
            @Override public void add() {
                MutuelleFormDialog.show(PatientWorkspaceFrame.this, null,
                        item -> { controller.saveMutuelle(item); showMutuelles(); });
            }
            @Override public void edit(MutuelleDto item) {
                MutuelleFormDialog.show(PatientWorkspaceFrame.this, item,
                        updated -> { controller.updateMutuelle(updated); showMutuelles(); });
            }
            @Override public void delete(MutuelleDto item) {
                if (!Alert.confirm(PatientWorkspaceFrame.this,
                        "Supprimer la mutuelle « " + item.nom() + " » ?")) return;
                try {
                    controller.deleteMutuelle(item.id());
                    showMutuelles();
                } catch (RuntimeException exception) {
                    Alert.error(PatientWorkspaceFrame.this, errorMessage(exception,
                            "Impossible de supprimer cette mutuelle."));
                }
            }
            @Override public void back() { showPatients(); }
        });
        showPage("MUTUELLES", view);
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
        var mutuelles = Theme.actionButton("Gérer les mutuelles", Theme.Symbol.INSURANCE, false);
        var refresh = Theme.actionButton("Actualiser la liste", Theme.Symbol.REFRESH, false);
        add.addActionListener(e -> addPatient());
        antecedents.addActionListener(e -> showAntecedents());
        mutuelles.addActionListener(e -> showMutuelles());
        refresh.addActionListener(e -> patientsView.refresh());
        if (cliniqueAutorise()) {
            contextSidebar.setActions(add, antecedents, mutuelles, refresh);
        } else {
            // la secrétaire ne gère pas le référentiel des antécédents (BF-12)
            contextSidebar.setActions(add, mutuelles, refresh);
        }
        contextSidebar.setVisible(true);
    }

    private void configureBackContext() {
        var back = Theme.actionButton("Retour aux patients", Theme.Symbol.BACK, false);
        back.addActionListener(e -> showPatients());
        contextSidebar.setActions(back);
    }

    private void showPage(String name, JPanel panel) {
        // retire l'ancienne version de la page, sinon elle peut rester affichée par-dessus
        var previous = pages.put(name, panel);
        if (previous != null && previous != panel) content.remove(previous);
        if (panel != patientsView) content.add(panel, name);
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