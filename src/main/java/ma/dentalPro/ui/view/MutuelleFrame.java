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
import java.awt.RenderingHints;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.util.List;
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
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import javax.swing.border.AbstractBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import ma.dentalPro.domain.Mutuelle;
import ma.dentalPro.domain.Patient;
import ma.dentalPro.service.api.MutuelleService;
import ma.dentalPro.service.api.PatientService;

/**
 * Page Mutuelles : onglet 1 = gestion des mutuelles (CRUD),
 * onglet 2 = rattachement d'un patient a une mutuelle.
 */
public class MutuelleFrame extends JFrame {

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
    private static final Font FONT_TAB = new Font("Segoe UI", Font.BOLD, 13);
    private static final Font FONT_LABEL = new Font("Segoe UI", Font.BOLD, 12);
    private static final Font FONT_INPUT = new Font("Segoe UI", Font.PLAIN, 13);
    private static final Font FONT_BTN = new Font("Segoe UI", Font.BOLD, 12);
    private static final Font FONT_TABLE = new Font("Segoe UI", Font.PLAIN, 13);
    private static final Font FONT_TABLE_HEADER = new Font("Segoe UI", Font.BOLD, 12);

    private enum DialogTone {
        INFO, SUCCESS, WARNING, ERROR
    }

    private final MutuelleService mutuelleService;
    private final PatientService patientService;

    // ----- Onglet 1 : mutuelles -----
    private final JTextField txtNom = new JTextField(15);
    private final JTextField txtTaux = new JTextField(6);
    private final DefaultTableModel mutuelleModel = nonEditable(new Object[]{"ID", "Nom", "Taux de couverture (%)"});
    private final JTable mutuelleTable = new JTable(mutuelleModel);

    // ----- Onglet 2 : rattachement -----
    private final DefaultTableModel patientModel = nonEditable(new Object[]{"ID", "Nom", "Prenom", "Mutuelle"});
    private final JTable patientTable = new JTable(patientModel);
    private final JComboBox<Mutuelle> comboMutuelles = new JComboBox<>();

    public MutuelleFrame(MutuelleService mutuelleService, PatientService patientService) {
        this.mutuelleService = mutuelleService;
        this.patientService = patientService;

        setTitle("DentalPro - Gestion des Mutuelles");
        setSize(900, 610);
        setMinimumSize(new Dimension(780, 520));
        // DISPOSE : on ferme seulement cette page, pas toute l'application
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout());
        getContentPane().setBackground(BG_APP);

        add(buildHeroHeader(), BorderLayout.NORTH);

        JTabbedPane onglets = new JTabbedPane();
        onglets.setFont(FONT_TAB);
        onglets.setBackground(BG_CARD);
        onglets.setForeground(TEXT_PRIMARY);
        onglets.setBorder(new EmptyBorder(12, 16, 16, 16));
        onglets.addTab("   Mutuelles & Couverture   ", construireOngletMutuelles());
        onglets.addTab("   Rattacher un patient   ", construireOngletRattachement());
        add(onglets, BorderLayout.CENTER);

        chargerMutuelles();
        chargerPatients();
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
                g2.fillOval(getWidth() - 160, -60, 230, 230);
                g2.dispose();
            }
        };
        hero.setBorder(new EmptyBorder(16, 22, 16, 22));

        RoundedPanel iconBox = new RoundedPanel(14, HEADER_GLOW, new Color(255, 255, 255, 120));
        iconBox.setPreferredSize(new Dimension(48, 48));
        iconBox.setLayout(new BorderLayout());
        JLabel icon = new JLabel("✦", JLabel.CENTER);
        icon.setFont(new Font("Segoe UI", Font.BOLD, 20));
        icon.setForeground(HEADER_DARK);
        iconBox.add(icon, BorderLayout.CENTER);

        JPanel titles = new JPanel();
        titles.setLayout(new BoxLayout(titles, BoxLayout.Y_AXIS));
        titles.setOpaque(false);

        JLabel title = new JLabel("Gestion des Mutuelles");
        title.setFont(FONT_TITLE);
        title.setForeground(Color.WHITE);

        JLabel sub = new JLabel("Organismes partenaires, taux de prise en charge et rattachement patients");
        sub.setFont(FONT_SUBTITLE);
        sub.setForeground(new Color(224, 231, 255));

        titles.add(title);
        titles.add(Box.createVerticalStrut(2));
        titles.add(sub);

        hero.add(iconBox, BorderLayout.WEST);
        hero.add(titles, BorderLayout.CENTER);
        return hero;
    }

    private static DefaultTableModel nonEditable(Object[] colonnes) {
        return new DefaultTableModel(colonnes, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
    }

    private void styleRoundedInput(JTextField field) {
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
        btn.setBorder(new EmptyBorder(8, 16, 8, 16));
        return btn;
    }

    private void styleTable(JTable table, int badgeColumn) {
        table.setFont(FONT_TABLE);
        table.setRowHeight(32);
        table.setShowGrid(false);
        table.setIntercellSpacing(new Dimension(0, 0));
        table.setSelectionBackground(BG_ACCENT_SOFT);
        table.setSelectionForeground(TEXT_PRIMARY);
        table.setFillsViewportHeight(true);

        JTableHeader header = table.getTableHeader();
        header.setFont(FONT_TABLE_HEADER);
        header.setBackground(BG_ROW_ALT);
        header.setForeground(TEXT_MUTED);
        header.setPreferredSize(new Dimension(header.getPreferredSize().width, 36));
        header.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, BORDER_CARD));

        table.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable tbl, Object value, boolean isSelected,
                                                           boolean hasFocus, int row, int column) {
                Component c = super.getTableCellRendererComponent(tbl, value, isSelected, hasFocus, row, column);
                setFont(column == 1 ? FONT_LABEL : FONT_TABLE);
                if (isSelected) {
                    c.setBackground(BG_ACCENT_SOFT);
                    c.setForeground(TEXT_PRIMARY);
                } else {
                    c.setBackground(row % 2 == 0 ? BG_CARD : BG_ROW_ALT);
                    c.setForeground(column == badgeColumn ? PRIMARY : TEXT_PRIMARY);
                }
                setBorder(new EmptyBorder(0, 12, 0, 12));
                return c;
            }
        });
    }

    private JScrollPane wrapTable(JTable table, int badgeColumn) {
        styleTable(table, badgeColumn);
        JScrollPane scroll = new JScrollPane(table);
        scroll.setBackground(BG_CARD);
        scroll.getViewport().setBackground(BG_CARD);
        scroll.setBorder(new RoundedLineBorder(BORDER_CARD, 12, 1));
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        return scroll;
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

        JButton btnConfirmer = buildDangerButton("Confirmer");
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

    // =====================================================================
    // Onglet 1 : gestion des mutuelles
    // =====================================================================
    private JPanel construireOngletMutuelles() {
        JLabel lblNom = new JLabel("Nom :");
        lblNom.setFont(FONT_LABEL);
        lblNom.setForeground(TEXT_PRIMARY);
        styleRoundedInput(txtNom);

        JLabel lblTaux = new JLabel("Taux de couverture (%) :");
        lblTaux.setFont(FONT_LABEL);
        lblTaux.setForeground(TEXT_PRIMARY);
        styleRoundedInput(txtTaux);

        JPanel champs = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 4));
        champs.setOpaque(false);
        champs.add(lblNom);
        champs.add(txtNom);
        champs.add(Box.createHorizontalStrut(8));
        champs.add(lblTaux);
        champs.add(txtTaux);

        JButton btnAjouter = buildPrimaryButton("Ajouter");
        JButton btnModifier = buildSecondaryButton("Modifier");
        JButton btnSupprimer = buildDangerButton("Supprimer");
        JButton btnActualiser = buildSecondaryButton("Actualiser");

        JPanel boutons = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        boutons.setOpaque(false);
        boutons.add(btnAjouter);
        boutons.add(btnModifier);
        boutons.add(btnSupprimer);
        boutons.add(btnActualiser);

        JPanel haut = new JPanel(new BorderLayout(0, 8));
        haut.setOpaque(false);
        haut.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, BORDER_CARD),
                new EmptyBorder(0, 0, 12, 0)
        ));
        haut.add(champs, BorderLayout.NORTH);
        haut.add(boutons, BorderLayout.SOUTH);

        mutuelleTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        mutuelleTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                remplirFormulaireDepuisSelection();
            }
        });

        btnAjouter.addActionListener(e -> ajouterMutuelle());
        btnModifier.addActionListener(e -> modifierMutuelle());
        btnSupprimer.addActionListener(e -> supprimerMutuelle());
        btnActualiser.addActionListener(e -> {
            chargerMutuelles();
            chargerPatients();
        });

        RoundedPanel card = new RoundedPanel(18, BG_CARD, BORDER_CARD);
        card.setLayout(new BorderLayout(12, 12));
        card.setBorder(new EmptyBorder(16, 16, 16, 16));
        card.add(haut, BorderLayout.NORTH);
        card.add(wrapTable(mutuelleTable, 2), BorderLayout.CENTER);

        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(BG_APP);
        panel.setBorder(new EmptyBorder(10, 4, 4, 4));
        panel.add(card, BorderLayout.CENTER);
        return panel;
    }

    private void remplirFormulaireDepuisSelection() {
        int row = mutuelleTable.getSelectedRow();
        if (row == -1) {
            return;
        }
        txtNom.setText(String.valueOf(mutuelleModel.getValueAt(row, 1)));
        txtTaux.setText(String.valueOf(mutuelleModel.getValueAt(row, 2)));
    }

    private void viderFormulaire() {
        txtNom.setText("");
        txtTaux.setText("");
    }

    /** Lit le formulaire ; retourne null (apres message) si les champs sont invalides. */
    private Mutuelle lireFormulaire() {
        String nom = txtNom.getText().trim();
        String tauxTexte = txtTaux.getText().trim().replace(',', '.');
        if (nom.isEmpty() || tauxTexte.isEmpty()) {
            showWarning("Veuillez renseigner le nom et le taux de couverture.");
            return null;
        }
        try {
            double taux = Double.parseDouble(tauxTexte);
            return Mutuelle.builder().nom(nom).tauxCouverture(taux).build();
        } catch (NumberFormatException ex) {
            showWarning("Le taux de couverture doit etre un nombre (ex : 70 ou 70.5).");
            return null;
        }
    }

    private void ajouterMutuelle() {
        Mutuelle mutuelle = lireFormulaire();
        if (mutuelle == null) {
            return;
        }
        try {
            mutuelleService.save(mutuelle);
            viderFormulaire();
            chargerMutuelles();
            showSuccess("Mutuelle ajoutee avec succes.");
        } catch (Exception ex) {
            showError("Erreur lors de l'ajout : " + ex.getMessage());
        }
    }

    private void modifierMutuelle() {
        int row = mutuelleTable.getSelectedRow();
        if (row == -1) {
            showWarning("Veuillez selectionner une mutuelle dans le tableau.");
            return;
        }
        Mutuelle mutuelle = lireFormulaire();
        if (mutuelle == null) {
            return;
        }

        String ancienNom = String.valueOf(mutuelleModel.getValueAt(row, 1));
        double ancienTaux = ((Number) mutuelleModel.getValueAt(row, 2)).doubleValue();
        if (ancienNom.equals(mutuelle.getNom()) && ancienTaux == mutuelle.getTauxCouverture()) {
            showInfo("Aucun changement detecte.\nModifie d'abord un champ, puis clique sur Modifier.");
            return;
        }

        try {
            mutuelle.setIdMutuelle(((Number) mutuelleModel.getValueAt(row, 0)).longValue());
            boolean ok = mutuelleService.update(mutuelle);
            chargerMutuelles();
            chargerPatients();
            showSuccess(ok ? "Mutuelle modifiee avec succes." : "Aucune modification effectuee.");
        } catch (Exception ex) {
            showError("Erreur lors de la modification : " + ex.getMessage());
        }
    }

    private void supprimerMutuelle() {
        int row = mutuelleTable.getSelectedRow();
        if (row == -1) {
            showWarning("Veuillez selectionner une mutuelle dans le tableau.");
            return;
        }
        Long id = ((Number) mutuelleModel.getValueAt(row, 0)).longValue();
        String nom = String.valueOf(mutuelleModel.getValueAt(row, 1));

        boolean ok = confirmDialog(
                "Confirmation de suppression",
                "Supprimer la mutuelle « " + nom + " » ?\nLes patients rattaches passeront a « sans mutuelle »."
        );
        if (!ok) {
            return;
        }
        try {
            mutuelleService.deleteById(id);
            viderFormulaire();
            chargerMutuelles();
            chargerPatients();
        } catch (Exception ex) {
            showError("Erreur lors de la suppression : " + ex.getMessage());
        }
    }

    private void chargerMutuelles() {
        try {
            mutuelleModel.setRowCount(0);
            List<Mutuelle> mutuelles = mutuelleService.getAll();
            DefaultComboBoxModel<Mutuelle> comboModel = new DefaultComboBoxModel<>();
            for (Mutuelle m : mutuelles) {
                mutuelleModel.addRow(new Object[]{m.getIdMutuelle(), m.getNom(), m.getTauxCouverture()});
                comboModel.addElement(m);
            }
            comboMutuelles.setModel(comboModel);
        } catch (Exception ex) {
            showError("Erreur lors du chargement des mutuelles : " + ex.getMessage());
        }
    }

    // =====================================================================
    // Onglet 2 : rattachement patient -> mutuelle
    // =====================================================================
    private JPanel construireOngletRattachement() {
        comboMutuelles.setFont(FONT_INPUT);
        comboMutuelles.setBackground(BG_CARD);
        comboMutuelles.setForeground(TEXT_PRIMARY);
        comboMutuelles.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                          boolean isSelected, boolean cellHasFocus) {
                super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                if (value instanceof Mutuelle m) {
                    setText(m.getNom() + " (" + m.getTauxCouverture() + " %)");
                }
                return this;
            }
        });

        JLabel lblMutuelle = new JLabel("Mutuelle :");
        lblMutuelle.setFont(FONT_LABEL);
        lblMutuelle.setForeground(TEXT_PRIMARY);

        JButton btnRattacher = buildPrimaryButton("Rattacher");
        JButton btnDetacher = buildSecondaryButton("Detacher la mutuelle");
        JButton btnActualiser = buildSecondaryButton("Actualiser");

        JPanel haut = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 4));
        haut.setOpaque(false);
        haut.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, BORDER_CARD),
                new EmptyBorder(0, 0, 12, 0)
        ));
        haut.add(lblMutuelle);
        haut.add(comboMutuelles);
        haut.add(Box.createHorizontalStrut(6));
        haut.add(btnRattacher);
        haut.add(btnDetacher);
        haut.add(btnActualiser);

        patientTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);

        btnRattacher.addActionListener(e -> rattacher());
        btnDetacher.addActionListener(e -> detacher());
        btnActualiser.addActionListener(e -> {
            chargerMutuelles();
            chargerPatients();
        });

        RoundedPanel guidePill = new RoundedPanel(12, BG_ACCENT_SOFT, new Color(199, 210, 254));
        guidePill.setBorder(new EmptyBorder(6, 14, 6, 14));
        JLabel lblGuide = new JLabel("1) Selectionnez un patient   2) Choisissez une mutuelle   3) Cliquez sur Rattacher");
        lblGuide.setFont(FONT_SUBTITLE);
        lblGuide.setForeground(PRIMARY);
        guidePill.add(lblGuide);

        JPanel southWrap = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 4));
        southWrap.setOpaque(false);
        southWrap.add(guidePill);

        RoundedPanel card = new RoundedPanel(18, BG_CARD, BORDER_CARD);
        card.setLayout(new BorderLayout(12, 12));
        card.setBorder(new EmptyBorder(16, 16, 16, 16));
        card.add(haut, BorderLayout.NORTH);
        card.add(wrapTable(patientTable, 3), BorderLayout.CENTER);
        card.add(southWrap, BorderLayout.SOUTH);

        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(BG_APP);
        panel.setBorder(new EmptyBorder(10, 4, 4, 4));
        panel.add(card, BorderLayout.CENTER);
        return panel;
    }

    private Long idPatientSelectionne() {
        int row = patientTable.getSelectedRow();
        if (row == -1) {
            showWarning("Veuillez selectionner un patient dans le tableau.");
            return null;
        }
        return ((Number) patientModel.getValueAt(row, 0)).longValue();
    }

    private void rattacher() {
        Long idPatient = idPatientSelectionne();
        if (idPatient == null) {
            return;
        }
        Mutuelle mutuelle = (Mutuelle) comboMutuelles.getSelectedItem();
        if (mutuelle == null) {
            showWarning("Aucune mutuelle disponible : creez-en une dans l'onglet Mutuelles.");
            return;
        }
        try {
            boolean ok = patientService.rattacherMutuelle(idPatient, mutuelle.getIdMutuelle());
            chargerPatients();
            showSuccess(ok ? "Patient rattache a la mutuelle " + mutuelle.getNom() + "."
                    : "Aucune modification effectuee.");
        } catch (Exception ex) {
            showError("Erreur lors du rattachement : " + ex.getMessage());
        }
    }

    private void detacher() {
        Long idPatient = idPatientSelectionne();
        if (idPatient == null) {
            return;
        }
        try {
            patientService.rattacherMutuelle(idPatient, null);
            chargerPatients();
        } catch (Exception ex) {
            showError("Erreur lors du detachement : " + ex.getMessage());
        }
    }

    private void chargerPatients() {
        try {
            patientModel.setRowCount(0);
            for (Patient p : patientService.getPatientsSortedByName()) {
                patientModel.addRow(new Object[]{
                        p.getIdPatient(),
                        p.getNom(),
                        p.getPrenom(),
                        p.getMutuelle() == null ? "-" : p.getMutuelle()
                });
            }
        } catch (Exception ex) {
            showError("Erreur lors du chargement des patients : " + ex.getMessage());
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