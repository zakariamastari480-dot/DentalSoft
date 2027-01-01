package ma.dentalPro.ui.modules.patient.view;

import java.awt.*;
import java.lang.reflect.Method;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import ma.dentalPro.dto.patient.response.PatientDetailsDto;
import ma.dentalPro.ui.view.palette.Theme;

public class MedicalRecordPanel extends JPanel {

    private static final DateTimeFormatter DATE_TIME_FORMATTER =
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final List<?> rendezVous;
    private final Object ordonnanceService;
    private final Long dossierId;
    private DefaultTableModel ordonnancesModel;
    private JLabel ordonnancesCountLabel;

    public MedicalRecordPanel(PatientDetailsDto patient, Runnable back) {
        this(patient, Collections.emptyList(), back, null, null);
    }

    public MedicalRecordPanel(PatientDetailsDto patient, Runnable back, Runnable edit) {
        this(patient, Collections.emptyList(), back, edit, null);
    }

    public MedicalRecordPanel(PatientDetailsDto patient,
                              List<?> rendezVous,
                              Runnable back,
                              Runnable edit) {
        this(patient, rendezVous, back, edit, null);
    }

    public MedicalRecordPanel(PatientDetailsDto patient,
                              Runnable back,
                              Runnable edit,
                              Object ordonnanceService) {
        this(patient, Collections.emptyList(), back, edit, ordonnanceService);
    }

    public MedicalRecordPanel(PatientDetailsDto patient,
                              List<?> rendezVous,
                              Runnable back,
                              Runnable edit,
                              Object ordonnanceService) {
        super(new BorderLayout(Theme.SPACE_MD, Theme.SPACE_MD));
        this.rendezVous = rendezVous == null ? Collections.emptyList() : rendezVous;
        this.ordonnanceService = ordonnanceService;
        this.dossierId = (patient != null && patient.dossierMedical() != null)
                ? patient.dossierMedical().id()
                : null;

        setBackground(Theme.BACKGROUND);
        setBorder(BorderFactory.createEmptyBorder(
                Theme.SPACE_MD, Theme.SPACE_MD, Theme.SPACE_MD, Theme.SPACE_MD));
        add(buildHeader(patient, back, edit), BorderLayout.NORTH);
        add(buildPatientProfile(patient), BorderLayout.WEST);
        add(buildMedicalTabs(), BorderLayout.CENTER);
        add(buildStatistics(), BorderLayout.SOUTH);

        reloadOrdonnances();
    }

    private JPanel buildHeader(PatientDetailsDto patient, Runnable back, Runnable edit) {
        var dossier = patient.dossierMedical();
        var header = new JPanel(new BorderLayout(Theme.SPACE_MD, 0));
        header.setBackground(Theme.SURFACE);
        header.setBorder(Theme.cardBorder());

        var backButton = Theme.actionButton("Patients", Theme.Symbol.BACK, false);
        backButton.addActionListener(_ -> back.run());
        header.add(backButton, BorderLayout.WEST);

        var titles = new JPanel(new GridLayout(0, 1));
        titles.setOpaque(false);
        var title = new JLabel("Dossier médical — " + patient.nomComplet(),
                Theme.symbol(Theme.Symbol.DOSSIER, 27, Theme.ACCENT), JLabel.LEFT);
        title.setFont(Theme.font(Font.BOLD, 26));
        title.setForeground(Theme.TEXT);

        var metadata = new JLabel("N° " + value(dossier == null ? null : dossier.numero())
                + "   •   Créé le " + Theme.formatDateTime(dossier == null ? null : dossier.dateCreation())
                + "   •   Dernière mise à jour "
                + Theme.formatDateTime(dossier == null ? null : dossier.dateDerniereMiseAJour()));
        metadata.setFont(Theme.font(Font.PLAIN, 13));
        metadata.setForeground(Theme.TEXT_MUTED);

        titles.add(title);
        titles.add(metadata);
        header.add(titles, BorderLayout.CENTER);

        if (edit != null && dossier != null) {
            var editButton = Theme.actionButton("Modifier le dossier", Theme.Symbol.EDIT, true);
            editButton.addActionListener(_ -> edit.run());
            header.add(editButton, BorderLayout.EAST);
        }
        return header;
    }

    private JPanel buildPatientProfile(PatientDetailsDto patient) {
        var profile = new JPanel(new BorderLayout(0, Theme.SPACE_MD));
        profile.setBackground(Theme.SURFACE);
        profile.setPreferredSize(new Dimension(275, 0));
        profile.setBorder(Theme.cardBorder());

        var heading = new JLabel("Patient propriétaire",
                Theme.symbol(Theme.Symbol.PATIENT, 20, Theme.ACCENT), JLabel.LEFT);
        heading.setFont(Theme.font(Font.BOLD, 18));
        profile.add(heading, BorderLayout.NORTH);

        var fields = new JPanel(new GridLayout(0, 1, 0, Theme.SPACE_SM));
        fields.setOpaque(false);
        profileLine(fields, "Identité", patient.nomComplet(), Theme.Symbol.PATIENT);
        profileLine(fields, "CIN", patient.cin(), Theme.Symbol.ID_CARD);
        profileLine(fields, "Téléphone", patient.telephone(), Theme.Symbol.PHONE);
        profileLine(fields, "Email", patient.email(), Theme.Symbol.EMAIL);
        profileLine(fields, "Groupe sanguin", patient.groupeSanguin(), Theme.Symbol.BLOOD);
        profileLine(fields, "Mutuelle", patient.mutuelle(), Theme.Symbol.INSURANCE);
        profile.add(fields, BorderLayout.CENTER);

        var risks = new JPanel(new GridLayout(0, 1, 0, Theme.SPACE_XS));
        risks.setOpaque(false);
        var riskTitle = new JLabel("Antécédents importants",
                Theme.symbol(Theme.Symbol.ANTECEDENT, 17, Theme.ERROR), JLabel.LEFT);
        riskTitle.setFont(Theme.font(Font.BOLD, 14));
        risks.add(riskTitle);

        if (patient.antecedents().isEmpty()) {
            risks.add(new JLabel("Aucun antécédent déclaré"));
        } else {
            patient.antecedents().forEach(item -> {
                var label = new JLabel("• [" + item.priorite() + "] " + item.libelle());
                label.setFont(Theme.font(Font.PLAIN, 12));
                label.setForeground(item.priorite().name().equals("CRITIQUE") ? Theme.ERROR : Theme.TEXT);
                risks.add(label);
            });
        }
        profile.add(risks, BorderLayout.SOUTH);
        return profile;
    }

    private JTabbedPane buildMedicalTabs() {
        var tabs = new JTabbedPane(JTabbedPane.TOP, JTabbedPane.SCROLL_TAB_LAYOUT);
        tabs.setFont(Theme.font(Font.BOLD, 14));
        tabs.setBackground(Theme.SURFACE);
        tabs.setForeground(Theme.TEXT);

        tabs.addTab("Rendez-vous", Theme.symbol(Theme.Symbol.APPOINTMENT, 17, Theme.PRIMARY),
                buildRendezVousTab());
        addTab(tabs, "Consultations", Theme.Symbol.CONSULTATION,
                "L'historique des consultations apparaîtra ici.");

        tabs.addTab("Ordonnances", Theme.symbol(Theme.Symbol.PRESCRIPTION, 17, Theme.PRIMARY),
                buildOrdonnancesTab());

        addTab(tabs, "Certificats", Theme.Symbol.CERTIFICATE,
                "Les certificats médicaux apparaîtront ici.");
        addTab(tabs, "Situation financière", Theme.Symbol.FINANCE,
                "Les règlements, factures et soldes apparaîtront ici.");
        return tabs;
    }

    private JComponent buildRendezVousTab() {
        if (rendezVous.isEmpty()) {
            return buildEmptyTabPanel(Theme.Symbol.APPOINTMENT,
                    "Les rendez-vous de ce patient apparaîtront ici.");
        }

        String[] columns = {"ID", "Date / Heure", "Statut", "Médecin"};
        DefaultTableModel model = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        for (Object item : rendezVous) {
            Object rawId = invokeFirst(item, "getIdRdv", "idRdv", "getId", "id");
            Object rawDate = invokeFirst(item, "getDateHeure", "dateHeure", "getDate", "date");
            Object rawStatut = invokeFirst(item, "getStatut", "statut");
            Object rawMedecin = invokeFirst(item, "getIdMedecin", "idMedecin", "getMedecinId", "medecinId");

            String idStr = rawId != null ? "#" + rawId : "-";
            String dateStr = formatDateValue(rawDate);
            String statutStr = rawStatut != null ? rawStatut.toString() : "Non renseigné";
            String medecinStr = rawMedecin != null ? "Dr #" + rawMedecin : "Non renseigné";

            model.addRow(new Object[]{idStr, dateStr, statutStr, medecinStr});
        }

        JTable table = new JTable(model);
        table.setRowHeight(28);
        table.setFont(Theme.font(Font.PLAIN, 13));
        table.getTableHeader().setFont(Theme.font(Font.BOLD, 13));

        JPanel wrapper = new JPanel(new BorderLayout(Theme.SPACE_SM, Theme.SPACE_SM));
        wrapper.setBackground(Theme.SURFACE);
        wrapper.setBorder(BorderFactory.createEmptyBorder(
                Theme.SPACE_SM, Theme.SPACE_SM, Theme.SPACE_SM, Theme.SPACE_SM));
        wrapper.add(new JScrollPane(table), BorderLayout.CENTER);
        return wrapper;
    }

    private Object invokeFirst(Object target, String... methodNames) {
        if (target == null) {
            return null;
        }
        for (String name : methodNames) {
            try {
                Method m = target.getClass().getMethod(name);
                return m.invoke(target);
            } catch (ReflectiveOperationException ignored) {
                // Essaie le nom suivant
            }
        }
        return null;
    }

    private String formatDateValue(Object rawDate) {
        if (rawDate == null) {
            return "Non renseigné";
        }
        if (rawDate instanceof LocalDateTime ldt) {
            return ldt.format(DATE_TIME_FORMATTER);
        }
        return rawDate.toString();
    }

    private JPanel buildOrdonnancesTab() {
        var panel = new JPanel(new BorderLayout(Theme.SPACE_SM, Theme.SPACE_SM));
        panel.setBackground(Theme.SURFACE);
        panel.setBorder(BorderFactory.createEmptyBorder(
                Theme.SPACE_SM, Theme.SPACE_SM, Theme.SPACE_SM, Theme.SPACE_SM));

        ordonnancesModel = new DefaultTableModel(
                new Object[]{"ID", "Référence", "Consultation", "Date"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        var table = new JTable(ordonnancesModel);
        table.setRowHeight(26);
        panel.add(new JScrollPane(table), BorderLayout.CENTER);

        var actions = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        actions.setOpaque(false);
        var refreshBtn = Theme.actionButton("Actualiser", Theme.Symbol.REFRESH, false);
        refreshBtn.addActionListener(_ -> reloadOrdonnances());
        actions.add(refreshBtn);
        panel.add(actions, BorderLayout.SOUTH);

        return panel;
    }

    private void reloadOrdonnances() {
        if (ordonnancesModel == null || ordonnanceService == null || dossierId == null) {
            return;
        }
        new SwingWorker<List<?>, Void>() {
            @Override
            protected List<?> doInBackground() {
                return fetchOrdonnances(ordonnanceService, dossierId);
            }

            @Override
            protected void done() {
                try {
                    var rows = get();
                    ordonnancesModel.setRowCount(0);
                    for (var item : rows) {
                        ordonnancesModel.addRow(mapOrdonnanceRow(item));
                    }
                    if (ordonnancesCountLabel != null) {
                        ordonnancesCountLabel.setText(String.valueOf(rows.size()));
                    }
                } catch (Exception ex) {
                    ex.printStackTrace();
                }
            }
        }.execute();
    }

    private List<?> fetchOrdonnances(Object service, Long id) {
        String[] candidates = {"findByDossierId", "findByDossierMedicalId", "getByDossierId", "findAllByDossierId"};
        for (String name : candidates) {
            try {
                Method m = service.getClass().getMethod(name, Long.class);
                Object result = m.invoke(service, id);
                if (result instanceof List<?> list) {
                    return list;
                }
            } catch (NoSuchMethodException ignored) {
            } catch (Exception ex) {
                ex.printStackTrace();
                break;
            }
        }
        return Collections.emptyList();
    }

    private Object[] mapOrdonnanceRow(Object item) {
        if (item == null) {
            return new Object[]{"-", "-", "-", "-"};
        }
        Object id = readProp(item, "id", "getId");
        Object ref = readProp(item, "reference", "getReference", "numero", "getNumero");
        Object consult = readProp(item, "consultationId", "getConsultationId", "idConsultation");
        Object date = readProp(item, "dateEmission", "getDateEmission", "dateCreation", "getDateCreation");
        return new Object[]{
                value(id),
                value(ref),
                value(consult),
                value(date)
        };
    }

    private Object readProp(Object target, String... names) {
        for (String name : names) {
            try {
                Method m = target.getClass().getMethod(name);
                return m.invoke(target);
            } catch (Exception ignored) {
            }
        }
        return "-";
    }

    private JPanel buildEmptyTabPanel(Theme.Symbol symbol, String emptyMessage) {
        var empty = new JPanel(new GridLayout(0, 1));
        empty.setBackground(Theme.SURFACE);
        var message = new JLabel(emptyMessage, Theme.symbol(symbol, 42, Theme.ACCENT), JLabel.CENTER);
        message.setFont(Theme.font(Font.PLAIN, 16));
        message.setForeground(Theme.TEXT_MUTED);
        message.setHorizontalTextPosition(JLabel.CENTER);
        message.setVerticalTextPosition(JLabel.BOTTOM);
        message.setIconTextGap(Theme.SPACE_MD);
        empty.add(message);
        return empty;
    }

    private void addTab(JTabbedPane tabs, String title, Theme.Symbol symbol, String emptyMessage) {
        tabs.addTab(title, Theme.symbol(symbol, 17, Theme.PRIMARY),
                buildEmptyTabPanel(symbol, emptyMessage));
    }

    private JPanel buildStatistics() {
        var footer = new JPanel(new FlowLayout(FlowLayout.CENTER, Theme.SPACE_MD, 0));
        footer.setOpaque(false);
        footer.add(stat(String.valueOf(rendezVous.size()), "Rendez-vous", Theme.Symbol.APPOINTMENT, null));
        footer.add(stat("0", "Consultations", Theme.Symbol.CONSULTATION, null));

        var ordCard = stat("0", "Ordonnances", Theme.Symbol.PRESCRIPTION, label -> ordonnancesCountLabel = label);
        footer.add(ordCard);

        footer.add(stat("0", "Certificats", Theme.Symbol.CERTIFICATE, null));
        footer.add(stat("0,00 DH", "Solde", Theme.Symbol.FINANCE, null));
        return footer;
    }

    private JPanel stat(String value, String label, Theme.Symbol symbol, Consumer<JLabel> captureLabel) {
        var card = new JPanel(new GridLayout(0, 1));
        card.setBackground(Theme.SURFACE);
        card.setPreferredSize(new Dimension(145, 62));
        card.setBorder(BorderFactory.createLineBorder(Theme.BORDER));
        var number = new JLabel(value, Theme.symbol(symbol, 15, Theme.ACCENT), JLabel.CENTER);
        number.setFont(Theme.font(Font.BOLD, 17));
        number.setForeground(Theme.PRIMARY);
        if (captureLabel != null) {
            captureLabel.accept(number);
        }
        var caption = new JLabel(label, JLabel.CENTER);
        caption.setForeground(Theme.TEXT_MUTED);
        caption.setFont(Theme.font(Font.PLAIN, 11));
        card.add(number);
        card.add(caption);
        return card;
    }

    private void profileLine(JPanel panel, String label, Object content, Theme.Symbol symbol) {
        var line = new JLabel("<html><b>" + label + "</b><br>" + value(content) + "</html>",
                Theme.symbol(symbol, 16, Theme.PRIMARY), JLabel.LEFT);
        line.setFont(Theme.font(Font.PLAIN, 13));
        line.setIconTextGap(Theme.SPACE_SM);
        panel.add(line);
    }

    private String value(Object value) {
        return value == null || value.toString().isBlank() ? "Non renseigné" : value.toString();
    }
}