package ma.dentalPro.ui.modules.patient.view;

import java.awt.*;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.function.Consumer;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import ma.dentalPro.dto.patient.response.DossierAntecedentDto;
import ma.dentalPro.dto.patient.response.PatientDetailsDto;
import ma.dentalPro.ui.view.palette.Theme;
import ma.dentalPro.ui.view.palette.alert.Alert;

/** Espace de travail complet du dossier médical d'un patient. */
public class MedicalRecordPanel extends JPanel {

    private JTabbedPane medicalTabs;
    private boolean clinique = true;

    public MedicalRecordPanel(PatientDetailsDto patient, Runnable back) {
        this(patient, back, null);
    }

    public MedicalRecordPanel(PatientDetailsDto patient, Runnable back, Runnable edit) {
        this(patient, List.of(), back, edit, null);
    }

    public MedicalRecordPanel(PatientDetailsDto patient, List<DossierAntecedentDto> dossierAntecedents,
                              Runnable back, Runnable edit,
                              Consumer<DossierAntecedentDto> editAntecedent) {
        this(patient, dossierAntecedents, back, edit, editAntecedent, null);
    }

    /**
     * Onglet supplémentaire fourni par l'extérieur (documents, historique…).
     * {@code atEnd} = false : juste après « Antécédents » ; true : après les autres onglets.
     */
    public record ExtraTab(String title, Theme.Symbol symbol, JComponent component, boolean atEnd) { }

    public MedicalRecordPanel(PatientDetailsDto patient, List<DossierAntecedentDto> dossierAntecedents,
                              Runnable back, Runnable edit,
                              Consumer<DossierAntecedentDto> editAntecedent,
                              Runnable addAntecedent) {
        this(patient, dossierAntecedents, back, edit, editAntecedent, addAntecedent, List.of());
    }

    public MedicalRecordPanel(PatientDetailsDto patient, List<DossierAntecedentDto> dossierAntecedents,
                              Runnable back, Runnable edit,
                              Consumer<DossierAntecedentDto> editAntecedent,
                              Runnable addAntecedent, List<ExtraTab> extraTabs) {
        super(new BorderLayout(Theme.SPACE_MD, Theme.SPACE_MD));
        this.clinique = dossierAntecedents != null;
        setBackground(Theme.BACKGROUND);
        setBorder(BorderFactory.createEmptyBorder(
                Theme.SPACE_MD, Theme.SPACE_MD, Theme.SPACE_MD, Theme.SPACE_MD));
        add(buildHeader(patient, back, edit), BorderLayout.NORTH);
        add(buildPatientProfile(patient), BorderLayout.WEST);
        medicalTabs = buildMedicalTabs(dossierAntecedents, editAntecedent, addAntecedent,
                extraTabs == null ? List.of() : extraTabs);
        add(medicalTabs, BorderLayout.CENTER);
        add(buildStatistics(), BorderLayout.SOUTH);
    }

    /** Rouvre un onglet précis après le rechargement du dossier. */
    public void selectTab(String title) {
        int index = medicalTabs.indexOfTab(title);
        if (index >= 0) medicalTabs.setSelectedIndex(index);
    }

    private JPanel buildHeader(PatientDetailsDto patient, Runnable back, Runnable edit) {
        var dossier = patient.dossierMedical();
        var header = new JPanel(new BorderLayout(Theme.SPACE_MD, 0));
        header.setBackground(Theme.SURFACE); header.setBorder(Theme.cardBorder());
        var backButton = Theme.actionButton("Patients", Theme.Symbol.BACK, false);
        backButton.addActionListener(event -> back.run());
        header.add(backButton, BorderLayout.WEST);

        var titles = new JPanel(new GridLayout(0, 1)); titles.setOpaque(false);
        var title = new JLabel((clinique ? "Dossier médical — " : "Fiche patient — ") + patient.nomComplet(),
                Theme.symbol(Theme.Symbol.DOSSIER, 27, Theme.ACCENT), JLabel.LEFT);
        title.setFont(Theme.font(java.awt.Font.BOLD, 26)); title.setForeground(Theme.TEXT);
        var metadata = new JLabel(!clinique ? "Informations administratives" : "N° " + value(dossier == null ? null : dossier.numero())
                + "   •   Créé le " + Theme.formatDateTime(dossier == null ? null : dossier.dateCreation())
                + "   •   Dernière mise à jour "
                + Theme.formatDateTime(dossier == null ? null : dossier.dateDerniereMiseAJour()));
        metadata.setFont(Theme.font(java.awt.Font.PLAIN, 13)); metadata.setForeground(Theme.TEXT_MUTED);
        titles.add(title); titles.add(metadata); header.add(titles, BorderLayout.CENTER);

        if (edit != null && dossier != null) {
            var editButton = Theme.actionButton("Modifier le dossier", Theme.Symbol.EDIT, true);
            editButton.addActionListener(event -> edit.run()); header.add(editButton, BorderLayout.EAST);
        }
        return header;
    }

    private JPanel buildPatientProfile(PatientDetailsDto patient) {
        var profile = new JPanel(new BorderLayout(0, Theme.SPACE_MD));
        profile.setBackground(Theme.SURFACE); profile.setPreferredSize(new Dimension(275, 0));
        profile.setBorder(Theme.cardBorder());
        var heading = new JLabel("Patient propriétaire",
                Theme.symbol(Theme.Symbol.PATIENT, 20, Theme.ACCENT), JLabel.LEFT);
        heading.setFont(Theme.font(java.awt.Font.BOLD, 18)); profile.add(heading, BorderLayout.NORTH);

        var fields = new JPanel(new GridLayout(0, 1, 0, Theme.SPACE_SM)); fields.setOpaque(false);
        profileLine(fields, "Identité", patient.nomComplet(), Theme.Symbol.PATIENT);
        profileLine(fields, "CIN", patient.cin(), Theme.Symbol.ID_CARD);
        profileLine(fields, "Téléphone", patient.telephone(), Theme.Symbol.PHONE);
        profileLine(fields, "Email", patient.email(), Theme.Symbol.EMAIL);
        profileLine(fields, "Groupe sanguin", patient.groupeSanguin(), Theme.Symbol.BLOOD);
        profileLine(fields, "Mutuelle", patient.mutuelle(), Theme.Symbol.INSURANCE);
        profile.add(fields, BorderLayout.CENTER);

        var risks = new JPanel(new GridLayout(0, 1, 0, Theme.SPACE_XS)); risks.setOpaque(false);
        var riskTitle = new JLabel("Antécédents importants",
                Theme.symbol(Theme.Symbol.ANTECEDENT, 17, Theme.ERROR), JLabel.LEFT);
        riskTitle.setFont(Theme.font(java.awt.Font.BOLD, 14)); risks.add(riskTitle);
        if (patient.antecedents().isEmpty()) {
            risks.add(new JLabel("Aucun antécédent déclaré"));
        } else {
            patient.antecedents().forEach(item -> {
                var label = new JLabel("• [" + item.priorite() + "] " + item.libelle());
                label.setFont(Theme.font(java.awt.Font.PLAIN, 12));
                label.setForeground(item.priorite().name().equals("CRITIQUE") ? Theme.ERROR : Theme.TEXT);
                risks.add(label);
            });
        }
        if (clinique) profile.add(risks, BorderLayout.SOUTH);
        return profile;
    }

    private JTabbedPane buildMedicalTabs(List<DossierAntecedentDto> dossierAntecedents,
                                         Consumer<DossierAntecedentDto> editAntecedent,
                                         Runnable addAntecedent, List<ExtraTab> extraTabs) {
        var tabs = new JTabbedPane(JTabbedPane.TOP, JTabbedPane.SCROLL_TAB_LAYOUT);
        tabs.setFont(Theme.font(java.awt.Font.BOLD, 14));
        tabs.setBackground(Theme.SURFACE); tabs.setForeground(Theme.TEXT);
        if (clinique) {
            tabs.addTab("Antécédents", Theme.symbol(Theme.Symbol.ANTECEDENT, 17, Theme.PRIMARY),
                    buildAntecedentsTab(dossierAntecedents, editAntecedent, addAntecedent));
        }
        extraTabs.stream().filter(extra -> !extra.atEnd()).forEach(extra -> addExtraTab(tabs, extra));
        addTab(tabs, "Rendez-vous", Theme.Symbol.APPOINTMENT,
                "Les rendez-vous de ce patient apparaîtront ici.");
        if (clinique) {
            addTab(tabs, "Consultations", Theme.Symbol.CONSULTATION,
                    "Les consultations de ce patient apparaîtront ici.");
            addTab(tabs, "Ordonnances", Theme.Symbol.PRESCRIPTION,
                    "Les prescriptions et ordonnances apparaîtront ici.");
            addTab(tabs, "Certificats", Theme.Symbol.CERTIFICATE,
                    "Les certificats médicaux apparaîtront ici.");
        }
        addTab(tabs, "Situation financière", Theme.Symbol.FINANCE,
                "Les règlements, factures et soldes apparaîtront ici.");
        extraTabs.stream().filter(ExtraTab::atEnd).forEach(extra -> addExtraTab(tabs, extra));
        return tabs;
    }

    private void addExtraTab(JTabbedPane tabs, ExtraTab extra) {
        tabs.addTab(extra.title(), Theme.symbol(extra.symbol(), 17, Theme.PRIMARY), extra.component());
    }

    /** Onglet « Antécédents » : niveau de risque et commentaire propres à ce dossier. */
    private JPanel buildAntecedentsTab(List<DossierAntecedentDto> items,
                                       Consumer<DossierAntecedentDto> editAntecedent,
                                       Runnable addAntecedent) {
        var panel = new JPanel(new BorderLayout(0, Theme.SPACE_SM));
        panel.setBackground(Theme.SURFACE);
        panel.setBorder(BorderFactory.createEmptyBorder(
                Theme.SPACE_SM, Theme.SPACE_SM, Theme.SPACE_SM, Theme.SPACE_SM));
        var dateFormat = DateTimeFormatter.ofPattern("dd/MM/yyyy");
        var model = new DefaultTableModel(new Object[] {
                "Antécédent", "Type", "Priorité", "Niveau de risque", "Commentaire du patient", "Ajouté le"
        }, 0) {
            @Override public boolean isCellEditable(int row, int column) { return false; }
        };
        boolean restreint = editAntecedent == null;   // lecture seule : secrétaire
        for (var item : items) {
            var antecedent = item.antecedent();
            model.addRow(new Object[] {
                    antecedent.libelle(), antecedent.type(), antecedent.priorite(),
                    restreint ? "Réservé au médecin"
                            : item.niveauRisque() == null ? "Non défini" : item.niveauRisque().libelle(),
                    restreint ? "Réservé au médecin" : value(item.commentairePatient()),
                    item.dateAjout() == null ? "" : dateFormat.format(item.dateAjout())
            });
        }
        var table = new JTable(model);
        table.setFont(Theme.font(java.awt.Font.PLAIN, 14));
        table.setRowHeight(28);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.getTableHeader().setFont(Theme.font(java.awt.Font.BOLD, 14));
        table.getColumnModel().getColumn(4).setPreferredWidth(320);
        panel.add(new JScrollPane(table), BorderLayout.CENTER);

        var footer = new JPanel(new FlowLayout(FlowLayout.LEFT, Theme.SPACE_SM, 0));
        footer.setOpaque(false);
        var count = new JLabel(items.isEmpty()
                ? "Aucun antécédent déclaré pour ce dossier"
                : items.size() + " antécédent(s) dans ce dossier");
        count.setForeground(Theme.TEXT_MUTED);
        if (addAntecedent != null) {
            var addButton = Theme.actionButton("Ajouter un antécédent", Theme.Symbol.ADD, true);
            addButton.addActionListener(event -> addAntecedent.run());
            footer.add(addButton);
        }
        if (editAntecedent != null) {
            var editButton = Theme.actionButton("Modifier le niveau et le commentaire",
                    Theme.Symbol.EDIT, true);
            editButton.addActionListener(event -> {
                var row = table.getSelectedRow();
                if (row < 0) {
                    Alert.warning(this, "Sélectionnez d'abord un antécédent dans le tableau.");
                    return;
                }
                editAntecedent.accept(items.get(table.convertRowIndexToModel(row)));
            });
            footer.add(editButton);
        }
        footer.add(count);
        panel.add(footer, BorderLayout.SOUTH);
        return panel;
    }

    private void addTab(JTabbedPane tabs, String title, Theme.Symbol symbol, String emptyMessage) {
        var empty = new JPanel(new GridLayout(0, 1)); empty.setBackground(Theme.SURFACE);
        var message = new JLabel(emptyMessage, Theme.symbol(symbol, 42, Theme.ACCENT), JLabel.CENTER);
        message.setFont(Theme.font(java.awt.Font.PLAIN, 16));
        message.setForeground(Theme.TEXT_MUTED); message.setHorizontalTextPosition(JLabel.CENTER);
        message.setVerticalTextPosition(JLabel.BOTTOM); message.setIconTextGap(Theme.SPACE_MD);
        empty.add(message);
        tabs.addTab(title, Theme.symbol(symbol, 17, Theme.PRIMARY), empty);
    }

    private JPanel buildStatistics() {
        var footer = new JPanel(new FlowLayout(FlowLayout.CENTER, Theme.SPACE_MD, 0));
        footer.setOpaque(false);
        footer.add(stat("0", "Rendez-vous", Theme.Symbol.APPOINTMENT));
        footer.add(stat("0", "Consultations", Theme.Symbol.CONSULTATION));
        footer.add(stat("0", "Ordonnances", Theme.Symbol.PRESCRIPTION));
        footer.add(stat("0", "Certificats", Theme.Symbol.CERTIFICATE));
        footer.add(stat("0,00 DH", "Solde", Theme.Symbol.FINANCE));
        return footer;
    }

    private JPanel stat(String value, String label, Theme.Symbol symbol) {
        var card = new JPanel(new GridLayout(0, 1)); card.setBackground(Theme.SURFACE);
        card.setPreferredSize(new Dimension(145, 62));
        card.setBorder(BorderFactory.createLineBorder(Theme.BORDER));
        var number = new JLabel(value, Theme.symbol(symbol, 15, Theme.ACCENT), JLabel.CENTER);
        number.setFont(Theme.font(java.awt.Font.BOLD, 17)); number.setForeground(Theme.PRIMARY);
        var caption = new JLabel(label, JLabel.CENTER); caption.setForeground(Theme.TEXT_MUTED);
        caption.setFont(Theme.font(java.awt.Font.PLAIN, 11)); card.add(number); card.add(caption);
        return card;
    }

    private void profileLine(JPanel panel, String label, Object content, Theme.Symbol symbol) {
        var line = new JLabel("<html><b>" + label + "</b><br>" + value(content) + "</html>",
                Theme.symbol(symbol, 16, Theme.PRIMARY), JLabel.LEFT);
        line.setFont(Theme.font(java.awt.Font.PLAIN, 13)); line.setIconTextGap(Theme.SPACE_SM);
        panel.add(line);
    }

    private String value(Object value) {
        return value == null || value.toString().isBlank() ? "Non renseigné" : value.toString();
    }
}