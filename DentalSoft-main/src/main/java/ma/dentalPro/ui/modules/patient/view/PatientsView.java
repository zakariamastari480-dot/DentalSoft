package ma.dentalPro.ui.modules.patient.view;

import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import javax.swing.*;
import ma.dentalPro.domain.enums.GroupeSanguin;
import ma.dentalPro.domain.enums.Sexe;
import ma.dentalPro.dto.patient.request.PatientGroupField;
import ma.dentalPro.dto.patient.request.PatientSearchRequest;
import ma.dentalPro.dto.patient.request.PatientSortField;
import ma.dentalPro.dto.patient.request.PatientStatusFilter;
import ma.dentalPro.dto.patient.request.SortDirection;
import ma.dentalPro.dto.patient.response.PatientPageDto;
import ma.dentalPro.dto.patient.response.PatientSummaryDto;
import ma.dentalPro.dto.security.authentication.UserPrincipal;
import ma.dentalPro.ui.modules.patient.model.PatientTableModel;
import ma.dentalPro.ui.view.palette.Theme;
import ma.dentalPro.ui.view.palette.alert.Alert;
import ma.dentalPro.ui.view.palette.combos.CustomEnumComboBox;
import ma.dentalPro.ui.view.palette.table.DynamicDataTable;

/** Liste interactive et paginée des patients. */
public class PatientsView extends JPanel {

    public interface Actions {
        PatientPageDto loadPage(int page, String recherche);
        default PatientPageDto loadPage(int page, String recherche, PatientSortField sortField,
                                        SortDirection direction, PatientGroupField groupField) {
            return loadPage(page, recherche);
        }
        void addPatient();
        void editPatient(long patientId);
        default PatientPageDto loadPage(int page, String recherche, PatientSortField sortField,
                                        SortDirection direction, PatientGroupField groupField,
                                        PatientStatusFilter statut) {
            return loadPage(page, recherche, sortField, direction, groupField);
        }
        default PatientPageDto search(PatientSearchRequest request) {
            return loadPage(request.page(), request.recherche(), request.sortField(),
                    request.direction(), request.groupField(), request.statut());
        }
        void archivePatient(long patientId);
        void unarchivePatient(long patientId);
        void showDetails(long patientId);
        void showMedicalRecord(long patientId);
    }

    private static final int PAGE_SIZE = 10;

    private final Actions actions;
    private final PatientTableModel model = new PatientTableModel();
    private final DynamicDataTable dataTable = new DynamicDataTable(model);
    private final JTextField searchField = new JTextField(24);
    private final JLabel pageLabel = new JLabel();
    private final JButton previousButton = Theme.actionButton("Précédent", Theme.Symbol.PREVIOUS, false);
    private final JButton nextButton = Theme.actionButton("Suivant", Theme.Symbol.NEXT, false);
    private final JButton editButton = Theme.actionButton("Modifier", Theme.Symbol.EDIT, false);
    private final JButton archiveButton = Theme.actionButton("Archiver", Theme.Symbol.CLOCK, false);
    private final JButton unarchiveButton = Theme.actionButton("Désarchiver", Theme.Symbol.REFRESH, false);
    private final JButton detailsButton = Theme.actionButton("Voir le profil", Theme.Symbol.DETAILS, false);
    private final JButton recordButton = Theme.actionButton("Dossier médical", Theme.Symbol.DOSSIER, false);
    private final CustomEnumComboBox<PatientSortField> sortField =
            new CustomEnumComboBox<>(PatientSortField.class, "Trier par");
    private final CustomEnumComboBox<SortDirection> sortDirection =
            new CustomEnumComboBox<>(SortDirection.class, "Ordre");
    private final CustomEnumComboBox<PatientGroupField> groupField =
            new CustomEnumComboBox<>(PatientGroupField.class, "Grouper par");
    private final CustomEnumComboBox<PatientStatusFilter> statusFilter =
            new CustomEnumComboBox<>(PatientStatusFilter.class, "Statut");
    private final CustomEnumComboBox<Sexe> sexeFilter =
            new CustomEnumComboBox<>(Sexe.class, "Tous les sexes");
    private final CustomEnumComboBox<GroupeSanguin> groupeSanguinFilter =
            new CustomEnumComboBox<>(GroupeSanguin.class, "Tous les groupes sanguins");
    private boolean adjusting;
    private int page;

    public PatientsView(UserPrincipal principal, Actions actions) {
        this.actions = actions;
        setLayout(new BorderLayout(Theme.SPACE_MD, Theme.SPACE_MD));
        setBackground(Theme.BACKGROUND);
        setBorder(BorderFactory.createEmptyBorder(
                Theme.SPACE_MD, Theme.SPACE_LG, Theme.SPACE_LG, Theme.SPACE_LG));
        sortField.setSelectedEnum(PatientSortField.NOM);
        sortDirection.setSelectedEnum(SortDirection.ASCENDANT);
        groupField.setSelectedEnum(PatientGroupField.AUCUN);
        statusFilter.setLabeler(PatientStatusFilter::libelle);
        statusFilter.setSelectedEnum(PatientStatusFilter.ACTIFS);
        add(buildHeader(principal), BorderLayout.NORTH);
        add(buildTable(), BorderLayout.CENTER);
        add(buildFooter(), BorderLayout.SOUTH);
        refresh();
    }

    public void refresh() {
        var result = actions.search(new PatientSearchRequest(page, PAGE_SIZE,
                searchField.getText(), sortField.getSelectedEnum(),
                sortDirection.getSelectedEnum(), groupField.getSelectedEnum(),
                statusFilter.getSelectedEnum(), sexeFilter.getSelectedEnum(),
                groupeSanguinFilter.getSelectedEnum()));
        page = result.page();
        model.setPatients(result.patients());
        pageLabel.setText("Page " + (page + 1) + " / " + result.totalPages()
                + "  •  " + result.totalElements() + " patient(s)");
        previousButton.setEnabled(page > 0);
        nextButton.setEnabled(page + 1 < result.totalPages());
        updateActions();
    }

    /** Adapte la densité du tableau aux préférences d'affichage. */
    public void setComfortableDensity(boolean comfortable) {
        dataTable.setTargetVisibleRows(comfortable ? 9 : 12);
    }

    private JPanel buildHeader(UserPrincipal principal) {
        var wrapper = new JPanel(new BorderLayout());
        wrapper.setOpaque(false);
        var title = new JLabel("Patients", Theme.symbol(Theme.Symbol.PATIENT, 29, Theme.ACCENT), JLabel.LEFT);
        title.setFont(Theme.titleFont());
        title.setForeground(Theme.TEXT);
        var role = principal.role() == null ? "UTILISATEUR" : principal.role().name();
        var session = new JLabel("Espace " + role + "  •  Gestion et suivi des patients");
        session.setFont(Theme.font(java.awt.Font.BOLD, 15));
        session.setForeground(Theme.PRIMARY);
        wrapper.add(title, BorderLayout.WEST);
        wrapper.add(session, BorderLayout.EAST);

        var tools = new JPanel(new GridLayout(3, 1, 0, Theme.SPACE_XS));
        tools.setOpaque(false);
        var searchLine = new JPanel(new FlowLayout(FlowLayout.LEFT, Theme.SPACE_SM, Theme.SPACE_XS));
        searchLine.setOpaque(false);
        searchField.putClientProperty("JTextField.placeholderText", "Nom, prénom, téléphone ou code patient");
        searchField.addActionListener(event -> { page = 0; refresh(); });
        var search = Theme.actionButton("Rechercher", Theme.Symbol.SEARCH, false);
        search.addActionListener(event -> { page = 0; refresh(); });
        var add = Theme.actionButton("Nouveau patient", Theme.Symbol.ADD, true);
        add.addActionListener(event -> actions.addPatient());
        searchLine.add(searchField);
        searchLine.add(search);
        searchLine.add(add);
        tools.add(searchLine);
        var optionsLine = new JPanel(new FlowLayout(FlowLayout.LEFT, Theme.SPACE_SM, 0));
        optionsLine.setOpaque(false);
        configureOption(sortField, 170);
        configureOption(sortDirection, 160);
        configureOption(groupField, 170);
        configureOption(statusFilter, 170);
        configureOption(sexeFilter, 170);
        configureOption(groupeSanguinFilter, 230);
        optionsLine.add(new JLabel("Organisation globale :"));
        optionsLine.add(sortField);
        optionsLine.add(sortDirection);
        optionsLine.add(groupField);
        tools.add(optionsLine);
        var filtersLine = new JPanel(new FlowLayout(FlowLayout.LEFT, Theme.SPACE_SM, 0));
        filtersLine.setOpaque(false);
        var reset = Theme.actionButton("Réinitialiser", Theme.Symbol.REFRESH, false);
        reset.addActionListener(event -> resetFilters());
        filtersLine.add(new JLabel("Filtres :"));
        filtersLine.add(statusFilter);
        filtersLine.add(sexeFilter);
        filtersLine.add(groupeSanguinFilter);
        filtersLine.add(reset);
        tools.add(filtersLine);
        wrapper.add(tools, BorderLayout.SOUTH);
        return wrapper;
    }

    private DynamicDataTable buildTable() {
        var table = dataTable.getTable();
        dataTable.setTargetVisibleRows(10);
        table.getSelectionModel().addListSelectionListener(event -> updateActions());
        table.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent event) {
                if (event.getClickCount() == 2 && selectedPatient() != null) {
                    actions.showDetails(selectedPatient().id());
                }
            }
        });
        return dataTable;
    }

    private JPanel buildFooter() {
        var footer = new JPanel(new BorderLayout());
        footer.setOpaque(false);
        var actionsPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, Theme.SPACE_SM, 0));
        actionsPanel.setOpaque(false);
        editButton.addActionListener(event -> withSelectedPatient("Modifier", patient ->
                actions.editPatient(patient.id())));
        archiveButton.addActionListener(event -> withSelectedPatient("Archiver", patient -> {
            if (patient.archive()) {
                Alert.warning(this, "Ce patient est déjà archivé.");
                return;
            }
            actions.archivePatient(patient.id());
        }));
        unarchiveButton.addActionListener(event -> withSelectedPatient("Désarchiver", patient -> {
            if (!patient.archive()) {
                Alert.warning(this, "Ce patient n'est pas archivé.");
                return;
            }
            actions.unarchivePatient(patient.id());
        }));
        detailsButton.addActionListener(event -> withSelectedPatient("Voir le profil", patient ->
                actions.showDetails(patient.id())));
        recordButton.addActionListener(event -> withSelectedPatient("Dossier médical", patient ->
                actions.showMedicalRecord(patient.id())));
        actionsPanel.add(detailsButton);
        actionsPanel.add(editButton);
        actionsPanel.add(archiveButton);
        actionsPanel.add(unarchiveButton);
        actionsPanel.add(recordButton);

        var pagination = new JPanel(new FlowLayout(FlowLayout.RIGHT, Theme.SPACE_SM, 0));
        pagination.setOpaque(false);
        previousButton.addActionListener(event -> { page--; refresh(); });
        nextButton.addActionListener(event -> { page++; refresh(); });
        pagination.add(previousButton);
        pagination.add(pageLabel);
        pagination.add(nextButton);
        footer.add(actionsPanel, BorderLayout.WEST);
        footer.add(pagination, BorderLayout.EAST);
        return footer;
    }

    private PatientSummaryDto selectedPatient() {
        return model.getPatientAt(dataTable.selectedModelRow());
    }

    private void updateActions() {
        var enabled = selectedPatient() != null;
        editButton.setEnabled(true);
        archiveButton.setEnabled(true);
        unarchiveButton.setEnabled(true);
        detailsButton.setEnabled(true);
        recordButton.setEnabled(true);
        var hint = enabled ? "Action sur le patient sélectionné"
                : "Sélectionnez d'abord une ligne du tableau";
        editButton.setToolTipText(hint);
        archiveButton.setToolTipText(hint);
        unarchiveButton.setToolTipText(hint);
        detailsButton.setToolTipText(hint);
        recordButton.setToolTipText(hint);
    }

    /** Remet la recherche et les filtres à leur valeur initiale, avec un seul rechargement. */
    private void resetFilters() {
        adjusting = true;
        try {
            searchField.setText("");
            statusFilter.setSelectedEnum(PatientStatusFilter.ACTIFS);
            sexeFilter.setSelectedEnum(null);
            groupeSanguinFilter.setSelectedEnum(null);
        } finally {
            adjusting = false;
        }
        page = 0;
        refresh();
    }

    private <E extends Enum<E>> void configureOption(CustomEnumComboBox<E> combo, int width) {
        combo.setPreferredFieldSize(width, Theme.FIELD_HEIGHT);
        combo.addActionListener(event -> {
            if (adjusting) return;
            page = 0;
            refresh();
        });
    }

    private void withSelectedPatient(String action,
                                     java.util.function.Consumer<PatientSummaryDto> consumer) {
        var patient = selectedPatient();
        if (patient == null) {
            Alert.warning(this, "L'action « " + action
                    + " » nécessite de sélectionner d'abord une ligne du tableau.");
            return;
        }
        consumer.accept(patient);
    }
}