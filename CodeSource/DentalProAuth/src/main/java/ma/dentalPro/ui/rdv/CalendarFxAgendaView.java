package ma.dentalPro.ui.rdv;

import com.calendarfx.model.Calendar;
import com.calendarfx.model.Calendar.Style;
import com.calendarfx.model.CalendarSource;
import com.calendarfx.model.Entry;
import com.calendarfx.view.CalendarView;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Objects;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.Separator;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import ma.dentalPro.domain.enums.StatutRDV;
import ma.dentalPro.domain.rdv.Indisponibilite;
import ma.dentalPro.domain.rdv.RDV;
import ma.dentalPro.service.api.rdv.RdvService;

public class CalendarFxAgendaView extends BorderPane {

    // Couleurs alignées sur ma.dentalPro.ui.view.palette.Theme
    private static final String FX_BG = "#f1f7fa";          // Theme.BACKGROUND (241, 247, 250)
    private static final String FX_SURFACE = "#ffffff";     // Theme.SURFACE
    private static final String FX_PRIMARY = "#0b2f59";     // Theme.PRIMARY (11, 47, 89)
    private static final String FX_PRIMARY_HOVER = "#114577"; // Theme.PRIMARY_HOVER (17, 69, 119)
    private static final String FX_ACCENT = "#00aca9";      // Theme.ACCENT (0, 172, 169)
    private static final String FX_ACCENT_SOFT = "#ddf7f6";  // Theme.ACCENT_SOFT (221, 247, 246)
    private static final String FX_TEXT = "#182c3e";        // Theme.TEXT (24, 44, 62)
    private static final String FX_FIELD_BG = "#f7fafc";   // Theme.FIELD_BACKGROUND (247, 250, 252)
    private static final String FX_BORDER = "#c8dae4";     // Theme.BORDER (200, 218, 228)

    private final RdvService rdvService;
    private final CalendarView calendarView = new CalendarView();
    private final Calendar rdvCalendar = new Calendar("Rendez-vous");
    private final Calendar indispoCalendar = new Calendar("Indisponibilités");
    private final ListView<String> fileAttenteList = new ListView<>();
    private final ListView<Indisponibilite> indispoList = new ListView<>();

    // ID 2 correspond au médecin par défaut dans schema.sql (dr.amine)
    private final TextField txtIdMedecin = new TextField("2");
    private final DatePicker datePicker = new DatePicker(LocalDate.now());
    private final TextField txtMotifIndispo = new TextField();

    private final TextField txtIdPatient = new TextField();
    private final TextField txtHeureRdv = new TextField("09:00");
    private final TextField txtIdRdvAction = new TextField();
    private final ComboBox<StatutRDV> cbStatut = new ComboBox<>();
    private final TextField txtNouvelleHeure = new TextField("10:30");

    public CalendarFxAgendaView(RdvService rdvService) {
        this.rdvService = Objects.requireNonNull(rdvService, "rdvService ne doit pas etre nul");

        rdvCalendar.setStyle(Style.STYLE1);
        indispoCalendar.setStyle(Style.STYLE4);
        indispoCalendar.setReadOnly(true);

        CalendarSource source = new CalendarSource("DentalPro");
        source.getCalendars().addAll(rdvCalendar, indispoCalendar);

        calendarView.getCalendarSources().setAll(source);
        calendarView.setRequestedTime(LocalTime.now());
        calendarView.setStyle(
                "-fx-background-color: " + FX_SURFACE + ";"
                        + "-fx-border-color: " + FX_BORDER + ";"
                        + "-fx-border-radius: 6;"
                        + "-fx-background-radius: 6;"
        );

        cbStatut.getItems().setAll(StatutRDV.values());
        if (!cbStatut.getItems().isEmpty()) {
            cbStatut.getSelectionModel().selectFirst();
        }

        setStyle("-fx-background-color: " + FX_BG + ";");

        HBox topBar = buildTopBar();
        VBox rightPanel = buildRightPanel();

        styleFields();
        styleLists();

        setTop(topBar);
        setCenter(calendarView);
        setRight(rightPanel);

        rafraichirTout();
    }

    private HBox buildTopBar() {
        HBox bar = new HBox(8);
        bar.setPadding(new Insets(10));
        bar.setStyle(
                "-fx-background-color: " + FX_SURFACE + ";"
                        + "-fx-border-color: " + FX_BORDER + ";"
                        + "-fx-border-width: 0 0 1 0;"
        );

        txtIdMedecin.setPrefWidth(55);
        txtMotifIndispo.setPrefWidth(150);
        txtMotifIndispo.setPromptText("Motif indispo (ex: Congé)");

        Button btnCharger = createPrimaryButton("Charger");
        btnCharger.setOnAction(e -> rafraichirTout());

        Button btnBloquerMatin = createAccentButton("Indispo 09h-12h");
        btnBloquerMatin.setOnAction(e -> ajouterIndispo(LocalTime.of(9, 0), LocalTime.of(12, 0)));

        Button btnSupprimerIndispo = createSecondaryButton("Suppr. Indispo");
        btnSupprimerIndispo.setOnAction(e -> supprimerIndispoSelectionnee());

        bar.getChildren().addAll(
                createSectionLabel("Médecin:"), txtIdMedecin,
                createSectionLabel("Date:"), datePicker,
                btnCharger,
                new Separator(),
                createSectionLabel("Motif:"), txtMotifIndispo,
                btnBloquerMatin,
                btnSupprimerIndispo
        );
        return bar;
    }

    private VBox buildRightPanel() {
        VBox box = new VBox(8);
        box.setPadding(new Insets(10));
        box.setPrefWidth(300);
        box.setStyle(
                "-fx-background-color: " + FX_SURFACE + ";"
                        + "-fx-border-color: " + FX_BORDER + ";"
                        + "-fx-border-width: 0 0 0 1;"
        );

        txtIdPatient.setPromptText("ID Patient");
        txtHeureRdv.setPromptText("HH:mm");
        Button btnPlanifier = createPrimaryButton("Planifier RDV");
        btnPlanifier.setOnAction(e -> planifierNouveauRdv());

        txtIdRdvAction.setPromptText("ID RDV");
        txtNouvelleHeure.setPromptText("Nouvelle HH:mm");
        Button btnArriver = createAccentButton("Arrivé");
        btnArriver.setOnAction(e -> marquerRdvArrive());

        Button btnStatut = createSecondaryButton("Changer Statut");
        btnStatut.setOnAction(e -> modifierStatutRdv());

        Button btnReplanifier = createSecondaryButton("Replanifier");
        btnReplanifier.setOnAction(e -> replanifierExistantRdv());

        Button btnAnnuler = createSecondaryButton("Annuler RDV");
        btnAnnuler.setOnAction(e -> annulerExistantRdv());

        Button btnRefreshFile = createSecondaryButton("Actualiser File d'attente");
        btnRefreshFile.setOnAction(e -> chargerFileAttente());

        fileAttenteList.setPrefHeight(130);
        indispoList.setPrefHeight(110);

        box.getChildren().addAll(
                createTitleLabel("Nouveau RDV"),
                new HBox(6, txtIdPatient, txtHeureRdv, btnPlanifier),
                new Separator(),
                createTitleLabel("Action sur RDV"),
                new HBox(6, txtIdRdvAction, btnArriver, btnAnnuler),
                new HBox(6, cbStatut, btnStatut),
                new HBox(6, txtNouvelleHeure, btnReplanifier),
                new Separator(),
                createTitleLabel("File d'attente (ARRIVE)"),
                fileAttenteList,
                btnRefreshFile,
                new Separator(),
                createTitleLabel("Indisponibilités du jour"),
                indispoList
        );
        return box;
    }

    private void styleFields() {
        String fieldStyle =
                "-fx-background-color: " + FX_FIELD_BG + ";"
                        + "-fx-text-fill: " + FX_TEXT + ";"
                        + "-fx-border-color: " + FX_BORDER + ";"
                        + "-fx-border-radius: 6;"
                        + "-fx-background-radius: 6;"
                        + "-fx-padding: 5 8 5 8;";

        for (TextField tf : List.of(txtIdMedecin, txtMotifIndispo, txtIdPatient, txtHeureRdv, txtIdRdvAction, txtNouvelleHeure)) {
            tf.setStyle(fieldStyle);
        }
        datePicker.setStyle(fieldStyle);
        cbStatut.setStyle(fieldStyle);
    }

    private void styleLists() {
        String listStyle =
                "-fx-background-color: " + FX_FIELD_BG + ";"
                        + "-fx-control-inner-background: " + FX_FIELD_BG + ";"
                        + "-fx-border-color: " + FX_BORDER + ";"
                        + "-fx-border-radius: 6;"
                        + "-fx-background-radius: 6;";
        fileAttenteList.setStyle(listStyle);
        indispoList.setStyle(listStyle);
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

    private Button createPrimaryButton(String text) {
        Button btn = new Button(text);
        btn.setStyle(
                "-fx-background-color: " + FX_PRIMARY + ";"
                        + "-fx-text-fill: " + FX_SURFACE + ";"
                        + "-fx-font-weight: bold;"
                        + "-fx-background-radius: 6;"
                        + "-fx-padding: 6 12 6 12;"
                        + "-fx-cursor: hand;"
        );
        btn.setOnMouseEntered(e -> btn.setStyle(
                "-fx-background-color: " + FX_PRIMARY_HOVER + ";"
                        + "-fx-text-fill: " + FX_SURFACE + ";"
                        + "-fx-font-weight: bold;"
                        + "-fx-background-radius: 6;"
                        + "-fx-padding: 6 12 6 12;"
                        + "-fx-cursor: hand;"
        ));
        btn.setOnMouseExited(e -> btn.setStyle(
                "-fx-background-color: " + FX_PRIMARY + ";"
                        + "-fx-text-fill: " + FX_SURFACE + ";"
                        + "-fx-font-weight: bold;"
                        + "-fx-background-radius: 6;"
                        + "-fx-padding: 6 12 6 12;"
                        + "-fx-cursor: hand;"
        ));
        return btn;
    }

    private Button createAccentButton(String text) {
        Button btn = new Button(text);
        btn.setStyle(
                "-fx-background-color: " + FX_ACCENT + ";"
                        + "-fx-text-fill: " + FX_SURFACE + ";"
                        + "-fx-font-weight: bold;"
                        + "-fx-background-radius: 6;"
                        + "-fx-padding: 6 12 6 12;"
                        + "-fx-cursor: hand;"
        );
        return btn;
    }

    private Button createSecondaryButton(String text) {
        Button btn = new Button(text);
        btn.setStyle(
                "-fx-background-color: " + FX_ACCENT_SOFT + ";"
                        + "-fx-text-fill: " + FX_PRIMARY + ";"
                        + "-fx-border-color: " + FX_BORDER + ";"
                        + "-fx-border-radius: 6;"
                        + "-fx-background-radius: 6;"
                        + "-fx-padding: 6 10 6 10;"
                        + "-fx-cursor: hand;"
        );
        return btn;
    }

    private void planifierNouveauRdv() {
        Long idMedecin = parseLong(txtIdMedecin.getText(), "ID Médecin");
        Long idPatient = parseLong(txtIdPatient.getText(), "ID Patient");
        LocalTime heure = parseTime(txtHeureRdv.getText(), "Heure RDV");
        LocalDate date = getSelectedDate();
        if (idMedecin == null || idPatient == null || heure == null) return;

        try {
            rdvService.planifierRdv(idPatient, idMedecin, LocalDateTime.of(date, heure));
            txtIdPatient.clear();
            rafraichirTout();
        } catch (RuntimeException ex) {
            showError("Planification impossible", ex.getMessage());
        }
    }

    private void marquerRdvArrive() {
        Long idRdv = parseLong(txtIdRdvAction.getText(), "ID RDV");
        if (idRdv == null) return;

        try {
            if (!rdvService.marquerArrive(idRdv)) {
                showError("Action impossible", "RDV introuvable ou non modifiable.");
                return;
            }
            rafraichirTout();
        } catch (RuntimeException ex) {
            showError("Erreur", ex.getMessage());
        }
    }

    private void modifierStatutRdv() {
        Long idRdv = parseLong(txtIdRdvAction.getText(), "ID RDV");
        StatutRDV statut = cbStatut.getValue();
        if (idRdv == null || statut == null) return;

        try {
            if (!rdvService.changerStatut(idRdv, statut)) {
                showError("Action impossible", "Changement de statut refusé.");
                return;
            }
            rafraichirTout();
        } catch (RuntimeException ex) {
            showError("Erreur", ex.getMessage());
        }
    }

    private void replanifierExistantRdv() {
        Long idRdv = parseLong(txtIdRdvAction.getText(), "ID RDV");
        LocalTime heure = parseTime(txtNouvelleHeure.getText(), "Nouvelle heure");
        LocalDate date = getSelectedDate();
        if (idRdv == null || heure == null) return;

        try {
            rdvService.replanifierRdv(idRdv, LocalDateTime.of(date, heure));
            rafraichirTout();
        } catch (RuntimeException ex) {
            showError("Replanification impossible", ex.getMessage());
        }
    }

    private void annulerExistantRdv() {
        Long idRdv = parseLong(txtIdRdvAction.getText(), "ID RDV");
        if (idRdv == null) return;

        try {
            if (!rdvService.annulerRdv(idRdv)) {
                showError("Annulation impossible", "RDV introuvable.");
                return;
            }
            rafraichirTout();
        } catch (RuntimeException ex) {
            showError("Erreur", ex.getMessage());
        }
    }

    private void ajouterIndispo(LocalTime heureDebut, LocalTime heureFin) {
        Long idMedecin = parseLong(txtIdMedecin.getText(), "ID Médecin");
        LocalDate date = getSelectedDate();
        if (idMedecin == null) return;

        try {
            LocalDateTime debut = LocalDateTime.of(date, heureDebut);
            LocalDateTime fin = LocalDateTime.of(date, heureFin);
            String motif = txtMotifIndispo.getText().isBlank()
                    ? "Indisponibilité médecin"
                    : txtMotifIndispo.getText().trim();

            rdvService.declarerIndisponibilite(idMedecin, debut, fin, motif);
            txtMotifIndispo.clear();
            rafraichirTout();
        } catch (RuntimeException ex) {
            showError("Déclaration impossible", ex.getMessage());
        }
    }

    private void supprimerIndispoSelectionnee() {
        Indisponibilite selected = indispoList.getSelectionModel().getSelectedItem();
        if (selected == null || selected.getIdIndispo() == null) {
            showError("Sélection requise", "Choisis une indisponibilité dans la liste.");
            return;
        }

        try {
            rdvService.supprimerIndisponibilite(selected.getIdIndispo());
            rafraichirTout();
        } catch (RuntimeException ex) {
            showError("Suppression impossible", ex.getMessage());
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
                    entry.setInterval(rdv.getDateHeure(), rdv.getDateHeure().plusMinutes(30));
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
            showError("Chargement agenda impossible", ex.getMessage());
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
            showError("Valeur invalide", fieldName + " doit être un nombre valide.");
            return null;
        }
    }

    private LocalTime parseTime(String raw, String fieldName) {
        try {
            return LocalTime.parse(raw.trim());
        } catch (Exception ex) {
            showError("Format invalide", fieldName + " doit être au format HH:mm (ex: 09:30).");
            return null;
        }
    }

    private void showError(String title, String message) {
        Platform.runLater(() -> {
            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setTitle("DentalPro");
            alert.setHeaderText(title);
            alert.setContentText(message);
            alert.showAndWait();
        });
    }
}