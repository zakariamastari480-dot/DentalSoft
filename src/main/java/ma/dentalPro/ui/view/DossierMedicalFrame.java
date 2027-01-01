package ma.dentalPro.ui.view;

import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Desktop;
import java.awt.Dialog;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.RenderingHints;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.DefaultComboBoxModel;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import javax.swing.border.AbstractBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import ma.dentalPro.domain.Antecedent;
import ma.dentalPro.domain.ConsultationHistoriqueDTO;
import ma.dentalPro.domain.Document;
import ma.dentalPro.domain.DossierAntecedent;
import ma.dentalPro.domain.DossierMedical;
import ma.dentalPro.domain.HistoriqueAdministratif;
import ma.dentalPro.domain.NiveauRisque;
import ma.dentalPro.domain.Patient;
import ma.dentalPro.domain.RoleUtilisateur;
import ma.dentalPro.domain.TypeAntecedent;
import ma.dentalPro.domain.TypeDocument;
import ma.dentalPro.service.api.DossierMedicalService;
import ma.dentalPro.service.api.PatientService;
import ma.dentalPro.shared.ValidationException;

public class DossierMedicalFrame extends JFrame {

    private static final DateTimeFormatter FORMAT_DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter FORMAT_DATETIME = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    // Palette coordonnée : Midnight Indigo + Electric Sapphire + Ice Slate
    private static final Color BG_APP = new Color(238, 242, 255);
    private static final Color BG_CARD = Color.WHITE;
    private static final Color BG_ROW_ALT = new Color(248, 250, 252);
    private static final Color BG_ACCENT_SOFT = new Color(224, 231, 255);
    private static final Color BG_ALERT_SOFT = new Color(255, 241, 242);

    private static final Color HEADER_DARK = new Color(15, 23, 42);
    private static final Color HEADER_PRIMARY = new Color(67, 56, 202);
    private static final Color HEADER_GLOW = new Color(56, 189, 248);

    private static final Color PRIMARY = new Color(79, 70, 229);
    private static final Color PRIMARY_HOVER = new Color(55, 48, 163);
    private static final Color SECONDARY_BG = new Color(241, 245, 249);
    private static final Color SECONDARY_HOVER = new Color(226, 232, 240);

    private static final Color TEXT_PRIMARY = new Color(15, 23, 42);
    private static final Color TEXT_MUTED = new Color(100, 116, 139);
    private static final Color TEXT_ALERT = new Color(190, 18, 60);

    private static final Color BORDER_CARD = new Color(226, 232, 240);
    private static final Color BORDER_INPUT = new Color(203, 213, 225);
    private static final Color BORDER_FOCUS = new Color(79, 70, 229);
    private static final Color BORDER_ALERT = new Color(254, 205, 211);

    private static final Font FONT_TITLE = new Font("Segoe UI", Font.BOLD, 21);
    private static final Font FONT_SUBTITLE = new Font("Segoe UI", Font.PLAIN, 12);
    private static final Font FONT_AVATAR = new Font("Segoe UI", Font.BOLD, 17);
    private static final Font FONT_SECTION = new Font("Segoe UI", Font.BOLD, 11);
    private static final Font FONT_LABEL = new Font("Segoe UI", Font.PLAIN, 13);
    private static final Font FONT_VALUE = new Font("Segoe UI", Font.BOLD, 13);
    private static final Font FONT_INPUT = new Font("Segoe UI", Font.PLAIN, 13);
    private static final Font FONT_BTN = new Font("Segoe UI", Font.BOLD, 12);
    private static final Font FONT_TABLE_HEADER = new Font("Segoe UI", Font.BOLD, 12);

    private enum DialogTone {
        INFO, SUCCESS, WARNING, ERROR
    }

    private final DossierMedicalService dossierService;
    private final PatientService patientService;
    private final Patient patient;
    private final RoleUtilisateur roleCourant;
    private DossierMedical dossier;

    private final JTextField txtMedecin = new JTextField(25);
    private int rowIndex = 0;

    // Onglet Antécédents (BF-13 + filtre + alerte risque)
    private final JComboBox<Antecedent> cbReferentiel = new JComboBox<>();
    private final JComboBox<NiveauRisque> cbRisque = new JComboBox<>(NiveauRisque.values());
    private final JTextField txtCommentaire = new JTextField(26);
    private final JComboBox<String> cbFiltreTypeAnt = new JComboBox<>();
    private final JTextField txtRechercheAnt = new JTextField(16);
    private final JLabel lblResumeAnt = new JLabel();
    private final DefaultTableModel antModel = nonEditable(
            new Object[]{"ID Assoc.", "Type", "Antécédent", "Niveau de risque", "Commentaire dossier", "Date ajout"}
    );
    private final JTable antTable = new JTable(antModel);
    private List<DossierAntecedent> tousAntecedentsDossier = List.of();
    private List<DossierAntecedent> antecedentsAffiches = List.of();

    // Onglet Documents
    private final JComboBox<TypeDocument> cbTypeDoc = new JComboBox<>(TypeDocument.values());
    private final JComboBox<String> cbFiltreTypeDoc = new JComboBox<>();
    private final JLabel lblFichierChoisi = new JLabel("Aucun fichier sélectionné");
    private File fichierSelectionne;
    private final DefaultTableModel docModel = nonEditable(
            new Object[]{"ID", "Type", "Nom fichier", "Chemin", "Date ajout"}
    );
    private final JTable docTable = new JTable(docModel);
    private List<Document> tousDocumentsDossier = List.of();

    // Onglet Historique administratif
    private final DefaultTableModel histAdminModel = nonEditable(
            new Object[]{"Date", "Action", "Détails", "Rôle"}
    );
    private final JTable histAdminTable = new JTable(histAdminModel);
    private List<HistoriqueAdministratif> historiqueAdminCourant = List.of();

    // Onglet Historique des consultations (réservé au médecin / admin)
    private final DefaultTableModel consultModel = nonEditable(
            new Object[]{"ID Consult.", "Date", "Statut RDV", "Médecin", "Diagnostic", "Notes cliniques"}
    );
    private final JTable consultTable = new JTable(consultModel);

    public DossierMedicalFrame(DossierMedicalService dossierService, PatientService patientService, Long idPatient) {
        this(dossierService, patientService, idPatient, RoleUtilisateur.MEDECIN);
    }

    public DossierMedicalFrame(DossierMedicalService dossierService,
                               PatientService patientService,
                               Long idPatient,
                               RoleUtilisateur roleCourant) {
        this.dossierService = dossierService;
        this.patientService = patientService;
        this.roleCourant = roleCourant == null ? RoleUtilisateur.MEDECIN : roleCourant;

        this.patient = patientService.findById(idPatient);
        if (patient == null) {
            throw new ValidationException("Patient introuvable : " + idPatient);
        }
        this.dossier = dossierService.getDossierDuPatient(idPatient);
        if (this.dossier.getNumeroDossier() == null || this.dossier.getNumeroDossier().isBlank()) {
            this.dossier.setNumeroDossier(DossierMedical.genererNumeroDossier());
        }

        setTitle("Dossier médical (E-05) - " + patient.getNomComplet() + " [" + this.roleCourant + "]");
        setSize(1000, 750);
        setMinimumSize(new Dimension(820, 620));
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout());
        getContentPane().setBackground(BG_APP);

        add(buildHeroHeader(), BorderLayout.NORTH);

        JTabbedPane tabs = new JTabbedPane();
        tabs.setFont(FONT_BTN);
        tabs.setBackground(BG_CARD);
        tabs.setForeground(TEXT_PRIMARY);
        tabs.setBorder(new EmptyBorder(12, 16, 12, 16));

        tabs.addTab("   Informations & Médecin   ", buildTabInfos());
        tabs.addTab("   Antécédents   ", buildTabAntecedents());
        tabs.addTab("   Documents & Radios   ", buildTabDocuments());
        tabs.addTab("   Historique administratif   ", buildTabHistoriqueAdmin());

        if (this.roleCourant == RoleUtilisateur.MEDECIN || this.roleCourant == RoleUtilisateur.ADMIN) {
            tabs.addTab("   Historique des consultations   ", buildTabConsultations());
            chargerConsultations();
        }

        add(tabs, BorderLayout.CENTER);

        JButton btnFermer = buildSecondaryButton("Fermer");
        btnFermer.addActionListener(e -> dispose());
        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 10));
        footer.setBackground(BG_CARD);
        footer.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, BORDER_CARD));
        footer.add(btnFermer);
        add(footer, BorderLayout.SOUTH);

        chargerReferentielAntecedents();
        chargerAntecedentsDossier();
        chargerDocuments();
        chargerHistoriqueAdmin();
    }

    private JPanel buildTabInfos() {
        JPanel grid = new JPanel(new GridBagLayout());
        grid.setOpaque(false);
        rowIndex = 0;

        addSectionHeader(grid, "IDENTITÉ & COORDONNÉES DU PATIENT");
        addInfoRow(grid, "Patient :", patient.getNomComplet());
        addInfoRow(grid, "CIN :", patient.getCin());
        addInfoRow(grid, "Âge :", patient.getAge() + " ans");
        addInfoRow(grid, "Sexe :", patient.getSexe() == null ? null : patient.getSexe().toString());
        addInfoRow(grid, "Groupe sanguin :", patient.getGroupeSanguin() == null ? null : patient.getGroupeSanguin().toString());
        addInfoRow(grid, "Téléphone :", patient.getTelephone());
        addInfoRow(grid, "Email :", patient.getEmail());
        addInfoRow(grid, "Mutuelle :", patient.getMutuelle());

        addSectionHeader(grid, "INFORMATIONS DU DOSSIER");
        addInfoRow(grid, "Référence dossier :", dossier.getNumeroDossier());
        addInfoRow(grid, "N° interne dossier :", String.valueOf(dossier.getIdDossier()));
        addInfoRow(grid, "Date de création :",
                dossier.getDateCreation() == null ? null : dossier.getDateCreation().format(FORMAT_DATE));
        addInfoRow(grid, "Dernière mise à jour :",
                dossier.getDateDerniereMiseAJour() == null ? null : dossier.getDateDerniereMiseAJour().format(FORMAT_DATETIME));

        addSectionHeader(grid, "MÉDECIN TRAITANT");
        JLabel lblMedecin = new JLabel("Médecin traitant :");
        lblMedecin.setFont(FONT_VALUE);
        lblMedecin.setForeground(TEXT_PRIMARY);

        styleInput(txtMedecin);
        txtMedecin.setText(dossier.getMedecinTraitant() == null ? "" : dossier.getMedecinTraitant());

        RoundedPanel medecinBox = new RoundedPanel(14, BG_ACCENT_SOFT, new Color(199, 210, 254));
        medecinBox.setLayout(new GridBagLayout());
        medecinBox.setBorder(new EmptyBorder(8, 12, 8, 12));

        GridBagConstraints ml = new GridBagConstraints();
        ml.gridx = 0;
        ml.gridy = 0;
        ml.weightx = 0.38;
        ml.anchor = GridBagConstraints.WEST;
        ml.insets = new Insets(0, 0, 0, 10);
        medecinBox.add(lblMedecin, ml);

        GridBagConstraints mf = new GridBagConstraints();
        mf.gridx = 1;
        mf.gridy = 0;
        mf.weightx = 0.62;
        mf.fill = GridBagConstraints.HORIZONTAL;
        medecinBox.add(txtMedecin, mf);

        GridBagConstraints rowC = new GridBagConstraints();
        rowC.gridx = 0;
        rowC.gridy = GridBagConstraints.RELATIVE;
        rowC.gridwidth = 2;
        rowC.fill = GridBagConstraints.HORIZONTAL;
        rowC.weightx = 1.0;
        rowC.insets = new Insets(4, 0, 8, 0);
        grid.add(medecinBox, rowC);

        JButton btnEnregistrer = buildPrimaryButton("Enregistrer le médecin traitant");
        btnEnregistrer.addActionListener(e -> enregistrerMedecin());

        GridBagConstraints bc = new GridBagConstraints();
        bc.gridx = 1;
        bc.gridy = GridBagConstraints.RELATIVE;
        bc.anchor = GridBagConstraints.EAST;
        grid.add(btnEnregistrer, bc);

        RoundedPanel mainCard = new RoundedPanel(18, BG_CARD, BORDER_CARD);
        mainCard.setLayout(new BorderLayout());
        mainCard.setBorder(new EmptyBorder(16, 18, 18, 18));
        mainCard.add(grid, BorderLayout.NORTH);

        JScrollPane scroll = new JScrollPane(mainCard);
        scroll.setBorder(null);
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);

        JPanel wrapper = new JPanel(new BorderLayout());
        wrapper.setOpaque(false);
        wrapper.add(scroll, BorderLayout.CENTER);
        return wrapper;
    }

    private JPanel buildTabAntecedents() {
        cbReferentiel.setFont(FONT_INPUT);
        cbReferentiel.setPreferredSize(new Dimension(300, 32));
        cbReferentiel.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                          boolean isSelected, boolean cellHasFocus) {
                super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                if (value instanceof Antecedent a) {
                    String prefix = (a.getCode() != null && !a.getCode().isBlank()) ? a.getCode() + " • " : "";
                    setText("[" + a.getType() + "] " + prefix + a.getLibelleAffichage());
                }
                return this;
            }
        });

        cbRisque.setFont(FONT_INPUT);
        styleInput(txtCommentaire);
        styleInput(txtRechercheAnt);

        cbFiltreTypeAnt.setFont(FONT_INPUT);
        cbFiltreTypeAnt.addItem("TOUS");
        for (TypeAntecedent t : TypeAntecedent.values()) {
            cbFiltreTypeAnt.addItem(t.name());
        }
        cbFiltreTypeAnt.addActionListener(e -> rafraichirTableauAntecedents());
        txtRechercheAnt.addActionListener(e -> rafraichirTableauAntecedents());

        JLabel lblAnt = new JLabel("Antécédent :");
        lblAnt.setFont(FONT_VALUE);
        lblAnt.setForeground(TEXT_PRIMARY);

        JLabel lblRisque = new JLabel("Risque :");
        lblRisque.setFont(FONT_VALUE);
        lblRisque.setForeground(TEXT_PRIMARY);

        JLabel lblComm = new JLabel("Commentaire dossier :");
        lblComm.setFont(FONT_VALUE);
        lblComm.setForeground(TEXT_PRIMARY);

        JPanel ligne1 = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        ligne1.setOpaque(false);
        ligne1.add(lblAnt);
        ligne1.add(cbReferentiel);
        ligne1.add(lblRisque);
        ligne1.add(cbRisque);

        JPanel ligne2 = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        ligne2.setOpaque(false);
        ligne2.add(lblComm);
        ligne2.add(txtCommentaire);

        JButton btnAssocier = buildPrimaryButton("Associer au dossier");
        JButton btnNouveauAnt = buildSecondaryButton("Créer nouvel antécédent");
        JButton btnMajRisque = buildSecondaryButton("Modifier sélection");
        JButton btnSupprAnt = buildSecondaryButton("Retirer du dossier");
        JButton btnVider = buildSecondaryButton("Vider");

        btnAssocier.addActionListener(e -> associerAntecedent());
        btnNouveauAnt.addActionListener(e -> creerNouvelAntecedent());
        btnMajRisque.addActionListener(e -> modifierAntecedentSelectionne());
        btnSupprAnt.addActionListener(e -> supprimerAntecedentSelectionne());
        btnVider.addActionListener(e -> {
            txtCommentaire.setText("");
            txtRechercheAnt.setText("");
            cbFiltreTypeAnt.setSelectedIndex(0);
            cbRisque.setSelectedIndex(0);
            antTable.clearSelection();
            rafraichirTableauAntecedents();
        });

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        actions.setOpaque(false);
        actions.add(btnAssocier);
        actions.add(btnNouveauAnt);
        actions.add(btnMajRisque);
        actions.add(btnSupprAnt);
        actions.add(btnVider);

        JPanel filtreBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        filtreBar.setOpaque(false);
        JLabel lblFiltre = new JLabel("Filtrer par type :");
        lblFiltre.setFont(FONT_VALUE);
        lblFiltre.setForeground(TEXT_PRIMARY);
        JLabel lblChercher = new JLabel("Recherche :");
        lblChercher.setFont(FONT_VALUE);
        lblChercher.setForeground(TEXT_PRIMARY);
        JButton btnFiltrer = buildSecondaryButton("Appliquer filtre");
        btnFiltrer.addActionListener(e -> rafraichirTableauAntecedents());

        filtreBar.add(lblFiltre);
        filtreBar.add(cbFiltreTypeAnt);
        filtreBar.add(lblChercher);
        filtreBar.add(txtRechercheAnt);
        filtreBar.add(btnFiltrer);

        lblResumeAnt.setFont(FONT_VALUE);
        lblResumeAnt.setBorder(new EmptyBorder(6, 10, 6, 10));

        RoundedPanel resumeBanner = new RoundedPanel(10, BG_ALERT_SOFT, BORDER_ALERT);
        resumeBanner.setLayout(new BorderLayout());
        resumeBanner.add(lblResumeAnt, BorderLayout.CENTER);

        antTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        styleTable(antTable);
        antTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                int r = antTable.getSelectedRow();
                if (r >= 0 && r < antecedentsAffiches.size()) {
                    DossierAntecedent item = antecedentsAffiches.get(r);
                    cbRisque.setSelectedItem(item.getNiveauRisque());
                    txtCommentaire.setText(item.getCommentaire() == null ? "" : item.getCommentaire());
                }
            }
        });

        JPanel topStack = new JPanel();
        topStack.setLayout(new BoxLayout(topStack, BoxLayout.Y_AXIS));
        topStack.setOpaque(false);
        topStack.add(ligne1);
        topStack.add(ligne2);
        topStack.add(actions);
        topStack.add(filtreBar);

        RoundedPanel topCard = new RoundedPanel(14, BG_ACCENT_SOFT, new Color(199, 210, 254));
        topCard.setLayout(new BorderLayout(0, 6));
        topCard.setBorder(new EmptyBorder(10, 12, 10, 12));
        topCard.add(topStack, BorderLayout.CENTER);
        topCard.add(resumeBanner, BorderLayout.SOUTH);

        RoundedPanel card = new RoundedPanel(18, BG_CARD, BORDER_CARD);
        card.setLayout(new BorderLayout(0, 10));
        card.setBorder(new EmptyBorder(14, 14, 14, 14));
        card.add(topCard, BorderLayout.NORTH);
        card.add(new JScrollPane(antTable), BorderLayout.CENTER);
        return card;
    }

    private JPanel buildTabDocuments() {
        cbTypeDoc.setFont(FONT_INPUT);
        cbFiltreTypeDoc.setFont(FONT_INPUT);
        cbFiltreTypeDoc.addItem("TOUS");
        for (TypeDocument td : TypeDocument.values()) {
            cbFiltreTypeDoc.addItem(td.name());
        }
        cbFiltreTypeDoc.addActionListener(e -> rafraichirTableauDocuments());

        JButton btnChoisir = buildSecondaryButton("Choisir fichier...");
        JButton btnAjouter = buildPrimaryButton("Ajouter document");
        JButton btnOuvrir = buildSecondaryButton("Ouvrir fichier");
        JButton btnSupprimer = buildSecondaryButton("Supprimer document");

        btnChoisir.addActionListener(e -> choisirFichier());
        btnAjouter.addActionListener(e -> ajouterDocument());
        btnOuvrir.addActionListener(e -> ouvrirDocumentSelectionne());
        btnSupprimer.addActionListener(e -> supprimerDocument());

        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        top.setOpaque(false);
        top.add(new JLabel("Type :"));
        top.add(cbTypeDoc);
        top.add(btnChoisir);
        top.add(lblFichierChoisi);
        top.add(btnAjouter);
        top.add(btnOuvrir);
        top.add(btnSupprimer);

        JPanel filtre = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 2));
        filtre.setOpaque(false);
        filtre.add(new JLabel("Filtrer type :"));
        filtre.add(cbFiltreTypeDoc);

        JPanel headerDoc = new JPanel(new BorderLayout());
        headerDoc.setOpaque(false);
        headerDoc.add(top, BorderLayout.NORTH);
        headerDoc.add(filtre, BorderLayout.SOUTH);

        docTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        styleTable(docTable);

        RoundedPanel card = new RoundedPanel(18, BG_CARD, BORDER_CARD);
        card.setLayout(new BorderLayout(0, 10));
        card.setBorder(new EmptyBorder(14, 14, 14, 14));
        card.add(headerDoc, BorderLayout.NORTH);
        card.add(new JScrollPane(docTable), BorderLayout.CENTER);
        return card;
    }

    private JPanel buildTabHistoriqueAdmin() {
        JButton btnActualiser = buildSecondaryButton("Actualiser");
        JButton btnExportCsv = buildPrimaryButton("Exporter CSV");
        btnActualiser.addActionListener(e -> chargerHistoriqueAdmin());
        btnExportCsv.addActionListener(e -> exporterHistoriqueCsv());

        JPanel bar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 4));
        bar.setOpaque(false);
        bar.add(btnActualiser);
        bar.add(btnExportCsv);

        styleTable(histAdminTable);

        RoundedPanel card = new RoundedPanel(18, BG_CARD, BORDER_CARD);
        card.setLayout(new BorderLayout(0, 8));
        card.setBorder(new EmptyBorder(14, 14, 14, 14));
        card.add(bar, BorderLayout.NORTH);
        card.add(new JScrollPane(histAdminTable), BorderLayout.CENTER);
        return card;
    }

    private JPanel buildTabConsultations() {
        JLabel note = new JLabel("Historique des consultations (lecture seule - réservé au médecin / administrateur)");
        note.setFont(FONT_VALUE);
        note.setForeground(PRIMARY);

        styleTable(consultTable);
        RoundedPanel card = new RoundedPanel(18, BG_CARD, BORDER_CARD);
        card.setLayout(new BorderLayout(0, 8));
        card.setBorder(new EmptyBorder(14, 14, 14, 14));
        card.add(note, BorderLayout.NORTH);
        card.add(new JScrollPane(consultTable), BorderLayout.CENTER);
        return card;
    }

    private void chargerReferentielAntecedents() {
        DefaultComboBoxModel<Antecedent> model = new DefaultComboBoxModel<>();
        for (Antecedent a : dossierService.listerReferentielAntecedents()) {
            if (a.isActif()) {
                model.addElement(a);
            }
        }
        cbReferentiel.setModel(model);
    }

    private void chargerAntecedentsDossier() {
        tousAntecedentsDossier = dossierService.listerAntecedentsDossier(dossier.getIdDossier());
        rafraichirTableauAntecedents();
    }

    private void rafraichirTableauAntecedents() {
        antModel.setRowCount(0);
        String typeFiltre = (String) cbFiltreTypeAnt.getSelectedItem();
        String motCle = txtRechercheAnt.getText() == null ? "" : txtRechercheAnt.getText().trim().toLowerCase(Locale.ROOT);

        List<DossierAntecedent> filtres = new ArrayList<>();
        long risquesEleves = 0;

        for (DossierAntecedent item : tousAntecedentsDossier) {
            if (item.getNiveauRisque() != null) {
                String rName = item.getNiveauRisque().name();
                if ("ELEVE".equalsIgnoreCase(rName) || "CRITIQUE".equalsIgnoreCase(rName) || "HAUT".equalsIgnoreCase(rName)) {
                    risquesEleves++;
                }
            }
            if (typeFiltre != null && !"TOUS".equals(typeFiltre)) {
                if (item.getTypeAntecedent() == null || !typeFiltre.equals(item.getTypeAntecedent().name())) {
                    continue;
                }
            }
            if (!motCle.isEmpty()) {
                String desc = item.getDescriptionAntecedent() == null ? "" : item.getDescriptionAntecedent().toLowerCase(Locale.ROOT);
                String comm = item.getCommentaire() == null ? "" : item.getCommentaire().toLowerCase(Locale.ROOT);
                if (!desc.contains(motCle) && !comm.contains(motCle)) {
                    continue;
                }
            }
            filtres.add(item);
        }

        antecedentsAffiches = filtres;
        for (DossierAntecedent item : antecedentsAffiches) {
            antModel.addRow(new Object[]{
                    item.getIdDossierAntecedent(),
                    item.getTypeAntecedent(),
                    item.getDescriptionAntecedent(),
                    item.getNiveauRisque(),
                    item.getCommentaire() == null ? "-" : item.getCommentaire(),
                    item.getDateAjout() == null ? "-" : item.getDateAjout().format(FORMAT_DATETIME)
            });
        }

        if (risquesEleves > 0) {
            lblResumeAnt.setForeground(TEXT_ALERT);
            lblResumeAnt.setText("Alerte vigilance : " + risquesEleves + " antécédent(s) à risque élevé/critique sur "
                    + tousAntecedentsDossier.size() + " enregistré(s) (" + antecedentsAffiches.size() + " affiché(s)).");
        } else {
            lblResumeAnt.setForeground(TEXT_PRIMARY);
            lblResumeAnt.setText("Total antécédents du dossier : " + tousAntecedentsDossier.size()
                    + " (" + antecedentsAffiches.size() + " affiché(s)) — Aucun risque critique signalé.");
        }
    }

    private void associerAntecedent() {
        try {
            Antecedent selected = (Antecedent) cbReferentiel.getSelectedItem();
            if (selected == null) {
                showWarning("Aucun antécédent sélectionné.");
                return;
            }
            dossierService.ajouterAntecedentAuDossier(
                    dossier.getIdDossier(),
                    selected.getIdAntecedent(),
                    (NiveauRisque) cbRisque.getSelectedItem(),
                    txtCommentaire.getText()
            );
            dossier.actualiserDateModification();
            txtCommentaire.setText("");
            chargerAntecedentsDossier();
            showSuccess("Antécédent associé au dossier avec succès.");
        } catch (Exception ex) {
            showError(ex.getMessage());
        }
    }

    private void creerNouvelAntecedent() {
        try {
            TypeAntecedent[] types = TypeAntecedent.values();
            TypeAntecedent type = (TypeAntecedent) JOptionPane.showInputDialog(
                    this, "Type d'antécédent :", "Nouvel antécédent",
                    JOptionPane.PLAIN_MESSAGE, null, types, types[0]);
            if (type == null) {
                return;
            }
            String desc = JOptionPane.showInputDialog(this, "Description / libellé de l'antécédent :");
            if (desc == null || desc.isBlank()) {
                return;
            }
            dossierService.creerEtAssocierAntecedent(
                    dossier.getIdDossier(),
                    type,
                    desc.trim(),
                    (NiveauRisque) cbRisque.getSelectedItem(),
                    txtCommentaire.getText()
            );
            dossier.actualiserDateModification();
            txtCommentaire.setText("");
            chargerReferentielAntecedents();
            chargerAntecedentsDossier();
            showSuccess("Nouvel antécédent créé et associé au dossier.");
        } catch (Exception ex) {
            showError(ex.getMessage());
        }
    }

    private void modifierAntecedentSelectionne() {
        int r = antTable.getSelectedRow();
        if (r < 0 || r >= antecedentsAffiches.size()) {
            showWarning("Sélectionnez un antécédent du dossier.");
            return;
        }
        try {
            DossierAntecedent item = antecedentsAffiches.get(r);
            item.setNiveauRisque((NiveauRisque) cbRisque.getSelectedItem());
            item.setCommentaire(txtCommentaire.getText());
            dossierService.modifierDossierAntecedent(item);
            dossier.actualiserDateModification();
            chargerAntecedentsDossier();
            showSuccess("Antécédent mis à jour.");
        } catch (Exception ex) {
            showError(ex.getMessage());
        }
    }

    private void supprimerAntecedentSelectionne() {
        int r = antTable.getSelectedRow();
        if (r < 0 || r >= antecedentsAffiches.size()) {
            showWarning("Sélectionnez un antécédent du dossier.");
            return;
        }
        try {
            DossierAntecedent item = antecedentsAffiches.get(r);
            dossierService.supprimerDossierAntecedent(item.getIdDossierAntecedent());
            dossier.actualiserDateModification();
            chargerAntecedentsDossier();
            showSuccess("Antécédent retiré du dossier.");
        } catch (Exception ex) {
            showError(ex.getMessage());
        }
    }

    private void choisirFichier() {
        JFileChooser chooser = new JFileChooser();
        if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            fichierSelectionne = chooser.getSelectedFile();
            lblFichierChoisi.setText(fichierSelectionne.getName());
        }
    }

    private void ajouterDocument() {
        try {
            if (fichierSelectionne == null) {
                showWarning("Veuillez d'abord choisir un fichier.");
                return;
            }
            dossierService.ajouterDocument(
                    patient.getIdPatient(),
                    dossier.getIdDossier(),
                    (TypeDocument) cbTypeDoc.getSelectedItem(),
                    fichierSelectionne
            );
            dossier.actualiserDateModification();
            fichierSelectionne = null;
            lblFichierChoisi.setText("Aucun fichier sélectionné");
            chargerDocuments();
            showSuccess("Document ajouté au dossier.");
        } catch (Exception ex) {
            showError(ex.getMessage());
        }
    }

    private void ouvrirDocumentSelectionne() {
        int row = docTable.getSelectedRow();
        if (row < 0) {
            showWarning("Sélectionnez un document à ouvrir.");
            return;
        }
        String chemin = String.valueOf(docModel.getValueAt(row, 3));
        File file = new File(chemin);
        if (!file.exists()) {
            showError("Fichier introuvable sur le disque : " + chemin);
            return;
        }
        try {
            if (Desktop.isDesktopSupported()) {
                Desktop.getDesktop().open(file);
            } else {
                showWarning("Ouverture externe non supportée sur ce système.");
            }
        } catch (Exception ex) {
            showError("Impossible d'ouvrir le fichier : " + ex.getMessage());
        }
    }

    private void supprimerDocument() {
        int row = docTable.getSelectedRow();
        if (row < 0) {
            showWarning("Sélectionnez un document à supprimer.");
            return;
        }
        try {
            Long idDoc = ((Number) docModel.getValueAt(row, 0)).longValue();
            dossierService.supprimerDocument(idDoc);
            dossier.actualiserDateModification();
            chargerDocuments();
            showSuccess("Document supprimé.");
        } catch (Exception ex) {
            showError(ex.getMessage());
        }
    }

    private void chargerDocuments() {
        tousDocumentsDossier = dossierService.listerDocuments(dossier.getIdDossier());
        rafraichirTableauDocuments();
    }

    private void rafraichirTableauDocuments() {
        docModel.setRowCount(0);
        String filtre = (String) cbFiltreTypeDoc.getSelectedItem();
        for (Document d : tousDocumentsDossier) {
            if (filtre != null && !"TOUS".equals(filtre)) {
                if (d.getType() == null || !filtre.equals(d.getType().name())) {
                    continue;
                }
            }
            docModel.addRow(new Object[]{
                    d.getIdDocument(),
                    d.getType(),
                    d.getNomFichier(),
                    d.getCheminFichier(),
                    d.getDateAjout() == null ? "-" : d.getDateAjout().format(FORMAT_DATE)
            });
        }
    }

    private void chargerHistoriqueAdmin() {
        histAdminModel.setRowCount(0);
        historiqueAdminCourant = patientService.getHistoriqueAdministratif(patient.getIdPatient());
        for (HistoriqueAdministratif h : historiqueAdminCourant) {
            histAdminModel.addRow(new Object[]{
                    h.getDateAction() == null ? "-" : h.getDateAction().format(FORMAT_DATETIME),
                    h.getAction(),
                    h.getDetails(),
                    h.getAuteurRole()
            });
        }
    }

    private void exporterHistoriqueCsv() {
        JFileChooser chooser = new JFileChooser();
        chooser.setSelectedFile(new File("historique_patient_" + patient.getIdPatient() + ".csv"));
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        File target = chooser.getSelectedFile();
        try (FileOutputStream fos = new FileOutputStream(target);
             OutputStreamWriter osw = new OutputStreamWriter(fos, StandardCharsets.UTF_8);
             PrintWriter out = new PrintWriter(osw)) {
            fos.write(0xEF);
            fos.write(0xBB);
            fos.write(0xBF);
            out.println("Date;Action;Details;Role");
            for (HistoriqueAdministratif h : historiqueAdminCourant) {
                String dateStr = h.getDateAction() == null ? "" : h.getDateAction().format(FORMAT_DATETIME);
                out.println(csvCell(dateStr) + ";"
                        + csvCell(h.getAction()) + ";"
                        + csvCell(h.getDetails()) + ";"
                        + csvCell(h.getAuteurRole()));
            }
            showSuccess("Export CSV effectué : " + target.getName());
        } catch (Exception ex) {
            showError("Erreur export CSV : " + ex.getMessage());
        }
    }

    private static String csvCell(String value) {
        if (value == null) {
            return "\"\"";
        }
        return "\"" + value.replace("\"", "\"\"") + "\"";
    }

    private void chargerConsultations() {
        consultModel.setRowCount(0);
        for (ConsultationHistoriqueDTO c : dossierService.getHistoriqueConsultations(patient.getIdPatient(), roleCourant)) {
            consultModel.addRow(new Object[]{
                    c.getIdConsultation(),
                    c.getDateConsultation() == null ? "-" : c.getDateConsultation().format(FORMAT_DATETIME),
                    c.getStatutRdv(),
                    c.getMedecinNom() == null ? "-" : c.getMedecinNom(),
                    c.getDiagnostic() == null ? "-" : c.getDiagnostic(),
                    c.getNotes() == null ? "-" : c.getNotes()
            });
        }
    }

    private static DefaultTableModel nonEditable(Object[] cols) {
        return new DefaultTableModel(cols, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
    }

    private JPanel buildHeroHeader() {
        JPanel hero = new JPanel(new BorderLayout(14, 0)) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                GradientPaint gp = new GradientPaint(0, 0, HEADER_DARK, getWidth(), getHeight(), HEADER_PRIMARY);
                g2.setPaint(gp);
                g2.fillRect(0, 0, getWidth(), getHeight());
                g2.setColor(new Color(56, 189, 248, 45));
                g2.fillOval(getWidth() - 150, -55, 220, 220);
                g2.dispose();
            }
        };
        hero.setBorder(new EmptyBorder(18, 22, 18, 22));

        RoundedPanel avatar = new RoundedPanel(999, HEADER_GLOW, new Color(255, 255, 255, 130));
        avatar.setPreferredSize(new Dimension(52, 52));
        avatar.setLayout(new BorderLayout());
        JLabel lblInit = new JLabel(initialsOf(patient.getNomComplet()), JLabel.CENTER);
        lblInit.setFont(FONT_AVATAR);
        lblInit.setForeground(HEADER_DARK);
        avatar.add(lblInit, BorderLayout.CENTER);

        JPanel titleCol = new JPanel();
        titleCol.setLayout(new BoxLayout(titleCol, BoxLayout.Y_AXIS));
        titleCol.setOpaque(false);

        JLabel title = new JLabel("Dossier Médical (E-05)");
        title.setFont(FONT_TITLE);
        title.setForeground(Color.WHITE);

        String subText = patient.getNomComplet()
                + (dossier.getNumeroDossier() != null ? "  •  " + dossier.getNumeroDossier() : "")
                + "  •  Rôle : " + roleCourant;
        JLabel sub = new JLabel(subText);
        sub.setFont(FONT_SUBTITLE);
        sub.setForeground(new Color(224, 231, 255));

        titleCol.add(title);
        titleCol.add(Box.createVerticalStrut(3));
        titleCol.add(sub);

        hero.add(avatar, BorderLayout.WEST);
        hero.add(titleCol, BorderLayout.CENTER);
        return hero;
    }

    private static String initialsOf(String name) {
        if (name == null || name.isBlank()) {
            return "DP";
        }
        String[] parts = name.trim().split("\\s+");
        if (parts.length == 1) {
            return parts[0].substring(0, Math.min(2, parts[0].length())).toUpperCase();
        }
        return ("" + parts[0].charAt(0) + parts[parts.length - 1].charAt(0)).toUpperCase();
    }

    private void addSectionHeader(JPanel container, String title) {
        JPanel sec = new JPanel(new GridBagLayout());
        sec.setOpaque(false);
        sec.setBorder(new EmptyBorder(rowIndex == 0 ? 0 : 14, 2, 6, 2));

        JLabel lbl = new JLabel(title);
        lbl.setFont(FONT_SECTION);
        lbl.setForeground(PRIMARY);

        GridBagConstraints l = new GridBagConstraints();
        l.gridx = 0;
        l.gridy = 0;
        l.anchor = GridBagConstraints.WEST;
        l.insets = new Insets(0, 0, 0, 10);
        sec.add(lbl, l);

        JPanel line = new JPanel();
        line.setBackground(BORDER_CARD);
        line.setPreferredSize(new Dimension(10, 1));
        GridBagConstraints r = new GridBagConstraints();
        r.gridx = 1;
        r.gridy = 0;
        r.weightx = 1.0;
        r.fill = GridBagConstraints.HORIZONTAL;
        sec.add(line, r);

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.gridy = GridBagConstraints.RELATIVE;
        gbc.gridwidth = 2;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1.0;
        container.add(sec, gbc);
    }

    private void addInfoRow(JPanel container, String libelle, String valeur) {
        Color bg = (rowIndex++ % 2 == 0) ? BG_CARD : BG_ROW_ALT;
        JPanel row = new JPanel(new GridBagLayout());
        row.setBackground(bg);
        row.setBorder(new EmptyBorder(7, 10, 7, 10));

        JLabel lbl = new JLabel(libelle);
        lbl.setFont(FONT_LABEL);
        lbl.setForeground(TEXT_MUTED);

        String display = (valeur == null || valeur.isBlank()) ? "-" : valeur;
        JLabel val = new JLabel(display);
        val.setFont(FONT_VALUE);
        val.setForeground("-".equals(display) ? TEXT_MUTED : TEXT_PRIMARY);

        GridBagConstraints c1 = new GridBagConstraints();
        c1.gridx = 0;
        c1.gridy = 0;
        c1.weightx = 0.42;
        c1.anchor = GridBagConstraints.WEST;
        row.add(lbl, c1);

        GridBagConstraints c2 = new GridBagConstraints();
        c2.gridx = 1;
        c2.gridy = 0;
        c2.weightx = 0.58;
        c2.anchor = GridBagConstraints.EAST;
        row.add(val, c2);

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.gridy = GridBagConstraints.RELATIVE;
        gbc.gridwidth = 2;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1.0;
        container.add(row, gbc);
    }

    private void styleInput(JTextField field) {
        field.setFont(FONT_INPUT);
        field.setForeground(TEXT_PRIMARY);
        field.setBackground(BG_CARD);
        field.setCaretColor(PRIMARY);
        field.setBorder(BorderFactory.createCompoundBorder(
                new RoundedLineBorder(BORDER_INPUT, 10, 1),
                new EmptyBorder(6, 10, 6, 10)
        ));
        field.addFocusListener(new FocusAdapter() {
            @Override
            public void focusGained(FocusEvent e) {
                field.setBorder(BorderFactory.createCompoundBorder(
                        new RoundedLineBorder(BORDER_FOCUS, 10, 2),
                        new EmptyBorder(5, 9, 5, 9)
                ));
            }

            @Override
            public void focusLost(FocusEvent e) {
                field.setBorder(BorderFactory.createCompoundBorder(
                        new RoundedLineBorder(BORDER_INPUT, 10, 1),
                        new EmptyBorder(6, 10, 6, 10)
                ));
            }
        });
    }

    private JButton buildPrimaryButton(String text) {
        JButton btn = new JButton(text) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(getModel().isRollover() ? PRIMARY_HOVER : PRIMARY);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 12, 12);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        btn.setFont(FONT_BTN);
        btn.setForeground(Color.WHITE);
        btn.setContentAreaFilled(false);
        btn.setBorderPainted(false);
        btn.setFocusPainted(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setBorder(new EmptyBorder(8, 16, 8, 16));
        return btn;
    }

    private JButton buildSecondaryButton(String text) {
        JButton btn = new JButton(text) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(getModel().isRollover() ? SECONDARY_HOVER : SECONDARY_BG);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 12, 12);
                g2.setColor(BORDER_CARD);
                g2.setStroke(new BasicStroke(1f));
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 12, 12);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        btn.setFont(FONT_BTN);
        btn.setForeground(TEXT_PRIMARY);
        btn.setContentAreaFilled(false);
        btn.setBorderPainted(false);
        btn.setFocusPainted(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setBorder(new EmptyBorder(8, 16, 8, 16));
        return btn;
    }

    private void styleTable(JTable table) {
        table.setRowHeight(30);
        table.setFont(FONT_LABEL);
        table.setForeground(TEXT_PRIMARY);
        table.setBackground(BG_CARD);
        table.setGridColor(BORDER_CARD);
        table.setSelectionBackground(BG_ACCENT_SOFT);
        table.setSelectionForeground(TEXT_PRIMARY);
        table.setShowVerticalLines(false);

        JTableHeader header = table.getTableHeader();
        if (header != null) {
            header.setFont(FONT_TABLE_HEADER);
            header.setBackground(BG_ROW_ALT);
            header.setForeground(TEXT_PRIMARY);
            header.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, BORDER_CARD));
        }
    }

    private void showInfo(String message) {
        showDialog("Information", message, DialogTone.INFO);
    }

    private void showSuccess(String message) {
        showDialog("Succès", message, DialogTone.SUCCESS);
    }

    private void showWarning(String message) {
        showDialog("Attention", message, DialogTone.WARNING);
    }

    private void showError(String message) {
        showDialog("Erreur", message, DialogTone.ERROR);
    }

    private void showDialog(String title, String message, DialogTone tone) {
        Color badgeBg;
        Color badgeFg;
        String badgeText;
        switch (tone) {
            case SUCCESS -> {
                badgeBg = new Color(224, 242, 254);
                badgeFg = new Color(3, 105, 161);
                badgeText = "OK";
            }
            case WARNING -> {
                badgeBg = new Color(254, 243, 199);
                badgeFg = new Color(180, 83, 9);
                badgeText = "!";
            }
            case ERROR -> {
                badgeBg = BG_ALERT_SOFT;
                badgeFg = TEXT_ALERT;
                badgeText = "X";
            }
            default -> {
                badgeBg = BG_ACCENT_SOFT;
                badgeFg = PRIMARY;
                badgeText = "i";
            }
        }

        JDialog dialog = new JDialog(SwingUtilities.getWindowAncestor(this), title, Dialog.ModalityType.APPLICATION_MODAL);
        dialog.setResizable(false);
        dialog.getContentPane().setBackground(BG_APP);

        RoundedPanel card = new RoundedPanel(18, BG_CARD, BORDER_CARD);
        card.setLayout(new BorderLayout(14, 12));
        card.setBorder(new EmptyBorder(18, 20, 16, 20));

        RoundedPanel badge = new RoundedPanel(999, badgeBg, null);
        badge.setPreferredSize(new Dimension(42, 42));
        badge.setLayout(new BorderLayout());
        JLabel lblBadge = new JLabel(badgeText, JLabel.CENTER);
        lblBadge.setFont(new Font("Segoe UI", Font.BOLD, 16));
        lblBadge.setForeground(badgeFg);
        badge.add(lblBadge, BorderLayout.CENTER);

        JPanel textCol = new JPanel();
        textCol.setLayout(new BoxLayout(textCol, BoxLayout.Y_AXIS));
        textCol.setOpaque(false);

        JLabel lblTitle = new JLabel(title);
        lblTitle.setFont(new Font("Segoe UI", Font.BOLD, 15));
        lblTitle.setForeground(TEXT_PRIMARY);

        JTextArea area = new JTextArea(message == null || message.isBlank() ? "Notification" : message);
        area.setFont(FONT_LABEL);
        area.setForeground(TEXT_MUTED);
        area.setOpaque(false);
        area.setEditable(false);
        area.setFocusable(false);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setColumns(34);
        area.setRows(Math.min(6, Math.max(2, (message == null ? 20 : message.length()) / 42 + 1)));

        textCol.add(lblTitle);
        textCol.add(Box.createVerticalStrut(6));
        textCol.add(area);

        JPanel body = new JPanel(new BorderLayout(14, 0));
        body.setOpaque(false);
        body.add(badge, BorderLayout.NORTH);
        body.add(textCol, BorderLayout.CENTER);

        JButton btnOk = buildPrimaryButton("Compris");
        btnOk.addActionListener(e -> dialog.dispose());

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        actions.setOpaque(false);
        actions.add(btnOk);

        card.add(body, BorderLayout.CENTER);
        card.add(actions, BorderLayout.SOUTH);

        JPanel outer = new JPanel(new BorderLayout());
        outer.setBackground(BG_APP);
        outer.setBorder(new EmptyBorder(12, 12, 12, 12));
        outer.add(card, BorderLayout.CENTER);

        dialog.setContentPane(outer);
        dialog.pack();
        dialog.setLocationRelativeTo(this);
        dialog.setVisible(true);
    }

    private void enregistrerMedecin() {
        String saisi = txtMedecin.getText().trim();
        String actuel = dossier.getMedecinTraitant() == null ? "" : dossier.getMedecinTraitant();
        if (saisi.equals(actuel)) {
            showInfo("Aucun changement détecté.");
            return;
        }
        try {
            boolean ok = dossierService.modifierMedecinTraitant(patient.getIdPatient(), saisi);
            dossier = dossierService.getDossierDuPatient(patient.getIdPatient());
            if (dossier.getNumeroDossier() == null || dossier.getNumeroDossier().isBlank()) {
                dossier.setNumeroDossier(DossierMedical.genererNumeroDossier());
            }
            dossier.actualiserDateModification();
            txtMedecin.setText(dossier.getMedecinTraitant() == null ? "" : dossier.getMedecinTraitant());
            patientService.enregistrerActionAdministrative(
                    patient.getIdPatient(),
                    "MEDECIN_TRAITANT",
                    "Médecin traitant (" + dossier.getNumeroDossier() + ") : "
                            + (dossier.getMedecinTraitant() == null ? "aucun" : dossier.getMedecinTraitant()),
                    roleCourant
            );
            chargerHistoriqueAdmin();
            showSuccess(ok ? "Médecin traitant enregistré." : "Aucune modification.");
        } catch (Exception ex) {
            showError(ex.getMessage());
        }
    }

    private static class RoundedPanel extends JPanel {
        private final int radius;
        private final Color fillColor;
        private final Color borderColor;

        RoundedPanel(int radius, Color fillColor, Color borderColor) {
            this.radius = radius;
            this.fillColor = fillColor;
            this.borderColor = borderColor;
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(fillColor);
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), radius, radius);
            if (borderColor != null) {
                g2.setColor(borderColor);
                g2.setStroke(new BasicStroke(1f));
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, radius, radius);
            }
            g2.dispose();
            super.paintComponent(g);
        }
    }

    private static class RoundedLineBorder extends AbstractBorder {
        private final Color color;
        private final int radius;
        private final int thickness;

        RoundedLineBorder(Color color, int radius, int thickness) {
            this.color = color;
            this.radius = radius;
            this.thickness = thickness;
        }

        @Override
        public void paintBorder(Component c, Graphics g, int x, int y, int width, int height) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(color);
            g2.setStroke(new BasicStroke(thickness));
            g2.drawRoundRect(x, y, width - 1, height - 1, radius, radius);
            g2.dispose();
        }
    }
}