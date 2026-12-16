package ma.dentalPro.ui.modules.patient.view;

import java.awt.*;
import javax.swing.*;
import ma.dentalPro.dto.patient.response.PatientDetailsDto;
import ma.dentalPro.ui.modules.certificat.controller.CertificatController;
import ma.dentalPro.ui.modules.certificat.view.CertificatView;
import ma.dentalPro.ui.modules.ordonnance.controller.OrdonnanceController;
import ma.dentalPro.ui.modules.ordonnance.view.OrdonnanceView;
import ma.dentalPro.ui.view.palette.Theme;

/** Espace de travail complet du dossier medical d'un patient. */
public class MedicalRecordPanel extends JPanel {

    private final OrdonnanceView ordonnanceView;
    private final OrdonnanceController ordonnanceController;

    private final CertificatView certificatView;
    private final CertificatController certificatController;

    private final JLabel lblOrdonnancesCount;
    private final JLabel lblCertificatsCount;

    public MedicalRecordPanel(PatientDetailsDto patient, Runnable back) {
        this(patient, back, null, null, null, null);
    }

    public MedicalRecordPanel(PatientDetailsDto patient, Runnable back, Runnable edit) {
        this(patient, back, edit, null, null, null);
    }

    public MedicalRecordPanel(
            PatientDetailsDto patient,
            Runnable back,
            Runnable edit,
            Object ordonnanceService,
            Object certificatService,
            Object medicamentService
    ) {
        super(new BorderLayout(Theme.SPACE_MD, Theme.SPACE_MD));
        setBackground(Theme.BACKGROUND);
        setBorder(BorderFactory.createEmptyBorder(
                Theme.SPACE_MD, Theme.SPACE_MD, Theme.SPACE_MD, Theme.SPACE_MD));

        this.ordonnanceView = new OrdonnanceView();
        this.ordonnanceController = new OrdonnanceController(ordonnanceView, ordonnanceService, medicamentService);

        this.certificatView = new CertificatView();
        this.certificatController = new CertificatController(certificatView, certificatService);

        this.lblOrdonnancesCount = createStatValueLabel("0", Theme.Symbol.PRESCRIPTION);
        this.lblCertificatsCount = createStatValueLabel("0", Theme.Symbol.CERTIFICATE);

        add(buildHeader(patient, back, edit), BorderLayout.NORTH);
        add(buildPatientProfile(patient), BorderLayout.WEST);
        add(buildMedicalTabs(), BorderLayout.CENTER);
        add(buildStatistics(), BorderLayout.SOUTH);

        bindPatientContext(patient);
    }

    private void bindPatientContext(PatientDetailsDto patient) {
        if (patient == null) {
            return;
        }
        var dossier = patient.dossierMedical();
        Object contextId = dossier != null && dossier.id() != null ? dossier.id() : patient.id();
        String label = "Patient : " + value(patient.nomComplet())
                + (dossier != null && dossier.numero() != null ? " — Dossier N° " + dossier.numero() : "");

        ordonnanceController.loadMedicamentsCatalog();
        ordonnanceController.setContextPatientOrDossier(contextId, label);
        certificatController.setContextPatientOrDossier(contextId, label);

        lblOrdonnancesCount.setText(String.valueOf(ordonnanceView.getHistoryTableModel().getRowCount()));
        lblCertificatsCount.setText(String.valueOf(certificatView.getTableModel().getRowCount()));
    }

    private JPanel buildHeader(PatientDetailsDto patient, Runnable back, Runnable edit) {
        var dossier = patient.dossierMedical();
        var header = new JPanel(new BorderLayout(Theme.SPACE_MD, 0));
        header.setBackground(Theme.SURFACE);
        header.setBorder(Theme.cardBorder());

        var backButton = Theme.actionButton("Patients", Theme.Symbol.BACK, false);
        backButton.addActionListener(event -> back.run());
        header.add(backButton, BorderLayout.WEST);

        var titles = new JPanel(new GridLayout(0, 1));
        titles.setOpaque(false);
        var title = new JLabel("Dossier medical — " + patient.nomComplet(),
                Theme.symbol(Theme.Symbol.DOSSIER, 27, Theme.ACCENT), JLabel.LEFT);
        title.setFont(Theme.font(java.awt.Font.BOLD, 26));
        title.setForeground(Theme.TEXT);

        var metadata = new JLabel("N° " + value(dossier == null ? null : dossier.numero())
                + "   •   Cree le " + Theme.formatDateTime(dossier == null ? null : dossier.dateCreation())
                + "   •   Derniere mise a jour "
                + Theme.formatDateTime(dossier == null ? null : dossier.dateDerniereMiseAJour()));
        metadata.setFont(Theme.font(java.awt.Font.PLAIN, 13));
        metadata.setForeground(Theme.TEXT_MUTED);

        titles.add(title);
        titles.add(metadata);
        header.add(titles, BorderLayout.CENTER);

        if (edit != null && dossier != null) {
            var editButton = Theme.actionButton("Modifier le dossier", Theme.Symbol.EDIT, true);
            editButton.addActionListener(event -> edit.run());
            header.add(editButton, BorderLayout.EAST);
        }
        return header;
    }

    private JPanel buildPatientProfile(PatientDetailsDto patient) {
        var profile = new JPanel(new BorderLayout(0, Theme.SPACE_MD));
        profile.setBackground(Theme.SURFACE);
        profile.setPreferredSize(new Dimension(275, 0));
        profile.setBorder(Theme.cardBorder());

        var heading = new JLabel("Patient proprietaire",
                Theme.symbol(Theme.Symbol.PATIENT, 20, Theme.ACCENT), JLabel.LEFT);
        heading.setFont(Theme.font(java.awt.Font.BOLD, 18));
        profile.add(heading, BorderLayout.NORTH);

        var fields = new JPanel(new GridLayout(0, 1, 0, Theme.SPACE_SM));
        fields.setOpaque(false);
        profileLine(fields, "Identite", patient.nomComplet(), Theme.Symbol.PATIENT);
        profileLine(fields, "CIN", patient.cin(), Theme.Symbol.ID_CARD);
        profileLine(fields, "Telephone", patient.telephone(), Theme.Symbol.PHONE);
        profileLine(fields, "Email", patient.email(), Theme.Symbol.EMAIL);
        profileLine(fields, "Groupe sanguin", patient.groupeSanguin(), Theme.Symbol.BLOOD);
        profileLine(fields, "Mutuelle", patient.mutuelle(), Theme.Symbol.INSURANCE);
        profile.add(fields, BorderLayout.CENTER);

        var risks = new JPanel(new GridLayout(0, 1, 0, Theme.SPACE_XS));
        risks.setOpaque(false);
        var riskTitle = new JLabel("Antecedents importants",
                Theme.symbol(Theme.Symbol.ANTECEDENT, 17, Theme.ERROR), JLabel.LEFT);
        riskTitle.setFont(Theme.font(java.awt.Font.BOLD, 14));
        risks.add(riskTitle);

        if (patient.antecedents().isEmpty()) {
            risks.add(new JLabel("Aucun antecedent declare"));
        } else {
            patient.antecedents().forEach(item -> {
                var label = new JLabel("• [" + item.priorite() + "] " + item.libelle());
                label.setFont(Theme.font(java.awt.Font.PLAIN, 12));
                label.setForeground(item.priorite().name().equals("CRITIQUE") ? Theme.ERROR : Theme.TEXT);
                risks.add(label);
            });
        }
        profile.add(risks, BorderLayout.SOUTH);
        return profile;
    }

    private JTabbedPane buildMedicalTabs() {
        var tabs = new JTabbedPane(JTabbedPane.TOP, JTabbedPane.SCROLL_TAB_LAYOUT);
        tabs.setFont(Theme.font(java.awt.Font.BOLD, 14));
        tabs.setBackground(Theme.SURFACE);
        tabs.setForeground(Theme.TEXT);

        addTab(tabs, "Rendez-vous", Theme.Symbol.APPOINTMENT,
                "Les rendez-vous de ce patient apparaitront ici.");
        addTab(tabs, "Consultations", Theme.Symbol.CONSULTATION,
                "L'historique des consultations apparaitra ici.");

        tabs.addTab("Ordonnances", Theme.symbol(Theme.Symbol.PRESCRIPTION, 17, Theme.PRIMARY), ordonnanceView);
        tabs.addTab("Certificats", Theme.symbol(Theme.Symbol.CERTIFICATE, 17, Theme.PRIMARY), certificatView);

        addTab(tabs, "Situation financiere", Theme.Symbol.FINANCE,
                "Les reglements, factures et soldes apparaitront ici.");
        return tabs;
    }

    private void addTab(JTabbedPane tabs, String title, Theme.Symbol symbol, String emptyMessage) {
        var empty = new JPanel(new GridLayout(0, 1));
        empty.setBackground(Theme.SURFACE);
        var message = new JLabel(emptyMessage, Theme.symbol(symbol, 42, Theme.ACCENT), JLabel.CENTER);
        message.setFont(Theme.font(java.awt.Font.PLAIN, 16));
        message.setForeground(Theme.TEXT_MUTED);
        message.setHorizontalTextPosition(JLabel.CENTER);
        message.setVerticalTextPosition(JLabel.BOTTOM);
        message.setIconTextGap(Theme.SPACE_MD);
        empty.add(message);
        tabs.addTab(title, Theme.symbol(symbol, 17, Theme.PRIMARY), empty);
    }

    private JPanel buildStatistics() {
        var footer = new JPanel(new FlowLayout(FlowLayout.CENTER, Theme.SPACE_MD, 0));
        footer.setOpaque(false);
        footer.add(statCard(createStatValueLabel("0", Theme.Symbol.APPOINTMENT), "Rendez-vous"));
        footer.add(statCard(createStatValueLabel("0", Theme.Symbol.CONSULTATION), "Consultations"));
        footer.add(statCard(lblOrdonnancesCount, "Ordonnances"));
        footer.add(statCard(lblCertificatsCount, "Certificats"));
        footer.add(statCard(createStatValueLabel("0,00 DH", Theme.Symbol.FINANCE), "Solde"));
        return footer;
    }

    private JLabel createStatValueLabel(String value, Theme.Symbol symbol) {
        var number = new JLabel(value, Theme.symbol(symbol, 15, Theme.ACCENT), JLabel.CENTER);
        number.setFont(Theme.font(java.awt.Font.BOLD, 17));
        number.setForeground(Theme.PRIMARY);
        return number;
    }

    private JPanel statCard(JLabel valueLabel, String label) {
        var card = new JPanel(new GridLayout(0, 1));
        card.setBackground(Theme.SURFACE);
        card.setPreferredSize(new Dimension(145, 62));
        card.setBorder(BorderFactory.createLineBorder(Theme.BORDER));
        var caption = new JLabel(label, JLabel.CENTER);
        caption.setForeground(Theme.TEXT_MUTED);
        caption.setFont(Theme.font(java.awt.Font.PLAIN, 11));
        card.add(valueLabel);
        card.add(caption);
        return card;
    }

    private void profileLine(JPanel panel, String label, Object content, Theme.Symbol symbol) {
        var line = new JLabel("<html><b>" + label + "</b><br>" + value(content) + "</html>",
                Theme.symbol(symbol, 16, Theme.PRIMARY), JLabel.LEFT);
        line.setFont(Theme.font(java.awt.Font.PLAIN, 13));
        line.setIconTextGap(Theme.SPACE_SM);
        panel.add(line);
    }

    private String value(Object value) {
        return value == null || value.toString().isBlank() ? "Non renseigne" : value.toString();
    }

    public OrdonnanceController getOrdonnanceController() {
        return ordonnanceController;
    }

    public CertificatController getCertificatController() {
        return certificatController;
    }
}