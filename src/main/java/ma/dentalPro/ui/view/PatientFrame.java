package ma.dentalPro.ui.view;

import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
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
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.Objects;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.DefaultComboBoxModel;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import ma.dentalPro.config.ApplicationContext;
import ma.dentalPro.domain.GroupeSanguin;
import ma.dentalPro.domain.Mutuelle;
import ma.dentalPro.domain.PageResult;
import ma.dentalPro.domain.Patient;
import ma.dentalPro.domain.PatientRechercheCritere;
import ma.dentalPro.domain.RoleUtilisateur;
import ma.dentalPro.domain.Sexe;
import ma.dentalPro.service.api.DossierMedicalService;
import ma.dentalPro.service.api.MutuelleService;
import ma.dentalPro.service.api.PatientService;
import ma.dentalPro.shared.ValidationException;

public class PatientFrame extends JFrame {

    private static final DateTimeFormatter FORMAT_DATE =
            DateTimeFormatter.ofPattern("dd/MM/uuuu").withResolverStyle(ResolverStyle.STRICT);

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

    private static final Color DANGER_DARK = new Color(159, 18, 57);
    private static final Color DANGER_LIGHT = new Color(225, 29, 72);
    private static final Color TEXT_ALERT = new Color(190, 18, 60);

    private static final Color BORDER_CARD = new Color(226, 232, 240);
    private static final Color BORDER_INPUT = new Color(203, 213, 225);
    private static final Color BORDER_FOCUS = new Color(79, 70, 229);

    private static final Color TEXT_PRIMARY = new Color(15, 23, 42);
    private static final Color TEXT_MUTED = new Color(100, 116, 139);

    private static final Font FONT_TITLE = new Font("Segoe UI", Font.BOLD, 21);
    private static final Font FONT_SUBTITLE = new Font("Segoe UI", Font.PLAIN, 12);
    private static final Font FONT_SECTION = new Font("Segoe UI", Font.BOLD, 11);
    private static final Font FONT_LABEL = new Font("Segoe UI", Font.BOLD, 12);
    private static final Font FONT_INPUT = new Font("Segoe UI", Font.PLAIN, 13);
    private static final Font FONT_BTN = new Font("Segoe UI", Font.BOLD, 12);
    private static final Font FONT_TABLE = new Font("Segoe UI", Font.PLAIN, 13);
    private static final Font FONT_TABLE_HEADER = new Font("Segoe UI", Font.BOLD, 12);

    private enum DialogTone {
        INFO, SUCCESS, WARNING, ERROR
    }

    private static final String STATUT_ACTIF = "Actif";
    private static final String STATUT_ARCHIVE = "Archivé";

    private final PatientService patientService;
    private final RoleUtilisateur roleCourant;

    private boolean rechargement = false;
    private int currentPage = 0;
    private int totalPages = 1;
    private static final int TAILLE_PAGE = 12;

    private final JComboBox<RoleUtilisateur> cbRole = new JComboBox<>(RoleUtilisateur.values());
    private final JTextField txtRecherche = new JTextField(20);
    private final JComboBox<String> cbFiltreStatut = new JComboBox<>(new String[]{"Tous", "Actifs", "Archivés"});
    private final JComboBox<Object> cbFiltreSexe = new JComboBox<>(construireChoixSexe());
    private final JComboBox<Object> cbFiltreMutuelle = new JComboBox<>();

    private final JTextField txtNom = new JTextField(9);
    private final JTextField txtPrenom = new JTextField(9);
    private final JTextField txtDateNaissance = new JTextField(8);
    private final JLabel lblAge = new JLabel("Âge : -");
    private final JComboBox<Object> cbSexe = new JComboBox<>(construireChoixSexe());
    private final JTextField txtEmail = new JTextField(12);
    private final JTextField txtTelephone = new JTextField(9);

    private final JTextField txtCin = new JTextField(8);
    private final JTextField txtAdresse = new JTextField(12);
    private final JTextField txtProfession = new JTextField(9);
    private final JComboBox<GroupeSanguin> cbGroupeSanguin = new JComboBox<>(GroupeSanguin.values());
    private final JTextField txtNumeroAssurance = new JTextField(9);
    private final JTextField txtContactUrgenceNom = new JTextField(9);
    private final JTextField txtContactUrgenceTel = new JTextField(9);

    private final JButton btnPrevPage = buildSecondaryButton("Précédent");
    private final JButton btnNextPage = buildSecondaryButton("Suivant");
    private final JLabel lblPagination = new JLabel("Page 1 / 1 (0 patient)");

    private final DefaultTableModel tableModel = new DefaultTableModel(
            new Object[]{"ID", "Nom", "Prénom", "CIN", "Date de naissance", "Âge", "Sexe",
                    "Email", "Téléphone", "Tél urgence", "Mutuelle", "Statut"}, 0
    ) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable table = new JTable(tableModel);

    public PatientFrame(PatientService patientService) {
        this(patientService, RoleUtilisateur.SECRETAIRE);
    }

    public PatientFrame(PatientService patientService, RoleUtilisateur roleCourant) {
        this.patientService = patientService;
        this.roleCourant = roleCourant == null ? RoleUtilisateur.SECRETAIRE : roleCourant;

        setTitle("DentalPro - Gestion des Patients (E-04)");
        setSize(1360, 720);
        setMinimumSize(new Dimension(1140, 600));
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout());
        getContentPane().setBackground(BG_APP);

        add(buildHeroHeader(), BorderLayout.NORTH);

        // Ligne 1 : recherche (nom, téléphone ou ID) + filtres + rôle
        JPanel recherchePanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 7, 4));
        recherchePanel.setOpaque(false);
        addFieldLabel(recherchePanel, "Recherche (Nom / Tél / ID) :");
        styleRoundedInput(txtRecherche);
        recherchePanel.add(txtRecherche);

        addFieldLabel(recherchePanel, "Statut :");
        styleCombo(cbFiltreStatut);
        recherchePanel.add(cbFiltreStatut);

        addFieldLabel(recherchePanel, "Sexe :");
        styleCombo(cbFiltreSexe);
        recherchePanel.add(cbFiltreSexe);

        addFieldLabel(recherchePanel, "Mutuelle :");
        styleCombo(cbFiltreMutuelle);
        chargerFiltreMutuelles();
        recherchePanel.add(cbFiltreMutuelle);

        JButton btnEffacerRecherche = buildSecondaryButton("Réinitialiser");
        recherchePanel.add(btnEffacerRecherche);

        addFieldLabel(recherchePanel, "Rôle :");
        cbRole.setSelectedItem(this.roleCourant);
        styleCombo(cbRole);
        recherchePanel.add(cbRole);

        // Ligne 2 : formulaire principal
        JPanel champsPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 7, 4));
        champsPanel.setOpaque(false);
        addFieldLabel(champsPanel, "Nom :");
        styleRoundedInput(txtNom);
        champsPanel.add(txtNom);

        addFieldLabel(champsPanel, "Prénom :");
        styleRoundedInput(txtPrenom);
        champsPanel.add(txtPrenom);

        addFieldLabel(champsPanel, "Naissance (jj/mm/aaaa) :");
        styleRoundedInput(txtDateNaissance);
        champsPanel.add(txtDateNaissance);

        lblAge.setFont(FONT_BTN);
        lblAge.setForeground(PRIMARY);
        RoundedPanel agePill = new RoundedPanel(999, BG_ACCENT_SOFT, new Color(199, 210, 254));
        agePill.setLayout(new BorderLayout());
        agePill.setBorder(new EmptyBorder(4, 10, 4, 10));
        agePill.add(lblAge, BorderLayout.CENTER);
        champsPanel.add(agePill);

        addFieldLabel(champsPanel, "Sexe :");
        styleCombo(cbSexe);
        champsPanel.add(cbSexe);

        addFieldLabel(champsPanel, "Email :");
        styleRoundedInput(txtEmail);
        champsPanel.add(txtEmail);

        addFieldLabel(champsPanel, "Tél :");
        styleRoundedInput(txtTelephone);
        champsPanel.add(txtTelephone);

        // Ligne 3 : formulaire complémentaire
        JPanel champsPanel2 = new JPanel(new FlowLayout(FlowLayout.LEFT, 7, 4));
        champsPanel2.setOpaque(false);
        addFieldLabel(champsPanel2, "CIN :");
        styleRoundedInput(txtCin);
        champsPanel2.add(txtCin);

        addFieldLabel(champsPanel2, "Adresse :");
        styleRoundedInput(txtAdresse);
        champsPanel2.add(txtAdresse);

        addFieldLabel(champsPanel2, "Profession :");
        styleRoundedInput(txtProfession);
        champsPanel2.add(txtProfession);

        addFieldLabel(champsPanel2, "Groupe sanguin :");
        styleCombo(cbGroupeSanguin);
        champsPanel2.add(cbGroupeSanguin);

        addFieldLabel(champsPanel2, "N° assurance :");
        styleRoundedInput(txtNumeroAssurance);
        champsPanel2.add(txtNumeroAssurance);

        addFieldLabel(champsPanel2, "Contact urgence :");
        styleRoundedInput(txtContactUrgenceNom);
        champsPanel2.add(txtContactUrgenceNom);

        addFieldLabel(champsPanel2, "Tél urgence :");
        styleRoundedInput(txtContactUrgenceTel);
        champsPanel2.add(txtContactUrgenceTel);

        // Ligne 4 : boutons
        JButton btnAjouter = buildPrimaryButton("Ajouter");
        JButton btnModifier = buildSecondaryButton("Modifier");
        JButton btnArchiver = buildDangerButton("Archiver / Désarchiver");
        JButton btnVider = buildSecondaryButton("Vider le formulaire");
        JButton btnMutuelles = buildSecondaryButton("Gérer les mutuelles");
        JButton btnDossier = buildPrimaryButton("Dossier médical (E-05)");

        JPanel boutonsPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        boutonsPanel.setOpaque(false);
        boutonsPanel.add(btnAjouter);
        boutonsPanel.add(btnModifier);
        boutonsPanel.add(btnArchiver);
        boutonsPanel.add(btnVider);
        boutonsPanel.add(Box.createHorizontalStrut(8));
        boutonsPanel.add(btnMutuelles);
        boutonsPanel.add(btnDossier);

        RoundedPanel formCard = new RoundedPanel(18, BG_CARD, BORDER_CARD);
        formCard.setLayout(new BoxLayout(formCard, BoxLayout.Y_AXIS));
        formCard.setBorder(new EmptyBorder(12, 16, 12, 16));
        formCard.add(recherchePanel);
        formCard.add(createSectionDivider("INFORMATIONS PRINCIPALES"));
        formCard.add(champsPanel);
        formCard.add(createSectionDivider("INFORMATIONS COMPLÉMENTAIRES & URGENCE"));
        formCard.add(champsPanel2);
        formCard.add(createSectionDivider("ACTIONS"));
        formCard.add(boutonsPanel);

        JPanel topWrap = new JPanel(new BorderLayout());
        topWrap.setBackground(BG_APP);
        topWrap.setBorder(new EmptyBorder(14, 16, 6, 16));
        topWrap.add(formCard, BorderLayout.CENTER);

        styleTable(table);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);

        JScrollPane tableScroll = new JScrollPane(table);
        tableScroll.setBackground(BG_CARD);
        tableScroll.getViewport().setBackground(BG_CARD);
        tableScroll.setBorder(new RoundedLineBorder(BORDER_CARD, 12, 1));
        tableScroll.getVerticalScrollBar().setUnitIncrement(16);

        JPanel pagerPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 4));
        pagerPanel.setOpaque(false);
        lblPagination.setFont(FONT_LABEL);
        lblPagination.setForeground(TEXT_MUTED);
        pagerPanel.add(lblPagination);
        pagerPanel.add(btnPrevPage);
        pagerPanel.add(btnNextPage);

        RoundedPanel tableCard = new RoundedPanel(18, BG_CARD, BORDER_CARD);
        tableCard.setLayout(new BorderLayout(0, 6));
        tableCard.setBorder(new EmptyBorder(12, 12, 8, 12));
        tableCard.add(tableScroll, BorderLayout.CENTER);
        tableCard.add(pagerPanel, BorderLayout.SOUTH);

        JPanel bottomWrap = new JPanel(new BorderLayout());
        bottomWrap.setBackground(BG_APP);
        bottomWrap.setBorder(new EmptyBorder(4, 16, 16, 16));
        bottomWrap.add(tableCard, BorderLayout.CENTER);

        JPanel body = new JPanel(new BorderLayout());
        body.setBackground(BG_APP);
        body.add(topWrap, BorderLayout.NORTH);
        body.add(bottomWrap, BorderLayout.CENTER);

        add(body, BorderLayout.CENTER);

        btnAjouter.addActionListener(e -> ajouterPatient());
        btnModifier.addActionListener(e -> modifierPatient());
        btnArchiver.addActionListener(e -> archiverOuDesarchiverPatient());
        btnVider.addActionListener(e -> viderFormulaire());
        btnMutuelles.addActionListener(e -> ouvrirMutuelles());
        btnDossier.addActionListener(e -> ouvrirDossier());
        btnEffacerRecherche.addActionListener(e -> reinitialiserRecherche());

        btnPrevPage.addActionListener(e -> {
            if (currentPage > 0) {
                currentPage--;
                actualiserTable();
            }
        });
        btnNextPage.addActionListener(e -> {
            if (currentPage + 1 < totalPages) {
                currentPage++;
                actualiserTable();
            }
        });

        cbFiltreStatut.addActionListener(e -> {
            currentPage = 0;
            actualiserTable();
        });
        cbFiltreSexe.addActionListener(e -> {
            currentPage = 0;
            actualiserTable();
        });
        cbFiltreMutuelle.addActionListener(e -> {
            currentPage = 0;
            actualiserTable();
        });

        txtRecherche.getDocument().addDocumentListener(surChangement(() -> {
            currentPage = 0;
            actualiserTable();
        }));
        txtDateNaissance.getDocument().addDocumentListener(surChangement(this::mettreAJourAge));

        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting() && !rechargement) {
                remplirFormulaireDepuisSelection();
            }
        });

        addWindowFocusListener(new WindowAdapter() {
            @Override
            public void windowGainedFocus(WindowEvent e) {
                chargerFiltreMutuelles();
                actualiserTable();
            }
        });

        actualiserTable();
    }

    private RoleUtilisateur getRoleSelectionne() {
        return cbRole.getSelectedItem() instanceof RoleUtilisateur r ? r : this.roleCourant;
    }

    private void chargerFiltreMutuelles() {
        Object selected = cbFiltreMutuelle.getSelectedItem();
        DefaultComboBoxModel<Object> model = new DefaultComboBoxModel<>();
        model.addElement("Toutes");
        try {
            var mutuelleService = ApplicationContext.getInstance().getBean(MutuelleService.class);
            if (mutuelleService != null) {
                for (Mutuelle m : mutuelleService.getAll()) {
                    model.addElement(m);
                }
            }
        } catch (Exception ignored) {
        }
        cbFiltreMutuelle.setModel(model);
        cbFiltreMutuelle.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                          boolean isSelected, boolean cellHasFocus) {
                super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                if (value instanceof Mutuelle m) {
                    setText(m.getNom());
                } else {
                    setText(String.valueOf(value));
                }
                return this;
            }
        });
        if (selected != null) {
            cbFiltreMutuelle.setSelectedItem(selected);
        }
    }

    private void reinitialiserRecherche() {
        txtRecherche.setText("");
        cbFiltreStatut.setSelectedIndex(0);
        cbFiltreSexe.setSelectedIndex(0);
        cbFiltreMutuelle.setSelectedIndex(0);
        currentPage = 0;
        actualiserTable();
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
                g2.fillOval(getWidth() - 180, -65, 250, 250);
                g2.dispose();
            }
        };
        hero.setBorder(new EmptyBorder(16, 22, 16, 22));

        RoundedPanel badge = new RoundedPanel(14, HEADER_GLOW, new Color(255, 255, 255, 120));
        badge.setPreferredSize(new Dimension(48, 48));
        badge.setLayout(new BorderLayout());
        JLabel icon = new JLabel("✚", JLabel.CENTER);
        icon.setFont(new Font("Segoe UI", Font.BOLD, 20));
        icon.setForeground(HEADER_DARK);
        badge.add(icon, BorderLayout.CENTER);

        JPanel titles = new JPanel();
        titles.setLayout(new BoxLayout(titles, BoxLayout.Y_AXIS));
        titles.setOpaque(false);

        JLabel title = new JLabel("DentalPro • Gestion des Patients");
        title.setFont(FONT_TITLE);
        title.setForeground(Color.WHITE);

        JLabel sub = new JLabel("Répertoire patients, recherche par nom/tél/ID, filtres, pagination et dossiers médicaux");
        sub.setFont(FONT_SUBTITLE);
        sub.setForeground(new Color(224, 231, 255));

        titles.add(title);
        titles.add(Box.createVerticalStrut(2));
        titles.add(sub);

        hero.add(badge, BorderLayout.WEST);
        hero.add(titles, BorderLayout.CENTER);
        return hero;
    }

    private JPanel createSectionDivider(String title) {
        JPanel divider = new JPanel(new GridBagLayout());
        divider.setOpaque(false);
        divider.setBorder(new EmptyBorder(6, 8, 2, 8));

        JLabel lbl = new JLabel(title);
        lbl.setFont(FONT_SECTION);
        lbl.setForeground(PRIMARY);

        GridBagConstraints l = new GridBagConstraints();
        l.gridx = 0;
        l.gridy = 0;
        l.anchor = GridBagConstraints.WEST;
        l.insets = new Insets(0, 0, 0, 10);
        divider.add(lbl, l);

        JPanel line = new JPanel();
        line.setBackground(BORDER_CARD);
        line.setPreferredSize(new Dimension(10, 1));
        GridBagConstraints r = new GridBagConstraints();
        r.gridx = 1;
        r.gridy = 0;
        r.weightx = 1.0;
        r.fill = GridBagConstraints.HORIZONTAL;
        divider.add(line, r);

        return divider;
    }

    private void addFieldLabel(JPanel panel, String text) {
        JLabel lbl = new JLabel(text);
        lbl.setFont(FONT_LABEL);
        lbl.setForeground(TEXT_PRIMARY);
        panel.add(lbl);
    }

    private void styleRoundedInput(JTextField field) {
        field.setFont(FONT_INPUT);
        field.setForeground(TEXT_PRIMARY);
        field.setBackground(BG_CARD);
        field.setCaretColor(PRIMARY);
        field.setBorder(BorderFactory.createCompoundBorder(
                new RoundedLineBorder(BORDER_INPUT, 10, 1),
                new EmptyBorder(5, 7, 5, 7)
        ));
        field.addFocusListener(new FocusAdapter() {
            @Override
            public void focusGained(FocusEvent e) {
                field.setBorder(BorderFactory.createCompoundBorder(
                        new RoundedLineBorder(BORDER_FOCUS, 10, 2),
                        new EmptyBorder(4, 6, 4, 6)
                ));
            }

            @Override
            public void focusLost(FocusEvent e) {
                field.setBorder(BorderFactory.createCompoundBorder(
                        new RoundedLineBorder(BORDER_INPUT, 10, 1),
                        new EmptyBorder(5, 7, 5, 7)
                ));
            }
        });
    }

    private void styleCombo(JComboBox<?> combo) {
        combo.setFont(FONT_INPUT);
        combo.setForeground(TEXT_PRIMARY);
        combo.setBackground(BG_CARD);
    }

    private void styleTable(JTable tbl) {
        tbl.setFont(FONT_TABLE);
        tbl.setRowHeight(32);
        tbl.setShowGrid(false);
        tbl.setIntercellSpacing(new Dimension(0, 0));
        tbl.setSelectionBackground(BG_ACCENT_SOFT);
        tbl.setSelectionForeground(TEXT_PRIMARY);
        tbl.setFillsViewportHeight(true);

        JTableHeader header = tbl.getTableHeader();
        header.setFont(FONT_TABLE_HEADER);
        header.setBackground(BG_ROW_ALT);
        header.setForeground(TEXT_MUTED);
        header.setPreferredSize(new Dimension(header.getPreferredSize().width, 36));
        header.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, BORDER_CARD));

        tbl.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object value, boolean isSelected,
                                                           boolean hasFocus, int row, int column) {
                Component c = super.getTableCellRendererComponent(t, value, isSelected, hasFocus, row, column);
                boolean archive = STATUT_ARCHIVE.equals(t.getValueAt(row, 11));
                Font police = (column == 1 || column == 2) ? FONT_LABEL : FONT_TABLE;
                setFont(archive ? police.deriveFont(Font.ITALIC) : police);
                if (isSelected) {
                    c.setBackground(BG_ACCENT_SOFT);
                    c.setForeground(TEXT_PRIMARY);
                } else {
                    c.setBackground(row % 2 == 0 ? BG_CARD : BG_ROW_ALT);
                    if (column == 11 && archive) {
                        c.setForeground(DANGER_DARK);
                    } else if (archive) {
                        c.setForeground(TEXT_MUTED);
                    } else {
                        c.setForeground(column == 10 ? PRIMARY : TEXT_PRIMARY);
                    }
                }
                setBorder(new EmptyBorder(0, 10, 0, 10));
                return c;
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
        btn.setBorder(new EmptyBorder(7, 16, 7, 16));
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
        btn.setBorder(new EmptyBorder(7, 16, 7, 16));
        return btn;
    }

    private JButton buildDangerButton(String text) {
        JButton btn = new JButton(text) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(getModel().isRollover() ? DANGER_LIGHT : DANGER_DARK);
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
        btn.setBorder(new EmptyBorder(7, 16, 7, 16));
        return btn;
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
        area.setFont(FONT_TABLE);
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

    private boolean confirmDialog(String title, String message) {
        final boolean[] confirmed = {false};

        JDialog dialog = new JDialog(SwingUtilities.getWindowAncestor(this), title, Dialog.ModalityType.APPLICATION_MODAL);
        dialog.setResizable(false);
        dialog.getContentPane().setBackground(BG_APP);

        RoundedPanel card = new RoundedPanel(18, BG_CARD, BORDER_CARD);
        card.setLayout(new BorderLayout(14, 12));
        card.setBorder(new EmptyBorder(18, 20, 16, 20));

        RoundedPanel badge = new RoundedPanel(999, new Color(254, 243, 199), null);
        badge.setPreferredSize(new Dimension(42, 42));
        badge.setLayout(new BorderLayout());
        JLabel lblBadge = new JLabel("?", JLabel.CENTER);
        lblBadge.setFont(new Font("Segoe UI", Font.BOLD, 16));
        lblBadge.setForeground(new Color(180, 83, 9));
        badge.add(lblBadge, BorderLayout.CENTER);

        JPanel textCol = new JPanel();
        textCol.setLayout(new BoxLayout(textCol, BoxLayout.Y_AXIS));
        textCol.setOpaque(false);

        JLabel lblTitle = new JLabel(title);
        lblTitle.setFont(new Font("Segoe UI", Font.BOLD, 15));
        lblTitle.setForeground(TEXT_PRIMARY);

        JTextArea area = new JTextArea(message == null || message.isBlank() ? "Confirmer l'action ?" : message);
        area.setFont(FONT_TABLE);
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

        JButton btnAnnuler = buildSecondaryButton("Annuler");
        btnAnnuler.addActionListener(e -> dialog.dispose());

        JButton btnConfirmer = buildPrimaryButton("Confirmer");
        btnConfirmer.addActionListener(e -> {
            confirmed[0] = true;
            dialog.dispose();
        });

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        actions.add(btnAnnuler);
        actions.add(btnConfirmer);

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
        return confirmed[0];
    }

    private static Object[] construireChoixSexe() {
        Object[] choix = new Object[Sexe.values().length + 1];
        choix[0] = "";
        System.arraycopy(Sexe.values(), 0, choix, 1, Sexe.values().length);
        return choix;
    }

    private static String texte(String valeur) {
        return valeur == null ? "" : valeur;
    }

    private static DocumentListener surChangement(Runnable action) {
        return new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { action.run(); }
            @Override public void removeUpdate(DocumentEvent e) { action.run(); }
            @Override public void changedUpdate(DocumentEvent e) { action.run(); }
        };
    }

    private LocalDate lireDate() {
        var texte = txtDateNaissance.getText().trim();
        if (texte.isEmpty()) {
            return null;
        }
        try {
            return LocalDate.parse(texte, FORMAT_DATE);
        } catch (DateTimeParseException e) {
            throw new ValidationException("Date invalide : utilise le format jj/mm/aaaa (ex : 20/05/2001).");
        }
    }

    private Sexe lireSexe() {
        return cbSexe.getSelectedItem() instanceof Sexe s ? s : null;
    }

    private Patient lireFormulaire() {
        var patient = new Patient();
        patient.setNom(txtNom.getText());
        patient.setPrenom(txtPrenom.getText());
        patient.setDateNaissance(lireDate());
        patient.setSexe(lireSexe());
        patient.setEmail(txtEmail.getText());
        patient.setTelephone(txtTelephone.getText());
        patient.setCin(txtCin.getText());
        patient.setAdresse(txtAdresse.getText());
        patient.setProfession(txtProfession.getText());
        patient.setGroupeSanguin((GroupeSanguin) cbGroupeSanguin.getSelectedItem());
        patient.setNumeroAssurance(txtNumeroAssurance.getText());
        patient.setContactUrgenceNom(txtContactUrgenceNom.getText());
        patient.setContactUrgenceTelephone(txtContactUrgenceTel.getText());
        return patient;
    }

    private void mettreAJourAge() {
        try {
            var naissance = lireDate();
            if (naissance != null && !naissance.isAfter(LocalDate.now())) {
                lblAge.setText("Âge : " + Patient.calculerAge(naissance, LocalDate.now()) + " ans");
                return;
            }
        } catch (ValidationException ignored) {
        }
        lblAge.setText("Âge : -");
    }

    private Long idSelectionne() {
        int row = table.getSelectedRow();
        if (row == -1) {
            return null;
        }
        return ((Number) tableModel.getValueAt(row, 0)).longValue();
    }

    private void selectionnerLigne(Long id) {
        for (int i = 0; i < tableModel.getRowCount(); i++) {
            if (id.equals(((Number) tableModel.getValueAt(i, 0)).longValue())) {
                table.setRowSelectionInterval(i, i);
                return;
            }
        }
    }

    private void viderFormulaire() {
        txtNom.setText("");
        txtPrenom.setText("");
        txtDateNaissance.setText("");
        cbSexe.setSelectedIndex(0);
        txtEmail.setText("");
        txtTelephone.setText("");
        txtCin.setText("");
        txtAdresse.setText("");
        txtProfession.setText("");
        cbGroupeSanguin.setSelectedItem(GroupeSanguin.INCONNU);
        txtNumeroAssurance.setText("");
        txtContactUrgenceNom.setText("");
        txtContactUrgenceTel.setText("");
        table.clearSelection();
    }

    private void remplirFormulaireDepuisSelection() {
        var id = idSelectionne();
        if (id == null) {
            return;
        }
        var p = patientService.findById(id);
        if (p == null) {
            return;
        }
        txtNom.setText(texte(p.getNom()));
        txtPrenom.setText(texte(p.getPrenom()));
        txtDateNaissance.setText(p.getDateNaissance() == null ? "" : p.getDateNaissance().format(FORMAT_DATE));
        cbSexe.setSelectedItem(p.getSexe() == null ? "" : p.getSexe());
        txtEmail.setText(texte(p.getEmail()));
        txtTelephone.setText(texte(p.getTelephone()));
        txtCin.setText(texte(p.getCin()));
        txtAdresse.setText(texte(p.getAdresse()));
        txtProfession.setText(texte(p.getProfession()));
        cbGroupeSanguin.setSelectedItem(p.getGroupeSanguin() == null ? GroupeSanguin.INCONNU : p.getGroupeSanguin());
        txtNumeroAssurance.setText(texte(p.getNumeroAssurance()));
        txtContactUrgenceNom.setText(texte(p.getContactUrgenceNom()));
        txtContactUrgenceTel.setText(texte(p.getContactUrgenceTelephone()));
    }

    private void actualiserTable() {
        Long idAvant = idSelectionne();
        rechargement = true;
        try {
            Boolean filtreArchive = switch (String.valueOf(cbFiltreStatut.getSelectedItem())) {
                case "Actifs" -> Boolean.FALSE;
                case "Archivés" -> Boolean.TRUE;
                default -> null;
            };
            Sexe filtreSexe = cbFiltreSexe.getSelectedItem() instanceof Sexe s ? s : null;
            Long filtreMutuelle = cbFiltreMutuelle.getSelectedItem() instanceof Mutuelle m ? m.getIdMutuelle() : null;

            PatientRechercheCritere critere = PatientRechercheCritere.builder()
                    .recherche(txtRecherche.getText())
                    .archive(filtreArchive)
                    .sexe(filtreSexe)
                    .idMutuelle(filtreMutuelle)
                    .page(currentPage)
                    .taillePage(TAILLE_PAGE)
                    .build();

            PageResult<Patient> pageRes = patientService.rechercherPagine(critere);
            currentPage = pageRes.getPage();
            totalPages = Math.max(1, pageRes.getTotalPages());

            tableModel.setRowCount(0);
            for (Patient p : pageRes.getItems()) {
                tableModel.addRow(new Object[]{
                        p.getIdPatient(),
                        p.getNom(),
                        p.getPrenom(),
                        texte(p.getCin()),
                        p.getDateNaissance() == null ? "" : p.getDateNaissance().format(FORMAT_DATE),
                        p.getAge(),
                        p.getSexe() == null ? "" : p.getSexe().toString(),
                        texte(p.getEmail()),
                        texte(p.getTelephone()),
                        texte(p.getContactUrgenceTelephone()),
                        p.getMutuelle() == null ? "-" : p.getMutuelle(),
                        p.isArchive() ? STATUT_ARCHIVE : STATUT_ACTIF
                });
            }

            lblPagination.setText("Page " + (currentPage + 1) + " / " + totalPages
                    + " (" + pageRes.getTotalElements() + " patient(s))");
            btnPrevPage.setEnabled(currentPage > 0);
            btnNextPage.setEnabled(currentPage + 1 < totalPages);

            if (idAvant != null) {
                selectionnerLigne(idAvant);
            }
        } catch (Exception ex) {
            showError("Erreur lors du chargement des patients : " + ex.getMessage());
        } finally {
            rechargement = false;
        }
    }

    private void ajouterPatient() {
        try {
            patientService.save(lireFormulaire());
            viderFormulaire();
            currentPage = 0;
            actualiserTable();
            showSuccess("Patient ajouté avec succès.\nSon dossier médical a été créé automatiquement.");
        } catch (Exception ex) {
            showError(ex.getMessage());
        }
    }

    private void modifierPatient() {
        var id = idSelectionne();
        if (id == null) {
            showWarning("Veuillez sélectionner un patient dans le tableau.");
            return;
        }
        try {
            var saisi = lireFormulaire();
            var actuel = patientService.findById(id);
            if (actuel != null && identique(actuel, saisi)) {
                showInfo("Aucun changement détecté.\nModifie d'abord un champ du formulaire, puis clique sur Modifier.");
                return;
            }
            saisi.setIdPatient(id);
            boolean ok = patientService.update(saisi);
            actualiserTable();
            showSuccess(ok ? "Patient modifié avec succès." : "Aucune modification effectuée.");
        } catch (Exception ex) {
            showError(ex.getMessage());
        }
    }

    private static boolean identique(Patient a, Patient b) {
        return Objects.equals(norm(a.getNom()), norm(b.getNom()))
                && Objects.equals(norm(a.getPrenom()), norm(b.getPrenom()))
                && Objects.equals(a.getDateNaissance(), b.getDateNaissance())
                && Objects.equals(a.getSexe(), b.getSexe())
                && Objects.equals(norm(a.getEmail()), norm(b.getEmail()))
                && Objects.equals(norm(a.getTelephone()), norm(b.getTelephone()))
                && Objects.equals(norm(a.getCin()), norm(b.getCin()))
                && Objects.equals(norm(a.getAdresse()), norm(b.getAdresse()))
                && Objects.equals(norm(a.getProfession()), norm(b.getProfession()))
                && Objects.equals(a.getGroupeSanguin(), b.getGroupeSanguin())
                && Objects.equals(norm(a.getNumeroAssurance()), norm(b.getNumeroAssurance()))
                && Objects.equals(norm(a.getContactUrgenceNom()), norm(b.getContactUrgenceNom()))
                && Objects.equals(norm(a.getContactUrgenceTelephone()), norm(b.getContactUrgenceTelephone()));
    }

    private static String norm(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }

    private void archiverOuDesarchiverPatient() {
        var id = idSelectionne();
        if (id == null) {
            showWarning("Veuillez sélectionner un patient dans le tableau.");
            return;
        }
        int row = table.getSelectedRow();
        String nom = tableModel.getValueAt(row, 1) + " " + tableModel.getValueAt(row, 2);
        boolean dejaArchive = STATUT_ARCHIVE.equals(tableModel.getValueAt(row, 11));

        String question = dejaArchive
                ? "Voulez-vous désarchiver le patient « " + nom + " » (id=" + id + ") ?"
                : "Voulez-vous archiver le patient « " + nom + " » (id=" + id + ") ?\n"
                + "Son dossier reste consultable, mais il ne pourra plus avoir de nouveau rendez-vous.";

        boolean okConfirm = confirmDialog(
                dejaArchive ? "Confirmation de désarchivage" : "Confirmation d'archivage",
                question
        );
        if (!okConfirm) {
            return;
        }
        try {
            boolean ok = dejaArchive ? patientService.desarchiver(id) : patientService.archiver(id);
            actualiserTable();
            showSuccess(ok
                    ? (dejaArchive ? "Patient désarchivé." : "Patient archivé.")
                    : "Aucun changement : le statut du patient n'a pas été modifié.");
        } catch (Exception ex) {
            showError("Erreur : " + ex.getMessage());
        }
    }

    private void ouvrirMutuelles() {
        try {
            var mutuelleService = ApplicationContext.getInstance().getBean(MutuelleService.class);
            var fenetre = new MutuelleFrame(mutuelleService, patientService);
            fenetre.addWindowListener(new WindowAdapter() {
                @Override
                public void windowClosed(WindowEvent e) {
                    chargerFiltreMutuelles();
                    actualiserTable();
                }
            });
            fenetre.setVisible(true);
        } catch (Exception ex) {
            showError(ex.getMessage());
        }
    }

    private void ouvrirDossier() {
        var id = idSelectionne();
        if (id == null) {
            showWarning("Veuillez sélectionner un patient dans le tableau.");
            return;
        }
        try {
            var dossierService = ApplicationContext.getInstance().getBean(DossierMedicalService.class);
            new DossierMedicalFrame(dossierService, patientService, id, getRoleSelectionne()).setVisible(true);
        } catch (Exception ex) {
            showError(ex.getMessage());
        }
    }

    public static void afficher(PatientService patientService) {
        SwingUtilities.invokeLater(() -> new PatientFrame(patientService).setVisible(true));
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

    private static class RoundedLineBorder extends javax.swing.border.AbstractBorder {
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
