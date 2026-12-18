package ma.dentalPro.ui.rdv;

import com.calendarfx.model.Calendar;
import com.calendarfx.model.Calendar.Style;
import com.calendarfx.model.CalendarSource;
import com.calendarfx.model.Entry;
import com.calendarfx.view.CalendarView;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Objects;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Control;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Separator;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import ma.dentalPro.domain.enums.RoleType;
import ma.dentalPro.domain.enums.StatutRDV;
import ma.dentalPro.domain.rdv.Indisponibilite;
import ma.dentalPro.domain.rdv.RDV;
import ma.dentalPro.dto.security.authentication.UserPrincipal;
import ma.dentalPro.service.api.rdv.RdvService;

public class CalendarFxAgendaView extends BorderPane {

    private static final String FX_BG = "#f1f7fa";
    private static final String FX_SURFACE = "#ffffff";
    private static final String FX_PRIMARY = "#0b2f59";
    private static final String FX_PRIMARY_HOVER = "#114577";
    private static final String FX_ACCENT = "#00aca9";
    private static final String FX_ACCENT_SOFT = "#ddf7f6";
    private static final String FX_TEXT = "#182c3e";
    private static final String FX_FIELD_BG = "#f7fafc";
    private static final String FX_BORDER = "#c8dae4";

    private static final String FIELD_STYLE =
            "-fx-background-color: " + FX_FIELD_BG + ";"
                    + "-fx-text-fill: " + FX_TEXT + ";"
                    + "-fx-border-color: " + FX_BORDER + ";"
                    + "-fx-border-radius: 6;"
                    + "-fx-background-radius: 6;"
                    + "-fx-padding: 4 7 4 7;";

    private static final String LIST_STYLE =
            "-fx-background-color: " + FX_SURFACE + ";"
                    + "-fx-control-inner-background: " + FX_SURFACE + ";"
                    + "-fx-border-color: " + FX_BORDER + ";"
                    + "-fx-border-radius: 6;"
                    + "-fx-background-radius: 6;";

    private static final DateTimeFormatter DT_FORMAT = DateTimeFormatter.ofPattern("dd/MM HH:mm");

    private final RdvService rdvService;
    private final UserPrincipal principal;
    private final CalendarView calendarView = new CalendarView();
    private final Calendar<String> rdvCalendar = new Calendar<>("Rendez-vous");
    private final Calendar<String> indispoCalendar = new Calendar<>("Indisponibilités");
    private final ListView<String> fileAttenteList = new ListView<>();
    private final ListView<Indisponibilite> indispoList = new ListView<>();

    private final TextField txtIdMedecin = new TextField("2");
    private final DatePicker datePicker = new DatePicker(LocalDate.now());

    private final DatePicker dateDebutIndispoPicker = new DatePicker(LocalDate.now());
    private final DatePicker dateFinIndispoPicker = new DatePicker(LocalDate.now());
    private final TextField txtHeureDebutIndispo = new TextField("09:00");
    private final TextField txtHeureFinIndispo = new TextField("19:00");
    private final TextField txtMotifIndispo = new TextField();

    private final TextField txtIdPatient = new TextField();
    private final TextField txtHeureRdv = new TextField("09:00");
    private final TextField txtHeureFinRdv = new TextField("09:30");
    private final TextField txtIdRdvAction = new TextField();
    private final ComboBox<StatutRDV> cbStatut = new ComboBox<>();
    private final TextField txtNouvelleHeure = new TextField("10:30");
    private final TextField txtNouvelleHeureFin = new TextField("11:00");

    public CalendarFxAgendaView(RdvService rdvService) {
        this(rdvService, null);
    }

    public CalendarFxAgendaView(RdvService rdvService, UserPrincipal principal) {
        this.rdvService = Objects.requireNonNull(rdvService, "rdvService ne doit pas etre nul");
        this.principal = principal;
        if (principal != null && principal.role() == RoleType.MEDECIN && principal.id() != null) {
            txtIdMedecin.setText(String.valueOf(principal.id()));
        }

        rdvCalendar.setStyle(Style.STYLE1);
        indispoCalendar.setStyle(Style.STYLE4);
        indispoCalendar.setReadOnly(true);

        CalendarSource source = new CalendarSource("DentalPro");
        source.getCalendars().addAll(rdvCalendar, indispoCalendar);

        configureCalendarView(source);
        configureIndispoListCellFactory();

        cbStatut.getItems().setAll(StatutRDV.values());
        if (!cbStatut.getItems().isEmpty()) {
            cbStatut.getSelectionModel().selectFirst();
        }

        datePicker.valueProperty().addListener((_, _, newDate) -> {
            if (newDate != null) {
                dateDebutIndispoPicker.setValue(newDate);
                dateFinIndispoPicker.setValue(newDate);
            }
        });

        setStyle("-fx-background-color: " + FX_BG + ";");
        setTop(buildTopBar());
        setCenter(buildCenterWithViewSwitcher());
        setRight(buildRightPanel());

        applyStyles();
        rafraichirTout();
    }

    private void configureIndispoListCellFactory() {
        indispoList.setCellFactory(_ -> new ListCell<>() {
            @Override
            protected void updateItem(Indisponibilite item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    return;
                }
                String debut = item.getDateDebut() != null ? item.getDateDebut().format(DT_FORMAT) : "?";
                String fin = item.getDateFin() != null ? item.getDateFin().format(DT_FORMAT) : "?";
                String motif = (item.getMotif() != null && !item.getMotif().isBlank())
                        ? " (" + item.getMotif().trim() + ")"
                        : "";
                setText("#" + item.getIdIndispo() + " | " + debut + " -> " + fin + motif);
            }
        });
    }

    private void configureCalendarView(CalendarSource source) {
        calendarView.getCalendarSources().setAll(source);
        calendarView.setRequestedTime(LocalTime.now());
        calendarView.setShowAddCalendarButton(false);
        calendarView.setShowPrintButton(false);
        calendarView.setShowSearchField(false);
        calendarView.setShowSourceTray(false);
        calendarView.setShowDeveloperConsole(false);
        calendarView.setShowPageSwitcher(false);
        calendarView.setStyle(
                "-fx-background-color: " + FX_SURFACE + ";"
                        + "-fx-border-color: " + FX_BORDER + ";"
                        + "-fx-border-radius: 6;"
                        + "-fx-background-radius: 6;"
        );
    }

    private VBox buildCenterWithViewSwitcher() {
        HBox viewBar = new HBox(6);
        viewBar.setAlignment(Pos.CENTER_LEFT);
        viewBar.setPadding(new Insets(6, 10, 4, 10));
        viewBar.setStyle("-fx-background-color: " + FX_BG + ";");

        Button btnJour = createButton("Jour", "SECONDARY", false);
        btnJour.setOnAction(_ -> calendarView.showDayPage());

        Button btnSemaine = createButton("Semaine", "SECONDARY", false);
        btnSemaine.setOnAction(_ -> calendarView.showWeekPage());

        Button btnMois = createButton("Mois", "SECONDARY", false);
        btnMois.setOnAction(_ -> calendarView.showMonthPage());

        Button btnAnnee = createButton("Année", "SECONDARY", false);
        btnAnnee.setOnAction(_ -> calendarView.showYearPage());

        viewBar.getChildren().addAll(createSectionLabel("Vue:"), btnJour, btnSemaine, btnMois, btnAnnee);

        VBox centerBox = new VBox(4, viewBar, calendarView);
        VBox.setVgrow(calendarView, Priority.ALWAYS);
        return centerBox;
    }

    private HBox buildTopBar() {
        HBox bar = new HBox(8);
        bar.setAlignment(Pos.CENTER_LEFT);
        bar.setPadding(new Insets(6, 10, 6, 10));
        bar.setStyle(
                "-fx-background-color: " + FX_SURFACE + ";"
                        + "-fx-border-color: " + FX_BORDER + ";"
                        + "-fx-border-width: 0 0 1 0;"
        );

        txtIdMedecin.setPrefWidth(54);
        datePicker.setPrefWidth(135);

        Button btnCharger = createButton("Charger", "PRIMARY", false);
        btnCharger.setOnAction(_ -> rafraichirTout());

        bar.getChildren().addAll(createSectionLabel("Dr:"), txtIdMedecin, createSectionLabel("Date:"), datePicker, btnCharger);
        return bar;
    }

    private VBox buildIsolatedIndispoCard() {
        VBox card = new VBox(6);
        card.setPadding(new Insets(8));
        card.setStyle(
                "-fx-background-color: " + FX_FIELD_BG + ";"
                        + "-fx-border-color: " + FX_ACCENT + ";"
                        + "-fx-border-width: 1;"
                        + "-fx-border-radius: 8;"
                        + "-fx-background-radius: 8;"
        );

        HBox datesRow = growRow(dateDebutIndispoPicker, dateFinIndispoPicker);

        txtHeureDebutIndispo.setPromptText("09:00");
        txtHeureFinIndispo.setPromptText("19:00");
        HBox heuresRow = growRow(txtHeureDebutIndispo, txtHeureFinIndispo);

        txtMotifIndispo.setPromptText("Motif (ex: Congé)");
        txtMotifIndispo.setMaxWidth(Double.MAX_VALUE);

        Button btnAjouter = createButton("Ajouter", "ACCENT", true);
        btnAjouter.setOnAction(_ -> ajouterIndispoDepuisChamps());

        Button btnSupprimer = createButton("Supprimer", "SECONDARY", true);
        btnSupprimer.setOnAction(_ -> supprimerIndispoSelectionnee());

        boolean canEditIndispo = (principal == null || principal.role() == RoleType.MEDECIN || principal.role() == RoleType.ADMIN);
        dateDebutIndispoPicker.setDisable(!canEditIndispo);
        dateFinIndispoPicker.setDisable(!canEditIndispo);
        txtHeureDebutIndispo.setDisable(!canEditIndispo);
        txtHeureFinIndispo.setDisable(!canEditIndispo);
        txtMotifIndispo.setDisable(!canEditIndispo);
        btnAjouter.setDisable(!canEditIndispo);
        btnSupprimer.setDisable(!canEditIndispo);

        indispoList.setPrefHeight(120);

        card.getChildren().add(createTitleLabel("Indisponibilités"));
        if (!canEditIndispo) {
            Label infoRole = new Label("Lecture seule — déclaration réservée au Médecin (BF-16)");
            infoRole.setStyle("-fx-text-fill: #667784; -fx-font-size: 11px; -fx-font-style: italic;");
            infoRole.setWrapText(true);
            card.getChildren().add(infoRole);
        }
        card.getChildren().addAll(
                datesRow,
                heuresRow,
                txtMotifIndispo,
                growRow(btnAjouter, btnSupprimer),
                indispoList
        );
        return card;
    }

    private ScrollPane buildRightPanel() {
        VBox box = new VBox(8);
        box.setPadding(new Insets(8));
        box.setPrefWidth(295);
        box.setMinWidth(270);
        box.setStyle("-fx-background-color: " + FX_SURFACE + ";");

        txtIdPatient.setPromptText("ID Pat.");
        txtIdPatient.setPrefWidth(62);
        txtHeureRdv.setPromptText("Début");
        txtHeureRdv.setPrefWidth(60);
        txtHeureFinRdv.setPromptText("Fin");
        txtHeureFinRdv.setPrefWidth(60);
        Button btnPlanifier = createButton("Planifier", "PRIMARY", true);
        btnPlanifier.setOnAction(_ -> planifierNouveauRdv());
        HBox nouveauRdvRow = new HBox(5, txtIdPatient, txtHeureRdv, txtHeureFinRdv);
        nouveauRdvRow.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(txtIdPatient, Priority.ALWAYS);
        HBox.setHgrow(txtHeureRdv, Priority.ALWAYS);
        HBox.setHgrow(txtHeureFinRdv, Priority.ALWAYS);

        txtIdRdvAction.setPromptText("ID RDV");
        txtIdRdvAction.setPrefWidth(68);
        Button btnArriver = createButton("Arrivé", "ACCENT", false);
        btnArriver.setMinWidth(Control.USE_PREF_SIZE);
        btnArriver.setOnAction(_ -> marquerRdvArrive());
        Button btnAnnuler = createButton("Annuler", "SECONDARY", false);
        btnAnnuler.setMinWidth(Control.USE_PREF_SIZE);
        btnAnnuler.setOnAction(_ -> annulerExistantRdv());
        HBox actionTopRow = new HBox(5, txtIdRdvAction, btnArriver, btnAnnuler);
        actionTopRow.setAlignment(Pos.CENTER_LEFT);

        cbStatut.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(cbStatut, Priority.ALWAYS);
        Button btnStatut = createButton("Appliquer", "SECONDARY", false);
        btnStatut.setMinWidth(Control.USE_PREF_SIZE);
        btnStatut.setOnAction(_ -> modifierStatutRdv());
        HBox statutRow = new HBox(5, cbStatut, btnStatut);
        statutRow.setAlignment(Pos.CENTER_LEFT);

        txtNouvelleHeure.setPromptText("Début");
        txtNouvelleHeure.setPrefWidth(64);
        txtNouvelleHeureFin.setPromptText("Fin");
        txtNouvelleHeureFin.setPrefWidth(64);
        Button btnReplanifier = createButton("Replanifier", "SECONDARY", false);
        btnReplanifier.setMinWidth(Control.USE_PREF_SIZE);
        btnReplanifier.setOnAction(_ -> replanifierExistantRdv());
        HBox.setHgrow(btnReplanifier, Priority.ALWAYS);
        HBox replanifRow = new HBox(5, txtNouvelleHeure, txtNouvelleHeureFin, btnReplanifier);
        replanifRow.setAlignment(Pos.CENTER_LEFT);

        Button btnRefreshFile = createButton("Actualiser File d'attente", "SECONDARY", true);
        btnRefreshFile.setOnAction(_ -> chargerFileAttente());

        fileAttenteList.setPrefHeight(110);

        box.getChildren().addAll(
                createTitleLabel("Nouveau RDV (Début / Fin)"),
                nouveauRdvRow,
                btnPlanifier,
                new Separator(),
                createTitleLabel("Action sur RDV"),
                actionTopRow,
                statutRow,
                replanifRow,
                new Separator(),
                createTitleLabel("File d'attente (ARRIVE)"),
                fileAttenteList,
                btnRefreshFile,
                buildIsolatedIndispoCard()
        );

        ScrollPane scroll = new ScrollPane(box);
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.setStyle(
                "-fx-background-color: " + FX_SURFACE + ";"
                        + "-fx-border-color: " + FX_BORDER + ";"
                        + "-fx-border-width: 0 0 0 1;"
        );
        return scroll;
    }

    private HBox growRow(Control left, Control right) {
        left.setMaxWidth(Double.MAX_VALUE);
        right.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(left, Priority.ALWAYS);
        HBox.setHgrow(right, Priority.ALWAYS);
        HBox row = new HBox(5, left, right);
        row.setAlignment(Pos.CENTER_LEFT);
        return row;
    }

    private void applyStyles() {
        for (Control ctrl : List.of(
                txtIdMedecin, txtMotifIndispo, txtIdPatient, txtHeureRdv, txtHeureFinRdv,
                txtIdRdvAction, txtNouvelleHeure, txtNouvelleHeureFin, txtHeureDebutIndispo, txtHeureFinIndispo,
                datePicker, dateDebutIndispoPicker, dateFinIndispoPicker, cbStatut
        )) {
            ctrl.setStyle(FIELD_STYLE);
        }
        fileAttenteList.setStyle(LIST_STYLE);
        indispoList.setStyle(LIST_STYLE);
    }

    private Label createTitleLabel(String text) {
        Label lbl = new Label(text);
        lbl.setStyle("-fx-text-fill: " + FX_PRIMARY + "; -fx-font-weight: bold; -fx-font-size: 13px;");
        return lbl;
    }

    private Label createSectionLabel(String text) {
        Label lbl = new Label(text);
        lbl.setStyle("-fx-text-fill: " + FX_TEXT + "; -fx-font-weight: bold;");
        return lbl;
    }

    private Button createButton(String text, String variant, boolean fullWidth) {
        Button btn = new Button(text);
        if (fullWidth) {
            btn.setMaxWidth(Double.MAX_VALUE);
        }
        if ("PRIMARY".equals(variant)) {
            String normal = "-fx-background-color: " + FX_PRIMARY + "; -fx-text-fill: " + FX_SURFACE
                    + "; -fx-font-weight: bold; -fx-background-radius: 6; -fx-padding: 5 9 5 9; -fx-cursor: hand;";
            String hover = "-fx-background-color: " + FX_PRIMARY_HOVER + "; -fx-text-fill: " + FX_SURFACE
                    + "; -fx-font-weight: bold; -fx-background-radius: 6; -fx-padding: 5 9 5 9; -fx-cursor: hand;";
            btn.setStyle(normal);
            btn.setOnMouseEntered(_ -> btn.setStyle(hover));
            btn.setOnMouseExited(_ -> btn.setStyle(normal));
        } else if ("ACCENT".equals(variant)) {
            btn.setStyle("-fx-background-color: " + FX_ACCENT + "; -fx-text-fill: " + FX_SURFACE
                    + "; -fx-font-weight: bold; -fx-background-radius: 6; -fx-padding: 5 9 5 9; -fx-cursor: hand;");
        } else {
            btn.setStyle("-fx-background-color: " + FX_ACCENT_SOFT + "; -fx-text-fill: " + FX_PRIMARY
                    + "; -fx-border-color: " + FX_BORDER + "; -fx-border-radius: 6; -fx-background-radius: 6; -fx-padding: 5 8 5 8; -fx-cursor: hand;");
        }
        return btn;
    }

    private void planifierNouveauRdv() {
        Long idMedecin = parseLong(txtIdMedecin.getText(), "ID Médecin");
        Long idPatient = parseLong(txtIdPatient.getText(), "ID Patient");
        LocalTime heureDebut = parseTime(txtHeureRdv.getText(), "Heure début RDV");
        LocalTime heureFin = parseTime(txtHeureFinRdv.getText(), "Heure fin RDV");
        LocalDate date = getSelectedDate();
        if (idMedecin == null || idPatient == null || heureDebut == null || heureFin == null) return;

        LocalDateTime debut = LocalDateTime.of(date, heureDebut);
        LocalDateTime fin = LocalDateTime.of(date, heureFin);
        if (!fin.isAfter(debut)) {
            showAlert(Alert.AlertType.ERROR, "Créneau invalide",
                    "L'heure de fin doit être strictement postérieure à l'heure de début (RG-05).");
            return;
        }

        try {
            rdvService.planifierRdv(idPatient, idMedecin, debut, fin);
            txtIdPatient.clear();
            rafraichirTout();
        } catch (RuntimeException ex) {
            showAlert(Alert.AlertType.ERROR, "Planification impossible", ex.getMessage());
        }
    }

    private void marquerRdvArrive() {
        Long idRdv = parseLong(txtIdRdvAction.getText(), "ID RDV");
        if (idRdv == null) return;

        try {
            if (!rdvService.marquerArrive(idRdv)) {
                showAlert(Alert.AlertType.ERROR, "Action impossible", "RDV introuvable ou non modifiable.");
                return;
            }
            rafraichirTout();
        } catch (RuntimeException ex) {
            showAlert(Alert.AlertType.ERROR, "Erreur", ex.getMessage());
        }
    }

    private void modifierStatutRdv() {
        Long idRdv = parseLong(txtIdRdvAction.getText(), "ID RDV");
        StatutRDV statut = cbStatut.getValue();
        if (idRdv == null || statut == null) return;

        try {
            if (!rdvService.changerStatut(idRdv, statut)) {
                showAlert(Alert.AlertType.ERROR, "Action impossible", "Changement de statut refusé.");
                return;
            }
            rafraichirTout();
        } catch (RuntimeException ex) {
            showAlert(Alert.AlertType.ERROR, "Erreur", ex.getMessage());
        }
    }

    private void replanifierExistantRdv() {
        Long idRdv = parseLong(txtIdRdvAction.getText(), "ID RDV");
        LocalTime heureDebut = parseTime(txtNouvelleHeure.getText(), "Nouvelle heure début");
        LocalTime heureFin = parseTime(txtNouvelleHeureFin.getText(), "Nouvelle heure fin");
        LocalDate date = getSelectedDate();
        if (idRdv == null || heureDebut == null || heureFin == null) return;

        LocalDateTime debut = LocalDateTime.of(date, heureDebut);
        LocalDateTime fin = LocalDateTime.of(date, heureFin);
        if (!fin.isAfter(debut)) {
            showAlert(Alert.AlertType.ERROR, "Créneau invalide",
                    "La nouvelle heure de fin doit être strictement postérieure à l'heure de début.");
            return;
        }

        try {
            rdvService.replanifierRdv(idRdv, debut, fin);
            rafraichirTout();
        } catch (RuntimeException ex) {
            showAlert(Alert.AlertType.ERROR, "Replanification impossible", ex.getMessage());
        }
    }

    private void annulerExistantRdv() {
        Long idRdv = parseLong(txtIdRdvAction.getText(), "ID RDV");
        if (idRdv == null) return;

        try {
            if (!rdvService.annulerRdv(idRdv)) {
                showAlert(Alert.AlertType.ERROR, "Annulation impossible", "RDV introuvable.");
                return;
            }
            rafraichirTout();
        } catch (RuntimeException ex) {
            showAlert(Alert.AlertType.ERROR, "Erreur", ex.getMessage());
        }
    }

    private void ajouterIndispoDepuisChamps() {
        Long idMedecin = parseLong(txtIdMedecin.getText(), "ID Médecin");
        if (idMedecin == null) return;

        LocalDate dateDebut = dateDebutIndispoPicker.getValue() != null
                ? dateDebutIndispoPicker.getValue()
                : getSelectedDate();
        LocalDate dateFin = dateFinIndispoPicker.getValue() != null
                ? dateFinIndispoPicker.getValue()
                : dateDebut;

        LocalTime heureDebut = parseTime(txtHeureDebutIndispo.getText(), "Heure début");
        LocalTime heureFin = parseTime(txtHeureFinIndispo.getText(), "Heure fin");
        if (heureDebut == null || heureFin == null) return;

        LocalDateTime debut = LocalDateTime.of(dateDebut, heureDebut);
        LocalDateTime fin = LocalDateTime.of(dateFin, heureFin);

        if (!fin.isAfter(debut)) {
            showAlert(Alert.AlertType.ERROR, "Période invalide",
                    "La date/heure de fin doit être postérieure à la date/heure de début.");
            return;
        }

        try {
            String motif = txtMotifIndispo.getText().isBlank()
                    ? "Indisponibilité médecin"
                    : txtMotifIndispo.getText().trim();

            rdvService.declarerIndisponibilite(idMedecin, debut, fin, motif);
            txtMotifIndispo.clear();
            datePicker.setValue(dateDebut);
            rafraichirTout();
            showAlert(Alert.AlertType.INFORMATION, "Indisponibilité enregistrée",
                    "Période : " + debut.format(DT_FORMAT) + " -> " + fin.format(DT_FORMAT));
        } catch (RuntimeException ex) {
            showAlert(Alert.AlertType.ERROR, "Déclaration impossible", ex.getMessage());
        }
    }

    private void supprimerIndispoSelectionnee() {
        Indisponibilite selected = indispoList.getSelectionModel().getSelectedItem();
        if (selected == null || selected.getIdIndispo() == null) {
            showAlert(Alert.AlertType.ERROR, "Sélection requise", "Choisis une indisponibilité dans la liste.");
            return;
        }

        try {
            rdvService.supprimerIndisponibilite(selected.getIdIndispo());
            rafraichirTout();
        } catch (RuntimeException ex) {
            showAlert(Alert.AlertType.ERROR, "Suppression impossible", ex.getMessage());
        }
    }

    public void rafraichirTout() {
        Long idMedecin = parseLong(txtIdMedecin.getText(), "ID Médecin");
        LocalDate date = getSelectedDate();
        if (idMedecin == null) return;

        try {
            List<RDV> rdvs = rdvService.consulterAgendaMedecinParJour(idMedecin, date);
            List<Indisponibilite> indispos = rdvService.consulterIndisponibilites(idMedecin, date);

            Platform.runLater(() -> {
                calendarView.setDate(date);
                rdvCalendar.clear();
                indispoCalendar.clear();
                indispoList.getItems().setAll(indispos);

                for (RDV rdv : rdvs) {
                    Entry<String> entry = new Entry<>(
                            "RDV #" + rdv.getIdRdv()
                                    + " - Patient #" + rdv.getIdPatient()
                                    + " [" + rdv.getStatut() + "]"
                    );
                    entry.setInterval(rdv.getDateHeure(), rdv.getDateHeureFin());
                    rdvCalendar.addEntry(entry);
                }

                for (Indisponibilite ind : indispos) {
                    Entry<String> entry = new Entry<>(
                            "Indispo: " + (ind.getMotif() != null ? ind.getMotif() : "")
                    );
                    entry.setInterval(ind.getDateDebut(), ind.getDateFin());
                    indispoCalendar.addEntry(entry);
                }
            });

            chargerFileAttente();
        } catch (RuntimeException ex) {
            showAlert(Alert.AlertType.ERROR, "Chargement agenda impossible", ex.getMessage());
        }
    }

    private void chargerFileAttente() {
        LocalDate date = getSelectedDate();
        List<RDV> file = rdvService.consulterFileAttente(date);
        Platform.runLater(() -> {
            fileAttenteList.getItems().clear();
            for (RDV rdv : file) {
                fileAttenteList.getItems().add(
                        "RDV #" + rdv.getIdRdv()
                                + " | Patient #" + rdv.getIdPatient()
                                + " | " + rdv.getDateHeure().toLocalTime()
                );
            }
        });
    }

    private LocalDate getSelectedDate() {
        return datePicker.getValue() != null ? datePicker.getValue() : LocalDate.now();
    }

    private Long parseLong(String raw, String fieldName) {
        try {
            return Long.parseLong(raw.trim());
        } catch (NumberFormatException ex) {
            showAlert(Alert.AlertType.ERROR, "Valeur invalide", fieldName + " doit être un nombre valide.");
            return null;
        }
    }

    private LocalTime parseTime(String raw, String fieldName) {
        try {
            return LocalTime.parse(raw.trim());
        } catch (Exception ex) {
            showAlert(Alert.AlertType.ERROR, "Format invalide", fieldName + " doit être au format HH:mm (ex: 09:30).");
            return null;
        }
    }

    private void showAlert(Alert.AlertType type, String title, String message) {
        Platform.runLater(() -> {
            Alert alert = new Alert(type);
            alert.setTitle("DentalPro");
            alert.setHeaderText(title);
            alert.setContentText(message);
            alert.showAndWait();
        });
    }
}