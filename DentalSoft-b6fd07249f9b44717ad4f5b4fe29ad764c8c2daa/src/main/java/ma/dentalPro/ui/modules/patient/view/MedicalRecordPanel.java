package ma.dentalPro.ui.modules.patient.view;

import java.awt.*;
import java.lang.reflect.Method;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import ma.dentalPro.config.ApplicationContext;
import ma.dentalPro.domain.Certificat;
import ma.dentalPro.domain.Medicament;
import ma.dentalPro.domain.Ordonnance;
import ma.dentalPro.domain.Prescription;
import ma.dentalPro.dto.patient.response.PatientDetailsDto;
import ma.dentalPro.repository.MedicamentRepository;
import ma.dentalPro.repository.PrescriptionRepository;
import ma.dentalPro.service.CertificatService;
import ma.dentalPro.service.OrdonnanceService;
import ma.dentalPro.service.impl.CertificatServiceImpl;
import ma.dentalPro.service.impl.OrdonnanceServiceImpl;
import ma.dentalPro.shared.RoleGuard;
import ma.dentalPro.ui.view.palette.Theme;
import ma.dentalPro.ui.view.palette.alert.Alert;

@SuppressWarnings({"unused", "SpellCheckingInspection"})
public class MedicalRecordPanel extends JPanel {

    private static final Logger LOGGER = Logger.getLogger(MedicalRecordPanel.class.getName());
    private static final int TAB_ORDONNANCES = 2;
    private static final int TAB_CERTIFICATS = 3;

    private final PatientDetailsDto patient;
    private final Runnable backAction;
    private final Runnable editAction;
    private final String currentRole;
    private final boolean canWriteMedical;
    private final boolean canExportDocuments;
    private final OrdonnanceService ordonnanceService;
    private final CertificatService certificatService;
    private final MedicamentRepository medicamentRepository;
    private final PrescriptionRepository prescriptionRepository;
    private JTabbedPane medicalTabs;

    public MedicalRecordPanel(PatientDetailsDto patient, Runnable back) {
        this(patient, back, null);
    }

    public MedicalRecordPanel(PatientDetailsDto patient, Runnable back, Runnable edit) {
        super(new BorderLayout(Theme.SPACE_MD, Theme.SPACE_MD));
        this.patient = patient;
        this.backAction = back;
        this.editAction = edit;
        this.currentRole = RoleGuard.getCurrentRole();
        this.canWriteMedical = RoleGuard.canManageMedicalActs(this.currentRole);
        this.canExportDocuments = RoleGuard.canExportDocuments(this.currentRole);
        this.ordonnanceService = resolveServiceBean(OrdonnanceService.class, OrdonnanceServiceImpl.class);
        this.certificatService = resolveServiceBean(CertificatService.class, CertificatServiceImpl.class);
        this.medicamentRepository = resolveBeanSafe(MedicamentRepository.class);
        this.prescriptionRepository = resolveBeanSafe(PrescriptionRepository.class);

        setBackground(Theme.BACKGROUND);
        setBorder(BorderFactory.createEmptyBorder(
                Theme.SPACE_MD, Theme.SPACE_MD, Theme.SPACE_MD, Theme.SPACE_MD));
        rebuildLayout(0);
    }

    private void applyMedicalWriteGuard(AbstractButton button) {
        button.setEnabled(canWriteMedical);
        if (!canWriteMedical) {
            button.setToolTipText("Accès refusé : réservé au médecin (rôle actuel : " + currentRole + ").");
        }
    }

    private boolean ensureReadyForMedicalAction(Object service, String serviceName) {
        if (!canWriteMedical) {
            Alert.warning(this, "Action réservée au médecin (rôle actuel : " + currentRole + ").");
            return false;
        }
        if (service == null) {
            Alert.warning(this, serviceName + " indisponible.");
            return false;
        }
        return true;
    }

    private void rebuildLayout(int activeTabIndex) {
        removeAll();
        add(buildHeader(patient, backAction, editAction), BorderLayout.NORTH);
        add(buildPatientProfile(patient), BorderLayout.WEST);
        add(buildMedicalTabs(), BorderLayout.CENTER);
        add(buildStatistics(), BorderLayout.SOUTH);
        if (medicalTabs != null && activeTabIndex >= 0 && activeTabIndex < medicalTabs.getTabCount()) {
            medicalTabs.setSelectedIndex(activeTabIndex);
        }
        revalidate();
        repaint();
    }

    private JPanel buildHeader(PatientDetailsDto patient, Runnable back, Runnable edit) {
        var dossier = patient == null ? null : patient.dossierMedical();
        var header = new JPanel(new BorderLayout(Theme.SPACE_MD, 0));
        header.setBackground(Theme.SURFACE);
        header.setBorder(Theme.cardBorder());

        var backButton = Theme.actionButton("Patients", Theme.Symbol.BACK, false);
        backButton.addActionListener(e -> {
            if (back != null) back.run();
        });
        header.add(backButton, BorderLayout.WEST);

        var titles = new JPanel(new GridLayout(0, 1));
        titles.setOpaque(false);
        String nomComplet = patient == null ? "—" : patient.nomComplet();
        var title = new JLabel("Dossier médical — " + nomComplet,
                Theme.symbol(Theme.Symbol.DOSSIER, 27, Theme.ACCENT), JLabel.LEFT);
        title.setFont(Theme.font(Font.BOLD, 26));
        title.setForeground(Theme.TEXT);

        var metadata = new JLabel("N° " + value(dossier == null ? null : dossier.numero())
                + "   •   Créé le " + Theme.formatDateTime(dossier == null ? null : dossier.dateCreation())
                + "   •   Dernière mise à jour "
                + Theme.formatDateTime(dossier == null ? null : dossier.dateDerniereMiseAJour())
                + "   •   Rôle : " + currentRole);
        metadata.setFont(Theme.font(Font.PLAIN, 13));
        metadata.setForeground(Theme.TEXT_MUTED);

        titles.add(title);
        titles.add(metadata);
        header.add(titles, BorderLayout.CENTER);

        if (edit != null && dossier != null) {
            var editButton = Theme.actionButton("Modifier le dossier", Theme.Symbol.EDIT, true);
            applyMedicalWriteGuard(editButton);
            editButton.addActionListener(e -> {
                if (!canWriteMedical) {
                    Alert.warning(this, "Action réservée au médecin (rôle actuel : " + currentRole + ").");
                    return;
                }
                edit.run();
            });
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
        if (patient != null) {
            profileLine(fields, "Identité", patient.nomComplet(), Theme.Symbol.PATIENT);
            profileLine(fields, "CIN", patient.cin(), Theme.Symbol.ID_CARD);
            profileLine(fields, "Téléphone", patient.telephone(), Theme.Symbol.PHONE);
            profileLine(fields, "Email", patient.email(), Theme.Symbol.EMAIL);
            String groupe = patient.groupeSanguin() == null ? null : patient.groupeSanguin().name();
            profileLine(fields, "Groupe sanguin", groupe, Theme.Symbol.BLOOD);
            profileLine(fields, "Mutuelle", patient.mutuelle(), Theme.Symbol.INSURANCE);
        }
        profile.add(fields, BorderLayout.CENTER);

        var risks = new JPanel(new GridLayout(0, 1, 0, Theme.SPACE_XS));
        risks.setOpaque(false);
        var riskTitle = new JLabel("Antécédents importants",
                Theme.symbol(Theme.Symbol.ANTECEDENT, 17, Theme.ERROR), JLabel.LEFT);
        riskTitle.setFont(Theme.font(Font.BOLD, 14));
        risks.add(riskTitle);
        if (patient == null || patient.antecedents().isEmpty()) {
            risks.add(new JLabel("Aucun antécédent déclaré"));
        } else {
            patient.antecedents().forEach(item -> {
                var label = new JLabel("• [" + item.priorite() + "] " + item.libelle());
                label.setFont(Theme.font(Font.PLAIN, 12));
                label.setForeground("CRITIQUE".equals(item.priorite().name()) ? Theme.ERROR : Theme.TEXT);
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

        addEmptyTab(tabs, "Rendez-vous", Theme.Symbol.APPOINTMENT,
                "Les rendez-vous de ce patient apparaîtront ici.");
        addEmptyTab(tabs, "Consultations", Theme.Symbol.CONSULTATION,
                "L'historique des consultations apparaîtra ici.");

        tabs.addTab("Ordonnances", Theme.symbol(Theme.Symbol.PRESCRIPTION, 17, Theme.PRIMARY),
                buildOrdonnancesTab());
        tabs.addTab("Certificats", Theme.symbol(Theme.Symbol.CERTIFICATE, 17, Theme.PRIMARY),
                buildCertificatsTab());

        addEmptyTab(tabs, "Situation financière", Theme.Symbol.FINANCE,
                "Les règlements, factures et soldes apparaîtront ici.");

        this.medicalTabs = tabs;
        return tabs;
    }

    private JTable createReadOnlyTable(Object[] columns) {
        var model = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int col) {
                return false;
            }
        };
        var table = new JTable(model);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setRowHeight(24);
        return table;
    }

    private JComponent buildOrdonnancesTab() {
        Long dossierId = resolveDossierId();
        List<Ordonnance> items = safeListOrdonnances();

        JTable table = createReadOnlyTable(new Object[]{"ID", "Date création", "Réf / Dossier", "Remarques"});
        DefaultTableModel model = (DefaultTableModel) table.getModel();
        for (Ordonnance o : items) {
            model.addRow(new Object[]{o.getId(), o.getDateCreation(),
                    o.getDossierMedicalId(), o.getRemarques()});
        }

        JTextField txtRemarques = new JTextField();
        txtRemarques.setEnabled(canWriteMedical);
        JButton btnAddOrdInline = buildAddOrdInlineButton(dossierId, txtRemarques);
        applyMedicalWriteGuard(btnAddOrdInline);

        var rowOrd = new JPanel(new BorderLayout(6, 0));
        rowOrd.setOpaque(false);
        rowOrd.add(new JLabel("Remarques :"), BorderLayout.WEST);
        rowOrd.add(txtRemarques, BorderLayout.CENTER);
        rowOrd.add(btnAddOrdInline, BorderLayout.EAST);

        var topForm = new JPanel(new GridLayout(2, 1, 0, 6));
        topForm.setOpaque(false);
        topForm.add(rowOrd);
        topForm.add(buildPrescriptionInlineBar(table));

        var btnAdd = new JButton("Ajouter (Popup)");
        applyMedicalWriteGuard(btnAdd);
        btnAdd.addActionListener(e -> {
            if (!ensureReadyForMedicalAction(ordonnanceService, "OrdonnanceService")) return;
            Ordonnance ord = showOrdonnanceDialog(resolveTargetDocumentId(dossierId));
            if (ord == null) return;
            runWithErrorHandling("Création ordonnance popup impossible", "Création impossible.", () -> {
                ordonnanceService.creerOrdonnance(ord);
                rebuildLayout(TAB_ORDONNANCES);
            });
        });

        var btnPrescriptions = new JButton("Prescriptions");
        applyMedicalWriteGuard(btnPrescriptions);
        btnPrescriptions.addActionListener(e -> {
            if (!ensureReadyForMedicalAction(ordonnanceService, "OrdonnanceService")) return;
            Long id = requireSelection(table, "Sélectionnez une ordonnance.");
            if (id != null) openPrescriptionsManager(id);
        });

        var btnValider = new JButton("Valider");
        applyMedicalWriteGuard(btnValider);
        btnValider.addActionListener(e -> {
            if (!ensureReadyForMedicalAction(ordonnanceService, "OrdonnanceService")) return;
            Long id = requireSelection(table, "Sélectionnez une ordonnance.");
            if (id == null) return;
            runWithErrorHandling("Validation ordonnance impossible", "Validation impossible.", () -> {
                ordonnanceService.validerOrdonnance(id);
                Alert.info(this, "Ordonnance #" + id + " validée.");
                rebuildLayout(TAB_ORDONNANCES);
            });
        });

        var btnExportZip = new JButton("Exporter ZIP (PDF)");
        btnExportZip.setEnabled(canExportDocuments);
        btnExportZip.addActionListener(e -> exportZipAction(
                table, ordonnanceService, "OrdonnanceService",
                "Sélectionnez une ordonnance à exporter.", "Export ZIP ordonnance impossible",
                id -> ordonnanceService.exporterPdfCompresse(id, chooseOutputDir())));

        var btnDelete = new JButton("Supprimer");
        applyMedicalWriteGuard(btnDelete);
        btnDelete.addActionListener(e -> deleteSelectedDocument(
                table, ordonnanceService, "OrdonnanceService",
                "Sélectionnez une ordonnance à supprimer.", "Suppression ordonnance impossible",
                List.of("supprimerOrdonnance", "deleteById", "supprimer"), TAB_ORDONNANCES));

        var btnRefresh = new JButton("Actualiser");
        btnRefresh.addActionListener(e -> rebuildLayout(TAB_ORDONNANCES));

        var panel = new JPanel(new BorderLayout(0, 8));
        panel.setBackground(Theme.SURFACE);
        panel.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        panel.add(topForm, BorderLayout.NORTH);
        panel.add(new JScrollPane(table), BorderLayout.CENTER);
        panel.add(buildActionsBar(btnAdd, btnPrescriptions, btnValider, btnExportZip, btnDelete, btnRefresh),
                BorderLayout.SOUTH);
        return panel;
    }

    private JButton buildAddOrdInlineButton(Long dossierId, JTextField txtRemarques) {
        JButton btn = new JButton("Ajouter Ord.");
        btn.addActionListener(e -> {
            if (!ensureReadyForMedicalAction(ordonnanceService, "OrdonnanceService")) return;
            Ordonnance ord = new Ordonnance();
            ord.setDossierMedicalId(resolveTargetDocumentId(dossierId));
            ord.setDateCreation(LocalDate.now());
            ord.setRemarques(txtRemarques.getText().trim());
            runWithErrorHandling("Création ordonnance impossible", "Création impossible.", () -> {
                ordonnanceService.creerOrdonnance(ord);
                txtRemarques.setText("");
                rebuildLayout(TAB_ORDONNANCES);
            });
        });
        return btn;
    }

    private JPanel buildPrescriptionInlineBar(JTable table) {
        JTextField txtMedId = new JTextField(6);
        txtMedId.setEnabled(canWriteMedical);
        JSpinner spnQte = new JSpinner(new SpinnerNumberModel(1, 1, 500, 1));
        spnQte.setEnabled(canWriteMedical);
        ((JSpinner.DefaultEditor) spnQte.getEditor()).getTextField().setColumns(4);
        JTextField txtPosologie = new JTextField();
        txtPosologie.setEnabled(canWriteMedical);
        JButton btnAddPresInline = new JButton("Ajouter Presc.");
        applyMedicalWriteGuard(btnAddPresInline);
        btnAddPresInline.addActionListener(e -> {
            if (!ensureReadyForMedicalAction(ordonnanceService, "OrdonnanceService")) return;
            Long ordId = requireSelection(table, "Sélectionnez une ordonnance dans le tableau.");
            if (ordId == null) return;
            try {
                Long medId = Long.parseLong(txtMedId.getText().trim());
                String posologie = txtPosologie.getText().trim();
                if (posologie.isEmpty()) {
                    Alert.warning(this, "Entrez la posologie.");
                    return;
                }
                Prescription p = new Prescription();
                p.setMedicamentId(medId);
                p.setQuantite((Integer) spnQte.getValue());
                p.setPosologie(posologie);
                ordonnanceService.ajouterPrescription(ordId, p);
                txtMedId.setText("");
                txtPosologie.setText("");
                Alert.info(this, "Prescription ajoutée à l'ordonnance #" + ordId + ".");
            } catch (NumberFormatException ex) {
                Alert.warning(this, "ID médicament invalide.");
            } catch (RuntimeException ex) {
                logAndShowError("Ajout prescription impossible", ex, "Ajout impossible.");
            }
        });

        var rowPres = new JPanel(new GridBagLayout());
        rowPres.setOpaque(false);
        var gbc = new GridBagConstraints();
        gbc.insets = new Insets(0, 0, 0, 6);
        gbc.gridy = 0;

        gbc.gridx = 0; gbc.weightx = 0; gbc.fill = GridBagConstraints.NONE;
        rowPres.add(new JLabel("Méd ID :"), gbc);
        gbc.gridx = 1; gbc.weightx = 0.15; gbc.fill = GridBagConstraints.HORIZONTAL;
        rowPres.add(txtMedId, gbc);

        gbc.gridx = 2; gbc.weightx = 0; gbc.fill = GridBagConstraints.NONE;
        rowPres.add(new JLabel("Qté :"), gbc);
        gbc.gridx = 3; gbc.weightx = 0; gbc.fill = GridBagConstraints.NONE;
        rowPres.add(spnQte, gbc);

        gbc.gridx = 4; gbc.weightx = 0; gbc.fill = GridBagConstraints.NONE;
        rowPres.add(new JLabel("Posologie :"), gbc);
        gbc.gridx = 5; gbc.weightx = 0.85; gbc.fill = GridBagConstraints.HORIZONTAL;
        rowPres.add(txtPosologie, gbc);

        gbc.gridx = 6; gbc.weightx = 0; gbc.insets = new Insets(0, 0, 0, 0);
        rowPres.add(btnAddPresInline, gbc);
        return rowPres;
    }

    private void addFormRow(JPanel form, GridBagConstraints gbc, int row, String label, Component field) {
        gbc.gridx = 0;
        gbc.gridy = row;
        gbc.weightx = 0.35;
        form.add(new JLabel(label), gbc);

        gbc.gridx = 1;
        gbc.weightx = 0.65;
        form.add(field, gbc);
    }

    private Ordonnance showOrdonnanceDialog(Long dossierId) {
        Window owner = SwingUtilities.getWindowAncestor(this);
        JDialog dialog = new JDialog(owner, "Nouvelle ordonnance", Dialog.ModalityType.APPLICATION_MODAL);
        dialog.setSize(440, 220);
        dialog.setLocationRelativeTo(owner);

        JTextField dateField = new JTextField(LocalDate.now().toString());
        JTextArea remarquesArea = new JTextArea(3, 25);
        remarquesArea.setLineWrap(true);
        remarquesArea.setWrapStyleWord(true);

        JPanel form = new JPanel(new GridBagLayout());
        form.setBorder(BorderFactory.createEmptyBorder(12, 12, 6, 12));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 5, 5, 5);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        addFormRow(form, gbc, 0, "Date (AAAA-MM-JJ) :", dateField);
        addFormRow(form, gbc, 1, "Remarques :", new JScrollPane(remarquesArea));

        final Ordonnance[] result = {null};
        JButton btnOk = new JButton("Créer");
        JButton btnCancel = new JButton("Annuler");
        btnCancel.addActionListener(e -> dialog.dispose());
        btnOk.addActionListener(e -> {
            LocalDate date = parseDateOrWarn(dialog, dateField.getText());
            if (date == null) return;
            Ordonnance ord = new Ordonnance();
            ord.setDossierMedicalId(dossierId);
            ord.setDateCreation(date);
            ord.setRemarques(remarquesArea.getText().trim());
            result[0] = ord;
            dialog.dispose();
        });

        dialog.setLayout(new BorderLayout());
        dialog.add(form, BorderLayout.CENTER);
        dialog.add(buildActionsBar(btnCancel, btnOk), BorderLayout.SOUTH);
        dialog.setVisible(true);
        return result[0];
    }

    private void openPrescriptionsManager(Long ordonnanceId) {
        Window owner = SwingUtilities.getWindowAncestor(this);
        JDialog dialog = new JDialog(owner, "Prescriptions — Ordonnance #" + ordonnanceId,
                Dialog.ModalityType.APPLICATION_MODAL);
        dialog.setSize(620, 380);
        dialog.setLocationRelativeTo(owner);

        JTable pTable = createReadOnlyTable(new Object[]{"ID", "Médicament ID", "Quantité", "Posologie"});
        DefaultTableModel pModel = (DefaultTableModel) pTable.getModel();
        reloadPrescriptionsModel(ordonnanceId, pModel);

        JButton btnAddMed = buildAddMedButton(dialog, ordonnanceId, pModel);
        applyMedicalWriteGuard(btnAddMed);
        JButton btnClose = new JButton("Fermer");
        btnClose.addActionListener(e -> dialog.dispose());

        dialog.setLayout(new BorderLayout(0, 8));
        dialog.add(new JScrollPane(pTable), BorderLayout.CENTER);
        dialog.add(buildActionsBar(btnAddMed, btnClose), BorderLayout.SOUTH);
        dialog.setVisible(true);
    }

    private JButton buildAddMedButton(JDialog dialog, Long ordonnanceId, DefaultTableModel pModel) {
        JButton btnAddMed = new JButton("Ajouter médicament");
        btnAddMed.addActionListener(e -> {
            if (!ensureReadyForMedicalAction(ordonnanceService, "OrdonnanceService")) return;
            Prescription p = showPrescriptionDialog(dialog);
            if (p == null) return;
            runWithErrorHandling("Ajout prescription impossible", "Ajout impossible.", () -> {
                ordonnanceService.ajouterPrescription(ordonnanceId, p);
                reloadPrescriptionsModel(ordonnanceId, pModel);
                Alert.info(dialog, "Prescription ajoutée.");
            });
        });
        return btnAddMed;
    }

    private void reloadPrescriptionsModel(Long ordonnanceId, DefaultTableModel model) {
        model.setRowCount(0);
        if (prescriptionRepository == null) return;
        for (Prescription item : prescriptionRepository.findByOrdonnanceId(ordonnanceId)) {
            model.addRow(new Object[]{item.getId(), item.getMedicamentId(),
                    item.getQuantite(), item.getPosologie()});
        }
    }

    private Prescription showPrescriptionDialog(Window owner) {
        JDialog dialog = new JDialog(owner, "Nouvelle prescription", Dialog.ModalityType.APPLICATION_MODAL);
        dialog.setSize(450, 220);
        dialog.setLocationRelativeTo(owner);

        List<Medicament> actifs = medicamentRepository != null
                ? medicamentRepository.findAll().stream().filter(Medicament::isActif).toList()
                : List.of();

        JComboBox<Medicament> medCombo = null;
        JTextField medIdField = null;
        if (!actifs.isEmpty()) {
            medCombo = new JComboBox<>(actifs.toArray(new Medicament[0]));
            medCombo.setRenderer((list, val, idx, sel, foc) -> {
                String txt = val == null ? "" : val.getNomCommercial() + " (" + val.getDosage() + ")";
                JLabel lbl = new JLabel(txt);
                lbl.setOpaque(true);
                if (sel) {
                    lbl.setBackground(list.getSelectionBackground());
                    lbl.setForeground(list.getSelectionForeground());
                }
                return lbl;
            });
        } else {
            medIdField = new JTextField();
        }

        JSpinner qteSpinner = new JSpinner(new SpinnerNumberModel(1, 1, 1000, 1));
        JTextField posologieField = new JTextField();

        JPanel form = new JPanel(new GridLayout(3, 2, 8, 10));
        form.setBorder(BorderFactory.createEmptyBorder(14, 14, 8, 14));
        form.add(new JLabel(medCombo != null ? "Médicament actif :" : "ID médicament actif :"));
        form.add(medCombo != null ? medCombo : medIdField);
        form.add(new JLabel("Quantité :"));
        form.add(qteSpinner);
        form.add(new JLabel("Posologie :"));
        form.add(posologieField);

        final Prescription[] result = {null};
        final JComboBox<Medicament> finalCombo = medCombo;
        final JTextField finalMedId = medIdField;

        JButton btnOk = new JButton("Ajouter");
        JButton btnCancel = new JButton("Annuler");
        btnCancel.addActionListener(e -> dialog.dispose());
        btnOk.addActionListener(e -> {
            Long medId = resolveMedicamentId(dialog, finalCombo, finalMedId);
            if (medId == null) return;
            String posologie = posologieField.getText().trim();
            if (posologie.isEmpty()) {
                Alert.warning(dialog, "La posologie est obligatoire.");
                return;
            }
            Prescription p = new Prescription();
            p.setMedicamentId(medId);
            p.setQuantite((Integer) qteSpinner.getValue());
            p.setPosologie(posologie);
            result[0] = p;
            dialog.dispose();
        });

        dialog.setLayout(new BorderLayout());
        dialog.add(form, BorderLayout.CENTER);
        dialog.add(buildActionsBar(btnCancel, btnOk), BorderLayout.SOUTH);
        dialog.setVisible(true);
        return result[0];
    }

    private Long resolveMedicamentId(JDialog dialog, JComboBox<Medicament> combo, JTextField field) {
        if (combo != null) {
            Medicament selected = (Medicament) combo.getSelectedItem();
            if (selected == null) {
                Alert.warning(dialog, "Sélectionnez un médicament actif.");
                return null;
            }
            return selected.getIdMedicament();
        }
        try {
            return Long.parseLong(field.getText().trim());
        } catch (NumberFormatException ex) {
            Alert.warning(dialog, "ID médicament invalide.");
            return null;
        }
    }

    private JComponent buildCertificatsTab() {
        Long dossierId = resolveDossierId();
        List<Certificat> items = safeListCertificats();

        JTable table = createReadOnlyTable(new Object[]{"ID", "Date émission", "Durée (j)", "Motif", "Dossier"});
        DefaultTableModel model = (DefaultTableModel) table.getModel();
        for (Certificat c : items) {
            model.addRow(new Object[]{c.getId(), c.getDateEmission(),
                    c.getDureeReposJours(), c.getMotif(), c.getDossierMedicalId()});
        }

        JSpinner spnDuree = new JSpinner(new SpinnerNumberModel(3, 0, 365, 1));
        spnDuree.setEnabled(canWriteMedical);
        ((JSpinner.DefaultEditor) spnDuree.getEditor()).getTextField().setColumns(4);
        JTextField txtMotif = new JTextField();
        txtMotif.setEnabled(canWriteMedical);
        JButton btnAddCertInline = buildAddCertInlineButton(dossierId, spnDuree, txtMotif);
        applyMedicalWriteGuard(btnAddCertInline);

        var certBar = new JPanel(new GridBagLayout());
        certBar.setOpaque(false);
        var gbc = new GridBagConstraints();
        gbc.insets = new Insets(0, 0, 0, 6);
        gbc.gridy = 0;

        gbc.gridx = 0; gbc.weightx = 0; gbc.fill = GridBagConstraints.NONE;
        certBar.add(new JLabel("Durée (j) :"), gbc);
        gbc.gridx = 1; gbc.weightx = 0;
        certBar.add(spnDuree, gbc);

        gbc.gridx = 2; gbc.weightx = 0;
        certBar.add(new JLabel("Motif :"), gbc);
        gbc.gridx = 3; gbc.weightx = 1.0; gbc.fill = GridBagConstraints.HORIZONTAL;
        certBar.add(txtMotif, gbc);

        gbc.gridx = 4; gbc.weightx = 0; gbc.fill = GridBagConstraints.NONE;
        gbc.insets = new Insets(0, 0, 0, 0);
        certBar.add(btnAddCertInline, gbc);

        var btnAdd = new JButton("Ajouter (Popup)");
        applyMedicalWriteGuard(btnAdd);
        btnAdd.addActionListener(e -> {
            if (!ensureReadyForMedicalAction(certificatService, "CertificatService")) return;
            Certificat cert = showCertificatDialog(resolveTargetDocumentId(dossierId), null);
            if (cert == null) return;
            runWithErrorHandling("Création certificat popup impossible", "Création impossible.", () -> {
                certificatService.creerCertificat(cert);
                rebuildLayout(TAB_CERTIFICATS);
            });
        });

        var btnModifier = new JButton("Modifier");
        applyMedicalWriteGuard(btnModifier);
        btnModifier.addActionListener(e -> {
            if (!ensureReadyForMedicalAction(certificatService, "CertificatService")) return;
            Long id = requireSelection(table, "Sélectionnez un certificat.");
            if (id == null) return;
            Certificat existant = certificatService.trouverParId(id).orElse(null);
            if (existant == null) return;
            Long targetId = existant.getDossierMedicalId() != null
                    ? existant.getDossierMedicalId()
                    : resolveTargetDocumentId(dossierId);
            Certificat updated = showCertificatDialog(targetId, existant);
            if (updated == null) return;
            runWithErrorHandling("Modification certificat impossible", "Modification impossible.", () -> {
                certificatService.modifierCertificat(id, updated);
                rebuildLayout(TAB_CERTIFICATS);
            });
        });

        var btnExportZip = new JButton("Exporter ZIP (PDF)");
        btnExportZip.setEnabled(canExportDocuments);
        btnExportZip.addActionListener(e -> exportZipAction(
                table, certificatService, "CertificatService",
                "Sélectionnez un certificat à exporter.", "Export ZIP certificat impossible",
                id -> certificatService.exporterPdfCompresse(id, chooseOutputDir())));

        var btnDelete = new JButton("Supprimer");
        applyMedicalWriteGuard(btnDelete);
        btnDelete.addActionListener(e -> deleteSelectedDocument(
                table, certificatService, "CertificatService",
                "Sélectionnez un certificat à supprimer.", "Suppression certificat impossible",
                List.of("supprimerCertificat", "deleteById", "supprimer"), TAB_CERTIFICATS));

        var btnRefresh = new JButton("Actualiser");
        btnRefresh.addActionListener(e -> rebuildLayout(TAB_CERTIFICATS));

        var panel = new JPanel(new BorderLayout(0, 8));
        panel.setBackground(Theme.SURFACE);
        panel.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        panel.add(certBar, BorderLayout.NORTH);
        panel.add(new JScrollPane(table), BorderLayout.CENTER);
        panel.add(buildActionsBar(btnAdd, btnModifier, btnExportZip, btnDelete, btnRefresh),
                BorderLayout.SOUTH);
        return panel;
    }

    private JButton buildAddCertInlineButton(Long dossierId, JSpinner spnDuree, JTextField txtMotif) {
        JButton btn = new JButton("Ajouter Cert.");
        btn.addActionListener(e -> {
            if (!ensureReadyForMedicalAction(certificatService, "CertificatService")) return;
            Certificat cert = new Certificat();
            cert.setDossierMedicalId(resolveTargetDocumentId(dossierId));
            cert.setDateEmission(LocalDate.now());
            cert.setDureeReposJours((Integer) spnDuree.getValue());
            cert.setMotif(txtMotif.getText().trim());
            runWithErrorHandling("Création certificat impossible", "Création impossible.", () -> {
                certificatService.creerCertificat(cert);
                txtMotif.setText("");
                rebuildLayout(TAB_CERTIFICATS);
            });
        });
        return btn;
    }

    private Certificat showCertificatDialog(Long dossierId, Certificat existing) {
        Window owner = SwingUtilities.getWindowAncestor(this);
        JDialog dialog = new JDialog(owner,
                existing == null ? "Nouveau certificat" : "Modifier certificat #" + existing.getId(),
                Dialog.ModalityType.APPLICATION_MODAL);
        dialog.setSize(440, 240);
        dialog.setLocationRelativeTo(owner);

        JTextField dateField = new JTextField(
                existing != null && existing.getDateEmission() != null
                        ? existing.getDateEmission().toString()
                        : LocalDate.now().toString());
        JSpinner dureeSpinner = new JSpinner(new SpinnerNumberModel(
                existing != null ? existing.getDureeReposJours() : 3, 0, 365, 1));
        JTextArea motifArea = new JTextArea(existing != null ? nullToEmpty(existing.getMotif()) : "", 3, 25);
        motifArea.setLineWrap(true);
        motifArea.setWrapStyleWord(true);

        JPanel form = new JPanel(new GridBagLayout());
        form.setBorder(BorderFactory.createEmptyBorder(12, 12, 6, 12));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 5, 5, 5);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        addFormRow(form, gbc, 0, "Date (AAAA-MM-JJ) :", dateField);
        addFormRow(form, gbc, 1, "Durée repos (jours) :", dureeSpinner);
        addFormRow(form, gbc, 2, "Motif :", new JScrollPane(motifArea));

        final Certificat[] result = {null};
        JButton btnOk = new JButton(existing == null ? "Créer" : "Enregistrer");
        JButton btnCancel = new JButton("Annuler");
        btnCancel.addActionListener(e -> dialog.dispose());
        btnOk.addActionListener(e -> {
            LocalDate date = parseDateOrWarn(dialog, dateField.getText());
            if (date == null) return;
            Certificat cert = new Certificat();
            cert.setDossierMedicalId(dossierId);
            cert.setDateEmission(date);
            cert.setDureeReposJours((Integer) dureeSpinner.getValue());
            cert.setMotif(motifArea.getText().trim());
            result[0] = cert;
            dialog.dispose();
        });

        dialog.setLayout(new BorderLayout());
        dialog.add(form, BorderLayout.CENTER);
        dialog.add(buildActionsBar(btnCancel, btnOk), BorderLayout.SOUTH);
        dialog.setVisible(true);
        return result[0];
    }

    private JPanel buildStatistics() {
        var stats = new JPanel(new GridLayout(1, 4, Theme.SPACE_SM, 0));
        stats.setOpaque(false);
        stats.add(statCard("Ordonnances", String.valueOf(safeListOrdonnances().size())));
        stats.add(statCard("Certificats", String.valueOf(safeListCertificats().size())));
        stats.add(statCard("Rôle", currentRole));
        stats.add(statCard("Écriture médicale", canWriteMedical ? "Autorisée" : "Lecture seule"));
        return stats;
    }

    private JPanel statCard(String label, String value) {
        var card = new JPanel(new BorderLayout(0, 2));
        card.setBackground(Theme.SURFACE);
        card.setBorder(Theme.cardBorder());
        var lbl = new JLabel(label);
        lbl.setFont(Theme.font(Font.PLAIN, 12));
        lbl.setForeground(Theme.TEXT_MUTED);
        var val = new JLabel(value);
        val.setFont(Theme.font(Font.BOLD, 15));
        val.setForeground(Theme.TEXT);
        card.add(lbl, BorderLayout.NORTH);
        card.add(val, BorderLayout.CENTER);
        return card;
    }

    private JPanel buildActionsBar(JButton... buttons) {
        var bar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        bar.setOpaque(false);
        for (JButton btn : buttons) {
            bar.add(btn);
        }
        return bar;
    }

    private void profileLine(JPanel parent, String label, String val, Theme.Symbol symbol) {
        var row = new JPanel(new BorderLayout(6, 0));
        row.setOpaque(false);
        var left = new JLabel(label + " :", Theme.symbol(symbol, 14, Theme.TEXT_MUTED), JLabel.LEFT);
        left.setFont(Theme.font(Font.PLAIN, 12));
        left.setForeground(Theme.TEXT_MUTED);
        var right = new JLabel(value(val));
        right.setFont(Theme.font(Font.BOLD, 12));
        right.setForeground(Theme.TEXT);
        row.add(left, BorderLayout.WEST);
        row.add(right, BorderLayout.EAST);
        parent.add(row);
    }

    private void addEmptyTab(JTabbedPane tabs, String title, Theme.Symbol symbol, String message) {
        var panel = new JPanel(new GridBagLayout());
        panel.setBackground(Theme.SURFACE);
        var label = new JLabel(message);
        label.setFont(Theme.font(Font.PLAIN, 14));
        label.setForeground(Theme.TEXT_MUTED);
        panel.add(label);
        tabs.addTab(title, Theme.symbol(symbol, 17, Theme.PRIMARY), panel);
    }

    private Long resolveDossierId() {
        if (patient == null || patient.dossierMedical() == null) {
            return null;
        }
        return patient.dossierMedical().id();
    }

    private Long resolveTargetDocumentId(Long dossierId) {
        if (dossierId != null) return dossierId;
        return patient != null ? patient.id() : null;
    }

    private List<Ordonnance> safeListOrdonnances() {
        if (ordonnanceService == null) return Collections.emptyList();
        Long dossierId = resolveDossierId();
        Long patientId = patient != null ? patient.id() : null;
        try {
            if (dossierId != null) {
                List<Ordonnance> byDossier = ordonnanceService.listerParConsultation(dossierId);
                if (byDossier != null && !byDossier.isEmpty()) return byDossier;
            }
            if (patientId != null) {
                List<Ordonnance> byPatient = ordonnanceService.listerParPatient(patientId);
                if (byPatient != null && !byPatient.isEmpty()) return byPatient;
            }
            return invokeFindAll(ordonnanceService, Ordonnance.class);
        } catch (RuntimeException ex) {
            LOGGER.log(Level.WARNING, "Erreur chargement ordonnances", ex);
            return Collections.emptyList();
        }
    }

    private List<Certificat> safeListCertificats() {
        if (certificatService == null) return Collections.emptyList();
        Long dossierId = resolveDossierId();
        Long patientId = patient != null ? patient.id() : null;
        try {
            if (dossierId != null) {
                List<Certificat> byDossier = certificatService.listerParConsultation(dossierId);
                if (byDossier != null && !byDossier.isEmpty()) return byDossier;
            }
            if (patientId != null) {
                List<Certificat> byPatient = certificatService.listerParPatient(patientId);
                if (byPatient != null && !byPatient.isEmpty()) return byPatient;
            }
            return invokeFindAll(certificatService, Certificat.class);
        } catch (RuntimeException ex) {
            LOGGER.log(Level.WARNING, "Erreur chargement certificats", ex);
            return Collections.emptyList();
        }
    }

    @SuppressWarnings("unchecked")
    private <T> List<T> invokeFindAll(Object target, Class<T> elementType) {
        try {
            Method m = target.getClass().getMethod("findAll");
            Object res = m.invoke(target);
            if (res instanceof List<?> list) {
                return (List<T>) list;
            }
        } catch (ReflectiveOperationException | RuntimeException ignored) {
        }
        return Collections.emptyList();
    }

    private Long requireSelection(JTable table, String warningMessage) {
        int row = table.getSelectedRow();
        if (row < 0) {
            Alert.warning(this, warningMessage);
            return null;
        }
        Object val = table.getValueAt(row, 0);
        if (val instanceof Number num) return num.longValue();
        try {
            return Long.parseLong(Objects.toString(val, ""));
        } catch (NumberFormatException ex) {
            Alert.warning(this, "Identifiant invalide.");
            return null;
        }
    }

    private Path chooseOutputDir() {
        JFileChooser chooser = new JFileChooser();
        chooser.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);
        chooser.setDialogTitle("Choisir le dossier de sortie ZIP");
        int res = chooser.showSaveDialog(this);
        return res == JFileChooser.APPROVE_OPTION ? chooser.getSelectedFile().toPath() : Path.of("exports");
    }

    private void exportZipAction(
            JTable table,
            Object service,
            String serviceName,
            String selectMsg,
            String logMsg,
            Function<Long, Path> exporter
    ) {
        if (!canExportDocuments) {
            Alert.warning(this, "Export non autorisé pour le rôle : " + currentRole);
            return;
        }
        if (service == null) {
            Alert.warning(this, serviceName + " indisponible.");
            return;
        }
        Long id = requireSelection(table, selectMsg);
        if (id == null) return;
        runWithErrorHandling(logMsg, "Export ZIP impossible.", () -> {
            Path zip = exporter.apply(id);
            Alert.info(this, "Exporté vers : " + zip.toAbsolutePath());
        });
    }

    private void deleteSelectedDocument(
            JTable table,
            Object service,
            String serviceName,
            String selectMsg,
            String logMsg,
            List<String> methodNames,
            int tabIndex
    ) {
        if (!ensureReadyForMedicalAction(service, serviceName)) return;
        Long id = requireSelection(table, selectMsg);
        if (id == null) return;
        if (!Alert.confirm(this, "Confirmer la suppression #" + id + " ?")) return;
        runWithErrorHandling(logMsg, "Suppression impossible.", () -> {
            invokeDeleteById(service, methodNames, id);
            rebuildLayout(tabIndex);
        });
    }

    private void invokeDeleteById(Object target, List<String> methodNames, Long id) {
        for (String name : methodNames) {
            try {
                Method m = target.getClass().getMethod(name, Long.class);
                m.invoke(target, id);
                return;
            } catch (ReflectiveOperationException ignored) {
            }
        }
        throw new IllegalStateException("Méthode de suppression introuvable sur " + target.getClass().getSimpleName());
    }

    private LocalDate parseDateOrWarn(Component parent, String text) {
        try {
            return LocalDate.parse(text.trim());
        } catch (Exception ex) {
            Alert.warning(parent, "Format de date invalide (attendu : AAAA-MM-JJ).");
            return null;
        }
    }

    private void runWithErrorHandling(String logMsg, String userMsg, Runnable action) {
        try {
            action.run();
        } catch (RuntimeException ex) {
            logAndShowError(logMsg, ex, userMsg);
        }
    }

    private void logAndShowError(String logMsg, RuntimeException ex, String fallbackMsg) {
        LOGGER.log(Level.SEVERE, logMsg, ex);
        String detail = ex.getMessage();
        Alert.error(this, (detail == null || detail.isBlank()) ? fallbackMsg : detail);
    }

    private <T> T resolveServiceBean(Class<T> interfaceType, Class<? extends T> implType) {
        T bean = resolveBeanSafe(interfaceType);
        if (bean != null) return bean;
        return resolveBeanSafe(implType);
    }

    private <T> T resolveBeanSafe(Class<T> type) {
        try {
            ApplicationContext ctx = ApplicationContext.getInstance();
            if (ctx != null && ctx.isReady()) {
                return ctx.getBean(type);
            }
        } catch (RuntimeException ignored) {
        }
        return null;
    }

    private static String value(String v) {
        return (v == null || v.isBlank()) ? "—" : v;
    }

    private static String nullToEmpty(String v) {
        return v == null ? "" : v;
    }
}