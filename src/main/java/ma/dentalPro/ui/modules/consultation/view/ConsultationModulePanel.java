package ma.dentalPro.ui.modules.consultation.view;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.SwingWorker;
import javax.swing.table.DefaultTableModel;
import ma.dentalPro.domain.consultation.Acte;
import ma.dentalPro.domain.consultation.Consultation;
import ma.dentalPro.domain.consultation.Intervention;
import ma.dentalPro.domain.enums.StatutConsultation;
import ma.dentalPro.ui.modules.consultation.controller.ConsultationController;

public class ConsultationModulePanel extends JPanel {

    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final ConsultationController controller;

    private List<Consultation> consultationsCourantes = new ArrayList<>();
    private Consultation consultationSelectionnee;

    private final JButton btnDemarrer = new JButton("Démarrer");
    private final JComboBox<String> cmbFiltreStatut = new JComboBox<>(
            new String[] {"TOUTES", "EN_COURS", "CLOTUREE"}
    );
    private final JButton btnExtensionOdontogramme = new JButton("Odontogramme (Extension)");
    private final JLabel lblMessageEtat = new JLabel("Prêt. Cliquez sur « Démarrer » pour charger les consultations.");

    private final DefaultTableModel consultationsModel = new DefaultTableModel(
            new Object[] {"ID", "Dossier", "RDV", "Date", "Motif", "Statut"}, 0
    ) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable tableConsultations = new JTable(consultationsModel);
    private final JLabel lblResumePatients = new JLabel("Consultations / dossiers chargés : 0");

    private final JTextField txtIdDossier = new JTextField(10);
    private final JTextField txtIdMedecin = new JTextField(10);
    private final JTextField txtIdRdv = new JTextField(10);
    private final JTextField txtMotif = new JTextField(28);
    private final JTextArea txtObservation = new JTextArea(3, 28);
    private final JTextArea txtDiagnostic = new JTextArea(2, 28);
    private final JLabel lblStatutConsultation = new JLabel("NOUVELLE / EN_COURS");

    private final JButton btnNouvelle = new JButton("Nouvelle");
    private final JButton btnCreerConsultation = new JButton("Créer consultation");
    private final JButton btnEnregistrer = new JButton("Enregistrer");
    private final JButton btnCloturer = new JButton("Clôturer consultation");

    private final JComboBox<Acte> cmbActe = new JComboBox<>();
    private final JTextField txtNumeroDent = new JTextField(6);
    private final JTextField txtZoneDentaire = new JTextField(12);
    private final JTextField txtQuantite = new JTextField("1", 5);
    private final JTextField txtPrixApplique = new JTextField(8);
    private final JTextField txtRemise = new JTextField("0.00", 8);
    private final JTextField txtNoteIntervention = new JTextField(18);

    private final JButton btnAjouterIntervention = new JButton("Ajouter l'acte");
    private final JButton btnSupprimerIntervention = new JButton("Supprimer sélection");
    private final JLabel lblTotalConsultation = new JLabel("Total consultation : 0.00 MAD");

    private final DefaultTableModel interventionsModel = new DefaultTableModel(
            new Object[] {"ID", "Acte", "Dent", "Zone", "Qté", "Prix", "Remise", "Total", "Note"}, 0
    ) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable tableInterventions = new JTable(interventionsModel);

    public ConsultationModulePanel(ConsultationController controller) {
        this.controller = Objects.requireNonNull(controller, "ConsultationController est obligatoire");
        setLayout(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        add(construireBarreSuperieure(), BorderLayout.NORTH);
        add(construireZoneCentrale(), BorderLayout.CENTER);
        add(construireBarreStatut(), BorderLayout.SOUTH);

        attacherEvenements();
        mettreAJourEtatGrisage();
    }

    private JPanel construireBarreSuperieure() {
        JPanel panel = new JPanel(new BorderLayout(8, 8));
        panel.setBorder(BorderFactory.createTitledBorder("Module 3 — Consultations, Actes & Interventions"));

        JPanel actionsGauche = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        btnDemarrer.setFont(btnDemarrer.getFont().deriveFont(Font.BOLD));
        actionsGauche.add(btnDemarrer);
        actionsGauche.add(new JLabel("Filtrer par statut :"));
        actionsGauche.add(cmbFiltreStatut);

        JPanel actionsDroite = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 4));
        btnExtensionOdontogramme.setEnabled(false);
        btnExtensionOdontogramme.setToolTipText("Extension facultative odontogramme à activer en fin de parcours");
        actionsDroite.add(btnExtensionOdontogramme);

        panel.add(actionsGauche, BorderLayout.WEST);
        panel.add(actionsDroite, BorderLayout.EAST);
        return panel;
    }

    private JSplitPane construireZoneCentrale() {
        JPanel panneauGauche = new JPanel(new BorderLayout(6, 6));
        panneauGauche.setBorder(BorderFactory.createTitledBorder("Consultations & Dossiers / Patients"));
        panneauGauche.setPreferredSize(new Dimension(430, 0));

        tableConsultations.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        panneauGauche.add(new JScrollPane(tableConsultations), BorderLayout.CENTER);
        panneauGauche.add(lblResumePatients, BorderLayout.SOUTH);

        JPanel panneauDroite = new JPanel(new BorderLayout(8, 8));
        panneauDroite.add(construireFormulaireConsultation(), BorderLayout.NORTH);
        panneauDroite.add(construirePanneauInterventions(), BorderLayout.CENTER);

        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, panneauGauche, panneauDroite);
        split.setResizeWeight(0.36);
        return split;
    }

    private JPanel construireFormulaireConsultation() {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBorder(BorderFactory.createTitledBorder("Détails de la consultation"));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(4, 6, 4, 6);
        gbc.anchor = GridBagConstraints.WEST;
        gbc.fill = GridBagConstraints.HORIZONTAL;

        int row = 0;
        ajouterLabel(panel, gbc, row, 0, "ID Dossier * :");
        ajouterChamp(panel, gbc, row, 1, txtIdDossier);
        ajouterLabel(panel, gbc, row, 2, "ID Médecin * :");
        ajouterChamp(panel, gbc, row, 3, txtIdMedecin);

        row++;
        ajouterLabel(panel, gbc, row, 0, "ID RDV (optionnel) :");
        ajouterChamp(panel, gbc, row, 1, txtIdRdv);
        ajouterLabel(panel, gbc, row, 2, "Statut :");
        lblStatutConsultation.setFont(lblStatutConsultation.getFont().deriveFont(Font.BOLD));
        gbc.gridx = 3;
        gbc.gridy = row;
        panel.add(lblStatutConsultation, gbc);

        row++;
        ajouterLabel(panel, gbc, row, 0, "Motif :");
        gbc.gridx = 1;
        gbc.gridwidth = 3;
        panel.add(txtMotif, gbc);
        gbc.gridwidth = 1;

        row++;
        ajouterLabel(panel, gbc, row, 0, "Observation clinique :");
        txtObservation.setLineWrap(true);
        txtObservation.setWrapStyleWord(true);
        gbc.gridx = 1;
        gbc.gridwidth = 3;
        panel.add(new JScrollPane(txtObservation), gbc);
        gbc.gridwidth = 1;

        row++;
        ajouterLabel(panel, gbc, row, 0, "Diagnostic :");
        txtDiagnostic.setLineWrap(true);
        txtDiagnostic.setWrapStyleWord(true);
        gbc.gridx = 1;
        gbc.gridwidth = 3;
        panel.add(new JScrollPane(txtDiagnostic), gbc);
        gbc.gridwidth = 1;

        row++;
        JPanel boutons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 2));
        boutons.add(btnNouvelle);
        boutons.add(btnCreerConsultation);
        boutons.add(btnEnregistrer);
        boutons.add(btnCloturer);
        gbc.gridx = 0;
        gbc.gridy = row;
        gbc.gridwidth = 4;
        panel.add(boutons, gbc);

        return panel;
    }

    private JPanel construirePanneauInterventions() {
        JPanel panel = new JPanel(new BorderLayout(6, 6));
        panel.setBorder(BorderFactory.createTitledBorder("Actes réalisés / Interventions de la consultation"));

        JPanel formActe = new JPanel(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(3, 5, 3, 5);
        gbc.anchor = GridBagConstraints.WEST;
        gbc.fill = GridBagConstraints.HORIZONTAL;

        cmbActe.setRenderer((list, value, index, isSelected, cellHasFocus) -> {
            JLabel lbl = new JLabel(value == null ? "" : value.getLibelle() + " (" + value.getTarifBase() + " MAD)");
            if (isSelected) {
                lbl.setOpaque(true);
                lbl.setBackground(list.getSelectionBackground());
                lbl.setForeground(list.getSelectionForeground());
            }
            return lbl;
        });

        ajouterLabel(formActe, gbc, 0, 0, "Acte * :");
        gbc.gridx = 1;
        gbc.gridwidth = 3;
        formActe.add(cmbActe, gbc);
        gbc.gridwidth = 1;

        ajouterLabel(formActe, gbc, 0, 4, "Quantité * :");
        ajouterChamp(formActe, gbc, 0, 5, txtQuantite);

        ajouterLabel(formActe, gbc, 1, 0, "Dent (FDI) :");
        ajouterChamp(formActe, gbc, 1, 1, txtNumeroDent);
        ajouterLabel(formActe, gbc, 1, 2, "Zone dentaire :");
        ajouterChamp(formActe, gbc, 1, 3, txtZoneDentaire);
        ajouterLabel(formActe, gbc, 1, 4, "Prix (MAD) :");
        ajouterChamp(formActe, gbc, 1, 5, txtPrixApplique);

        ajouterLabel(formActe, gbc, 2, 0, "Remise (MAD) :");
        ajouterChamp(formActe, gbc, 2, 1, txtRemise);
        ajouterLabel(formActe, gbc, 2, 2, "Note :");
        gbc.gridx = 3;
        gbc.gridwidth = 2;
        formActe.add(txtNoteIntervention, gbc);
        gbc.gridwidth = 1;

        gbc.gridx = 5;
        gbc.gridy = 2;
        formActe.add(btnAjouterIntervention, gbc);

        tableInterventions.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);

        JPanel piedInterventions = new JPanel(new BorderLayout(8, 4));
        piedInterventions.add(btnSupprimerIntervention, BorderLayout.WEST);
        lblTotalConsultation.setFont(lblTotalConsultation.getFont().deriveFont(Font.BOLD, 14f));
        lblTotalConsultation.setHorizontalAlignment(SwingConstants.RIGHT);
        piedInterventions.add(lblTotalConsultation, BorderLayout.EAST);

        panel.add(formActe, BorderLayout.NORTH);
        panel.add(new JScrollPane(tableInterventions), BorderLayout.CENTER);
        panel.add(piedInterventions, BorderLayout.SOUTH);
        return panel;
    }

    private JPanel construireBarreStatut() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBorder(BorderFactory.createEmptyBorder(4, 6, 4, 6));
        lblMessageEtat.setForeground(new Color(0x1F, 0x4E, 0x79));
        panel.add(lblMessageEtat, BorderLayout.WEST);
        return panel;
    }

    private void ajouterLabel(JPanel panel, GridBagConstraints gbc, int row, int col, String texte) {
        gbc.gridx = col;
        gbc.gridy = row;
        gbc.weightx = 0;
        panel.add(new JLabel(texte), gbc);
    }

    private void ajouterChamp(JPanel panel, GridBagConstraints gbc, int row, int col, Component champ) {
        gbc.gridx = col;
        gbc.gridy = row;
        gbc.weightx = 1;
        panel.add(champ, gbc);
    }

    private void attacherEvenements() {
        btnDemarrer.addActionListener(e -> chargerDonneesDepuisServices());
        cmbFiltreStatut.addActionListener(e -> chargerDonneesDepuisServices());

        tableConsultations.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                int row = tableConsultations.getSelectedRow();
                if (row >= 0 && row < consultationsCourantes.size()) {
                    afficherConsultation(consultationsCourantes.get(row));
                }
            }
        });

        cmbActe.addActionListener(e -> {
            Acte selected = (Acte) cmbActe.getSelectedItem();
            if (selected != null && selected.getTarifBase() != null) {
                txtPrixApplique.setText(selected.getTarifBase().setScale(2, RoundingMode.HALF_UP).toPlainString());
            }
        });

        btnNouvelle.addActionListener(e -> preparerNouvelleConsultation());
        btnCreerConsultation.addActionListener(e -> executerCreationConsultation());
        btnEnregistrer.addActionListener(e -> executerEnregistrementConsultation());
        btnCloturer.addActionListener(e -> executerClotureConsultation());
        btnAjouterIntervention.addActionListener(e -> executerAjoutIntervention());
        btnSupprimerIntervention.addActionListener(e -> executerSuppressionIntervention());
    }

    public void chargerDonneesDepuisServices() {
        definirEtatChargement(true, "Chargement des consultations et actes actifs...");
        StatutConsultation filtre = parseFiltreStatut();

        new SwingWorker<ChargementResultat, Void>() {
            @Override
            protected ChargementResultat doInBackground() {
                List<Consultation> liste = controller.chargerConsultations(filtre);
                List<Acte> actes = controller.chargerActesActifs();
                return new ChargementResultat(liste, actes);
            }

            @Override
            protected void done() {
                definirEtatChargement(false, null);
                try {
                    ChargementResultat res = get();
                    consultationsCourantes = res.consultations();

                    cmbActe.removeAllItems();
                    for (Acte a : res.actes()) {
                        cmbActe.addItem(a);
                    }
                    if (cmbActe.getItemCount() > 0) {
                        cmbActe.setSelectedIndex(0);
                    }

                    remplirTableConsultations(consultationsCourantes);
                    lblResumePatients.setText("Consultations / dossiers chargés : " + consultationsCourantes.size());

                    if (!consultationsCourantes.isEmpty()) {
                        tableConsultations.setRowSelectionInterval(0, 0);
                    } else {
                        preparerNouvelleConsultation();
                    }
                    afficherSucces("Données chargées avec succès.");
                } catch (Exception ex) {
                    afficherErreur("Erreur lors du chargement : " + extraireMessage(ex));
                }
            }
        }.execute();
    }

    private void afficherConsultation(Consultation c) {
        this.consultationSelectionnee = c;
        txtIdDossier.setText(c.getIdDossier() != null ? String.valueOf(c.getIdDossier()) : "");
        txtIdMedecin.setText(c.getIdMedecin() != null ? String.valueOf(c.getIdMedecin()) : "");
        txtIdRdv.setText(c.getIdRdv() != null ? String.valueOf(c.getIdRdv()) : "");
        txtMotif.setText(c.getMotif() != null ? c.getMotif() : "");

        if (controller.isMedecinConnecte()) {
            txtObservation.setText(c.getObservationClinique() != null ? c.getObservationClinique() : "");
        } else {
            txtObservation.setText("[Accès réservé au médecin]");
        }

        txtDiagnostic.setText(c.getDiagnostic() != null ? c.getDiagnostic() : "");
        lblStatutConsultation.setText(c.getStatut() != null ? c.getStatut().name() : "EN_COURS");

        mettreAJourEtatGrisage();
        chargerInterventionsConsultation(c.getIdConsultation());
    }

    private void preparerNouvelleConsultation() {
        this.consultationSelectionnee = null;
        tableConsultations.clearSelection();
        txtIdRdv.setText("");
        txtMotif.setText("");
        txtObservation.setText(controller.isMedecinConnecte() ? "" : "[Accès réservé au médecin]");
        txtDiagnostic.setText("");
        lblStatutConsultation.setText("NOUVELLE (EN_COURS)");
        interventionsModel.setRowCount(0);
        lblTotalConsultation.setText("Total consultation : 0.00 MAD");
        mettreAJourEtatGrisage();
    }

    private void executerCreationConsultation() {
        Long idDossier = parseLongObligatoire(txtIdDossier.getText(), "ID Dossier");
        Long idMedecin = parseLongObligatoire(txtIdMedecin.getText(), "ID Médecin");
        if (idDossier == null || idMedecin == null) return;

        Long idRdv = parseLongOptionnel(txtIdRdv.getText(), "ID RDV");
        if (idRdv == null && !txtIdRdv.getText().trim().isEmpty()) return;

        String motif = txtMotif.getText();
        String obs = controller.isMedecinConnecte() ? txtObservation.getText() : null;
        String diag = txtDiagnostic.getText();

        definirEtatChargement(true, "Création de la consultation...");
        new SwingWorker<Consultation, Void>() {
            @Override
            protected Consultation doInBackground() {
                return controller.demarrerConsultation(idDossier, idMedecin, idRdv, motif, obs, diag);
            }

            @Override
            protected void done() {
                definirEtatChargement(false, null);
                try {
                    Consultation creee = get();
                    afficherSucces("Consultation créée (#" + creee.getIdConsultation() + ").");
                    chargerDonneesDepuisServices();
                } catch (Exception ex) {
                    afficherErreur(extraireMessage(ex));
                }
            }
        }.execute();
    }

    private void executerEnregistrementConsultation() {
        if (consultationSelectionnee == null || consultationSelectionnee.getIdConsultation() == null) {
            afficherErreur("Sélectionnez d'abord une consultation.");
            return;
        }
        Long id = consultationSelectionnee.getIdConsultation();
        String motif = txtMotif.getText();
        String obs = controller.isMedecinConnecte() ? txtObservation.getText() : null;
        String diag = txtDiagnostic.getText();

        definirEtatChargement(true, "Enregistrement des modifications...");
        new SwingWorker<Consultation, Void>() {
            @Override
            protected Consultation doInBackground() {
                return controller.enregistrerModifications(id, motif, obs, diag);
            }

            @Override
            protected void done() {
                definirEtatChargement(false, null);
                try {
                    Consultation maj = get();
                    consultationSelectionnee = maj;
                    afficherSucces("Consultation enregistrée.");
                    chargerDonneesDepuisServices();
                } catch (Exception ex) {
                    afficherErreur(extraireMessage(ex));
                }
            }
        }.execute();
    }

    private void executerClotureConsultation() {
        if (consultationSelectionnee == null || consultationSelectionnee.getIdConsultation() == null) {
            afficherErreur("Sélectionnez une consultation à clôturer.");
            return;
        }
        Long id = consultationSelectionnee.getIdConsultation();
        definirEtatChargement(true, "Clôture de la consultation...");
        new SwingWorker<Consultation, Void>() {
            @Override
            protected Consultation doInBackground() {
                return controller.cloturer(id);
            }

            @Override
            protected void done() {
                definirEtatChargement(false, null);
                try {
                    get();
                    afficherSucces("Consultation clôturée.");
                    chargerDonneesDepuisServices();
                } catch (Exception ex) {
                    afficherErreur(extraireMessage(ex));
                }
            }
        }.execute();
    }

    private void executerAjoutIntervention() {
        if (consultationSelectionnee == null || consultationSelectionnee.getIdConsultation() == null) {
            afficherErreur("Sélectionnez ou créez d'abord une consultation.");
            return;
        }
        Acte acte = (Acte) cmbActe.getSelectedItem();
        if (acte == null || acte.getIdActe() == null) {
            afficherErreur("Veuillez sélectionner un acte.");
            return;
        }

        Integer qte = parseIntObligatoire(txtQuantite.getText(), "Quantité");
        if (qte == null) return;

        Integer numDent = parseIntOptionnel(txtNumeroDent.getText(), "Dent (FDI)");
        if (numDent == null && !txtNumeroDent.getText().trim().isEmpty()) return;

        BigDecimal prix = parseDecimalOptionnel(txtPrixApplique.getText(), acte.getTarifBase(), "Prix (MAD)");
        if (prix == null) return;

        BigDecimal remise = parseDecimalOptionnel(txtRemise.getText(), BigDecimal.ZERO, "Remise (MAD)");
        if (remise == null) return;

        Long idConsult = consultationSelectionnee.getIdConsultation();
        String zone = txtZoneDentaire.getText();
        String note = txtNoteIntervention.getText();

        definirEtatChargement(true, "Ajout de l'intervention...");
        new SwingWorker<Intervention, Void>() {
            @Override
            protected Intervention doInBackground() {
                return controller.ajouterIntervention(
                        idConsult, acte.getIdActe(), numDent, zone, qte, prix, remise, note
                );
            }

            @Override
            protected void done() {
                definirEtatChargement(false, null);
                try {
                    get();
                    txtNumeroDent.setText("");
                    txtZoneDentaire.setText("");
                    txtQuantite.setText("1");
                    txtRemise.setText("0.00");
                    txtNoteIntervention.setText("");
                    afficherSucces("Intervention ajoutée.");
                    chargerInterventionsConsultation(idConsult);
                } catch (Exception ex) {
                    afficherErreur(extraireMessage(ex));
                }
            }
        }.execute();
    }

    private void executerSuppressionIntervention() {
        int row = tableInterventions.getSelectedRow();
        if (row < 0) {
            afficherErreur("Sélectionnez une intervention à supprimer.");
            return;
        }
        Long idIntervention = (Long) interventionsModel.getValueAt(row, 0);
        Long idConsult = consultationSelectionnee != null ? consultationSelectionnee.getIdConsultation() : null;

        definirEtatChargement(true, "Suppression de l'intervention...");
        new SwingWorker<Boolean, Void>() {
            @Override
            protected Boolean doInBackground() {
                return controller.supprimerIntervention(idIntervention);
            }

            @Override
            protected void done() {
                definirEtatChargement(false, null);
                try {
                    get();
                    afficherSucces("Intervention supprimée.");
                    if (idConsult != null) {
                        chargerInterventionsConsultation(idConsult);
                    }
                } catch (Exception ex) {
                    afficherErreur(extraireMessage(ex));
                }
            }
        }.execute();
    }

    private void chargerInterventionsConsultation(Long idConsultation) {
        if (idConsultation == null) return;
        new SwingWorker<InterventionResultat, Void>() {
            @Override
            protected InterventionResultat doInBackground() {
                List<Intervention> list = controller.chargerInterventions(idConsultation);
                BigDecimal total = controller.calculerTotal(idConsultation);
                return new InterventionResultat(list, total);
            }

            @Override
            protected void done() {
                try {
                    InterventionResultat res = get();
                    interventionsModel.setRowCount(0);
                    for (Intervention i : res.interventions()) {
                        interventionsModel.addRow(new Object[] {
                                i.getIdIntervention(),
                                i.getIdActe(),
                                i.getNumeroDent(),
                                i.getZoneDentaire(),
                                i.getQuantite(),
                                i.getPrixApplique(),
                                i.getRemise(),
                                i.getTotalLigne(),
                                i.getNote()
                        });
                    }
                    lblTotalConsultation.setText(
                            "Total consultation : " + res.total().setScale(2, RoundingMode.HALF_UP) + " MAD"
                    );
                } catch (Exception ex) {
                    afficherErreur(extraireMessage(ex));
                }
            }
        }.execute();
    }

    private void remplirTableConsultations(List<Consultation> liste) {
        consultationsModel.setRowCount(0);
        for (Consultation c : liste) {
            consultationsModel.addRow(new Object[] {
                    c.getIdConsultation(),
                    c.getIdDossier(),
                    c.getIdRdv(),
                    c.getDateConsultation() != null ? c.getDateConsultation().format(FMT) : "",
                    c.getMotif(),
                    c.getStatut() != null ? c.getStatut().name() : ""
            });
        }
    }

    private void mettreAJourEtatGrisage() {
        boolean estMedecin = controller.isMedecinConnecte();
        boolean estCloturee = consultationSelectionnee != null && consultationSelectionnee.estCloturee();
        boolean modifiable = estMedecin && !estCloturee;

        txtIdDossier.setEnabled(estMedecin && consultationSelectionnee == null);
        txtIdMedecin.setEnabled(estMedecin && consultationSelectionnee == null);
        txtIdRdv.setEnabled(estMedecin && consultationSelectionnee == null);

        txtMotif.setEnabled(modifiable);
        txtObservation.setEnabled(modifiable);
        txtDiagnostic.setEnabled(modifiable);

        btnNouvelle.setEnabled(estMedecin);
        btnCreerConsultation.setEnabled(estMedecin && consultationSelectionnee == null);
        btnEnregistrer.setEnabled(modifiable && consultationSelectionnee != null);
        btnCloturer.setEnabled(modifiable && consultationSelectionnee != null);

        cmbActe.setEnabled(modifiable);
        txtNumeroDent.setEnabled(modifiable);
        txtZoneDentaire.setEnabled(modifiable);
        txtQuantite.setEnabled(modifiable);
        txtPrixApplique.setEnabled(modifiable);
        txtRemise.setEnabled(modifiable);
        txtNoteIntervention.setEnabled(modifiable);
        btnAjouterIntervention.setEnabled(modifiable && consultationSelectionnee != null);
        btnSupprimerIntervention.setEnabled(modifiable && consultationSelectionnee != null);
    }

    private void definirEtatChargement(boolean chargement, String message) {
        btnDemarrer.setEnabled(!chargement);
        if (message != null) {
            lblMessageEtat.setText(message);
        }
    }

    private void afficherSucces(String msg) {
        lblMessageEtat.setForeground(new Color(0x1B, 0x5E, 0x20));
        lblMessageEtat.setText(msg);
    }

    private void afficherErreur(String msg) {
        lblMessageEtat.setForeground(new Color(0xB7, 0x1C, 0x1C));
        lblMessageEtat.setText(msg);
    }

    private StatutConsultation parseFiltreStatut() {
        Object sel = cmbFiltreStatut.getSelectedItem();
        if (sel == null || "TOUTES".equals(sel.toString())) return null;
        return StatutConsultation.valueOf(sel.toString());
    }

    private Long parseLongObligatoire(String texte, String label) {
        try {
            return Long.parseLong(texte.trim());
        } catch (Exception e) {
            afficherErreur(label + " doit être un nombre valide.");
            return null;
        }
    }

    private Long parseLongOptionnel(String texte, String label) {
        if (texte == null || texte.trim().isEmpty()) return null;
        try {
            return Long.parseLong(texte.trim());
        } catch (Exception e) {
            afficherErreur(label + " doit être un nombre valide.");
            return null;
        }
    }

    private Integer parseIntObligatoire(String texte, String label) {
        try {
            return Integer.parseInt(texte.trim());
        } catch (Exception e) {
            afficherErreur(label + " doit être un entier valide.");
            return null;
        }
    }

    private Integer parseIntOptionnel(String texte, String label) {
        if (texte == null || texte.trim().isEmpty()) return null;
        try {
            return Integer.parseInt(texte.trim());
        } catch (Exception e) {
            afficherErreur(label + " doit être un entier valide.");
            return null;
        }
    }

    private BigDecimal parseDecimalOptionnel(String texte, BigDecimal defaut, String label) {
        if (texte == null || texte.trim().isEmpty()) return defaut;
        try {
            return new BigDecimal(texte.trim().replace(',', '.'));
        } catch (Exception e) {
            afficherErreur(label + " doit être un montant valide.");
            return null;
        }
    }

    private String extraireMessage(Throwable ex) {
        Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
        return cause.getMessage() != null ? cause.getMessage() : cause.toString();
    }

    private record ChargementResultat(List<Consultation> consultations, List<Acte> actes) {}
    private record InterventionResultat(List<Intervention> interventions, BigDecimal total) {}
}