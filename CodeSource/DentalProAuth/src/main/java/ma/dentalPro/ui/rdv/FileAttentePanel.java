package ma.dentalPro.ui.rdv;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Objects;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.SwingWorker;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import ma.dentalPro.domain.enums.RoleType;
import ma.dentalPro.domain.enums.StatutRDV;
import ma.dentalPro.domain.rdv.RDV;
import ma.dentalPro.dto.security.authentication.UserPrincipal;
import ma.dentalPro.service.api.rdv.RdvService;
import ma.dentalPro.ui.view.palette.Theme;

/**
 * Module M5 — Salle d'attente & Accueil du jour (BF-19, CA-19, BF-36, BNF-04).
 * Disposition à deux colonnes conforme à la conception :
 *  - Gauche : RDV du jour (patients attendus : PLANIFIE / CONFIRME) -> "Enregistrer l'arrivée ->"
 *  - Droite : Salle d'attente (patients arrivés : ARRIVE, numérotés par arrivee_at) -> "Appeler patient"
 *  - Bandeau supérieur : Consultation en cours (EN_COURS) -> "Terminer consultation"
 */
public class FileAttentePanel extends JPanel {

    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm");
    private static final Font FONT_REGULAR = new Font("Segoe UI", Font.PLAIN, 13);
    private static final Font FONT_BOLD = new Font("Segoe UI", Font.BOLD, 13);

    private final RdvService rdvService;
    private final UserPrincipal principal;
    private final Runnable onDataChanged;

    private final JTextField txtDate = new JTextField(10);
    private final JTextField txtSearch = new JTextField(16);
    private final JButton btnFilter = new JButton("Filtrer");
    private final JButton btnActualiser = new JButton("Actualiser");

    // KPI badges
    private final JLabel lblKpiAttendus = createKpiPill("Attendus : 0", new Color(232, 241, 252), Theme.PRIMARY);
    private final JLabel lblKpiAttente = createKpiPill("Salle d'attente : 0", Theme.ACCENT_SOFT, new Color(0, 122, 120));
    private final JLabel lblKpiEnCours = createKpiPill("En consultation : 0", new Color(230, 247, 238), Theme.SUCCESS);

    // Active consultation banner
    private final JPanel enCoursBanner = new JPanel(new BorderLayout(12, 0));
    private final JLabel lblEnCoursInfo = new JLabel();
    private final JButton btnTerminerEnCours = new JButton("Terminer consultation");

    // Left table: RDV du jour (Attendus)
    private final DefaultTableModel attendusModel;
    private final JTable attendusTable;
    private final JLabel lblAttendusCount = new JLabel("0 RDV");
    private final JButton btnEnregistrerArrivee = new JButton("Enregistrer l'arrivée >");
    private final JButton btnAttenduAbsent = new JButton("Absent");
    private final JButton btnAttenduAnnuler = new JButton("Annuler");

    // Right table: Salle d'attente (ARRIVE)
    private final DefaultTableModel attenteModel;
    private final JTable attenteTable;
    private final JLabel lblAttenteCount = new JLabel("0 patient(s)");
    private final JButton btnAppelerPatient = new JButton("Appeler (Démarrer consultation)");
    private final JButton btnAttenteAbsent = new JButton("Absent");

    private List<RDV> loadedAttendus = List.of();
    private List<RDV> loadedAttente = List.of();
    private List<RDV> loadedEnCours = List.of();

    public FileAttentePanel(RdvService rdvService) {
        this(rdvService, null, null);
    }

    public FileAttentePanel(RdvService rdvService, UserPrincipal principal, Runnable onDataChanged) {
        this.rdvService = Objects.requireNonNull(rdvService, "rdvService ne doit pas être nul");
        this.principal = principal;
        this.onDataChanged = onDataChanged;

        setLayout(new BorderLayout(12, 12));
        setBackground(Theme.BACKGROUND);
        setBorder(new EmptyBorder(12, 16, 12, 16));

        txtDate.setText(LocalDate.now().toString());
        styleField(txtDate);
        styleField(txtSearch);
        txtSearch.setToolTipText("Filtrer par nom du patient, ID ou motif");

        String[] attendusCols = {"RDV", "Horaire", "Patient", "Médecin", "Motif", "Statut"};
        attendusModel = readOnlyModel(attendusCols);
        attendusTable = createStyledTable(attendusModel);
        attendusTable.getColumnModel().getColumn(0).setPreferredWidth(52);
        attendusTable.getColumnModel().getColumn(1).setPreferredWidth(92);
        attendusTable.getColumnModel().getColumn(2).setPreferredWidth(155);
        attendusTable.getColumnModel().getColumn(3).setPreferredWidth(115);
        attendusTable.getColumnModel().getColumn(4).setPreferredWidth(120);
        attendusTable.getColumnModel().getColumn(5).setPreferredWidth(85);
        attendusTable.getColumnModel().getColumn(5).setCellRenderer(new StatusBadgeRenderer());

        String[] attenteCols = {"Ordre", "Patient", "Arrivé à", "Horaire RDV", "Médecin", "RDV"};
        attenteModel = readOnlyModel(attenteCols);
        attenteTable = createStyledTable(attenteModel);
        attenteTable.getColumnModel().getColumn(0).setPreferredWidth(54);
        attenteTable.getColumnModel().getColumn(1).setPreferredWidth(165);
        attenteTable.getColumnModel().getColumn(2).setPreferredWidth(76);
        attenteTable.getColumnModel().getColumn(3).setPreferredWidth(94);
        attenteTable.getColumnModel().getColumn(4).setPreferredWidth(120);
        attenteTable.getColumnModel().getColumn(5).setPreferredWidth(52);
        attenteTable.getColumnModel().getColumn(0).setCellRenderer(new OrderBadgeRenderer());

        JPanel topStack = new JPanel();
        topStack.setLayout(new BoxLayout(topStack, BoxLayout.Y_AXIS));
        topStack.setOpaque(false);
        topStack.add(buildHeaderCard());
        topStack.add(buildEnCoursBanner());

        add(topStack, BorderLayout.NORTH);
        add(buildTwoColumnBoard(), BorderLayout.CENTER);

        wireActions();
        addComponentListener(new ComponentAdapter() {
            @Override
            public void componentShown(ComponentEvent e) {
                chargerTout();
            }
        });

        chargerTout();
    }

    private JPanel buildHeaderCard() {
        JPanel card = new JPanel(new BorderLayout(10, 10));
        card.setBackground(Color.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Theme.BORDER),
                new EmptyBorder(12, 16, 12, 16)
        ));

        // Row 1: Title + Role subtitle on left, KPI pills on right
        JPanel topRow = new JPanel(new BorderLayout(12, 4));
        topRow.setOpaque(false);

        JPanel titles = new JPanel();
        titles.setLayout(new BoxLayout(titles, BoxLayout.Y_AXIS));
        titles.setOpaque(false);

        JLabel title = new JLabel("Salle d'attente & Accueil (M5)");
        title.setFont(new Font("Segoe UI", Font.BOLD, 19));
        title.setForeground(Theme.PRIMARY);

        String roleHint = (principal != null && principal.role() == RoleType.MEDECIN)
                ? "Vue Médecin : appelez les patients arrivés pour démarrer la consultation (CA-19)"
                : "Vue Secrétariat : sélectionnez les patients ayant RDV aujourd'hui pour enregistrer leur arrivée";
        JLabel sub = new JLabel(roleHint);
        sub.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        sub.setForeground(Theme.TEXT_MUTED);
        titles.add(title);
        titles.add(sub);

        JPanel kpis = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 2));
        kpis.setOpaque(false);
        kpis.add(lblKpiAttendus);
        kpis.add(lblKpiAttente);
        kpis.add(lblKpiEnCours);

        topRow.add(titles, BorderLayout.WEST);
        topRow.add(kpis, BorderLayout.EAST);

        // Row 2: Filters
        JPanel filterRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        filterRow.setOpaque(false);
        filterRow.add(createFieldLabel("Date :"));
        filterRow.add(txtDate);
        filterRow.add(createFieldLabel("Patient / Motif :"));
        filterRow.add(txtSearch);

        styleButton(btnFilter, "SECONDARY");
        styleButton(btnActualiser, "PRIMARY");
        filterRow.add(btnFilter);
        filterRow.add(btnActualiser);

        card.add(topRow, BorderLayout.NORTH);
        card.add(filterRow, BorderLayout.SOUTH);
        return card;
    }

    private JPanel buildEnCoursBanner() {
        enCoursBanner.setBackground(new Color(232, 248, 240));
        enCoursBanner.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createEmptyBorder(8, 0, 0, 0),
                BorderFactory.createCompoundBorder(
                        BorderFactory.createLineBorder(new Color(145, 214, 178)),
                        new EmptyBorder(9, 14, 9, 14)
                )
        ));
        lblEnCoursInfo.setFont(FONT_BOLD);
        lblEnCoursInfo.setForeground(new Color(18, 92, 58));

        styleButton(btnTerminerEnCours, "SUCCESS");
        enCoursBanner.add(lblEnCoursInfo, BorderLayout.CENTER);
        enCoursBanner.add(btnTerminerEnCours, BorderLayout.EAST);
        enCoursBanner.setVisible(false);
        return enCoursBanner;
    }

    private JPanel buildTwoColumnBoard() {
        JPanel board = new JPanel(new GridLayout(1, 2, 14, 0));
        board.setOpaque(false);

        // LEFT CARD: RDV du jour (Attendus)
        JPanel leftCard = buildColumnCard(
                "1. RDV du jour (Attendus)",
                "Patients prévus aujourd'hui — cliquez « Enregistrer l'arrivée » dès leur présence",
                Theme.PRIMARY,
                lblAttendusCount,
                attendusTable,
                buildLeftActions()
        );

        // RIGHT CARD: Salle d'attente (Patients arrivés)
        JPanel rightCard = buildColumnCard(
                "2. Salle d'attente (Patients arrivés)",
                "File numérotée par heure d'arrivée réelle — prête pour appel en consultation (CA-19)",
                Theme.ACCENT,
                lblAttenteCount,
                attenteTable,
                buildRightActions()
        );

        board.add(leftCard);
        board.add(rightCard);
        return board;
    }

    private JPanel buildColumnCard(
            String heading,
            String subtitle,
            Color accentColor,
            JLabel countBadge,
            JTable targetTable,
            JPanel actionBar
    ) {
        JPanel card = new JPanel(new BorderLayout(0, 8));
        card.setBackground(Color.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Theme.BORDER),
                new EmptyBorder(12, 14, 12, 14)
        ));

        JPanel head = new JPanel(new BorderLayout(8, 4));
        head.setOpaque(false);

        JPanel titleBox = new JPanel();
        titleBox.setLayout(new BoxLayout(titleBox, BoxLayout.Y_AXIS));
        titleBox.setOpaque(false);

        JLabel lblTitle = new JLabel(heading);
        lblTitle.setFont(new Font("Segoe UI", Font.BOLD, 15));
        lblTitle.setForeground(Theme.PRIMARY);

        JLabel lblSub = new JLabel(subtitle);
        lblSub.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        lblSub.setForeground(Theme.TEXT_MUTED);

        titleBox.add(lblTitle);
        titleBox.add(lblSub);

        countBadge.setFont(new Font("Segoe UI", Font.BOLD, 12));
        countBadge.setForeground(accentColor);
        countBadge.setOpaque(true);
        countBadge.setBackground(Theme.FIELD_BACKGROUND);
        countBadge.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Theme.BORDER),
                new EmptyBorder(4, 10, 4, 10)
        ));

        JPanel accentLine = new JPanel();
        accentLine.setBackground(accentColor);
        accentLine.setPreferredSize(new Dimension(10, 3));

        JPanel topWrap = new JPanel(new BorderLayout(0, 8));
        topWrap.setOpaque(false);
        head.add(titleBox, BorderLayout.CENTER);
        head.add(countBadge, BorderLayout.EAST);
        topWrap.add(head, BorderLayout.CENTER);
        topWrap.add(accentLine, BorderLayout.SOUTH);

        JScrollPane scroll = new JScrollPane(targetTable);
        scroll.setBorder(BorderFactory.createLineBorder(Theme.BORDER));
        scroll.getViewport().setBackground(Color.WHITE);

        card.add(topWrap, BorderLayout.NORTH);
        card.add(scroll, BorderLayout.CENTER);
        card.add(actionBar, BorderLayout.SOUTH);
        return card;
    }

    private JPanel buildLeftActions() {
        JPanel bar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        bar.setOpaque(false);
        styleButton(btnEnregistrerArrivee, "ACCENT");
        styleButton(btnAttenduAbsent, "SECONDARY");
        styleButton(btnAttenduAnnuler, "DANGER_SOFT");
        bar.add(btnEnregistrerArrivee);
        bar.add(btnAttenduAbsent);
        bar.add(btnAttenduAnnuler);
        return bar;
    }

    private JPanel buildRightActions() {
        JPanel bar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        bar.setOpaque(false);
        styleButton(btnAppelerPatient, "PRIMARY");
        styleButton(btnAttenteAbsent, "SECONDARY");
        bar.add(btnAppelerPatient);
        bar.add(btnAttenteAbsent);
        return bar;
    }

    private void wireActions() {
        txtDate.addActionListener(e -> chargerTout());
        txtSearch.addActionListener(e -> renderTables());
        btnFilter.addActionListener(e -> renderTables());
        btnActualiser.addActionListener(e -> chargerTout());

        btnEnregistrerArrivee.addActionListener(e -> changeSelectedStatus(attendusTable, attendusModel, 0,
                StatutRDV.ARRIVE, "Sélectionnez un patient dans « RDV du jour » pour enregistrer son arrivée."));
        btnAttenduAbsent.addActionListener(e -> changeSelectedStatus(attendusTable, attendusModel, 0,
                StatutRDV.ABSENT, "Sélectionnez un rendez-vous à marquer absent."));
        btnAttenduAnnuler.addActionListener(e -> changeSelectedStatus(attendusTable, attendusModel, 0,
                StatutRDV.ANNULE, "Sélectionnez un rendez-vous à annuler."));

        btnAppelerPatient.addActionListener(e -> changeSelectedStatus(attenteTable, attenteModel, 5,
                StatutRDV.EN_COURS, "Sélectionnez un patient dans la salle d'attente à appeler en consultation."));
        btnAttenteAbsent.addActionListener(e -> changeSelectedStatus(attenteTable, attenteModel, 5,
                StatutRDV.ABSENT, "Sélectionnez un patient dans la salle d'attente."));

        btnTerminerEnCours.addActionListener(e -> terminerConsultationEnCours());
    }

    private void setBusy(boolean busy) {
        btnActualiser.setEnabled(!busy);
        btnEnregistrerArrivee.setEnabled(!busy);
        btnAttenduAbsent.setEnabled(!busy);
        btnAttenduAnnuler.setEnabled(!busy);
        btnAppelerPatient.setEnabled(!busy);
        btnAttenteAbsent.setEnabled(!busy);
        btnTerminerEnCours.setEnabled(!busy);
    }

    public void chargerTout() {
        LocalDate date;
        try {
            date = LocalDate.parse(txtDate.getText().trim());
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Format de date invalide (attendu : yyyy-MM-dd).",
                    "Format invalide", JOptionPane.WARNING_MESSAGE);
            return;
        }
        setBusy(true);

        record BoardData(List<RDV> attendus, List<RDV> attente, List<RDV> enCours) {}

        new SwingWorker<BoardData, Void>() {
            @Override
            protected BoardData doInBackground() {
                List<RDV> attendus = rdvService.consulterRdvAttendusJour(date);
                List<RDV> attente = rdvService.consulterFileAttente(date);
                List<RDV> enCours = rdvService.consulterEnCoursJour(date);
                return new BoardData(attendus, attente, enCours);
            }

            @Override
            protected void done() {
                setBusy(false);
                try {
                    BoardData data = get();
                    loadedAttendus = data.attendus();
                    loadedAttente = data.attente();
                    loadedEnCours = data.enCours();
                    renderTables();
                } catch (Exception ex) {
                    Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
                    JOptionPane.showMessageDialog(FileAttentePanel.this,
                            cause.getMessage(), "Erreur de chargement", JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }

    private void renderTables() {
        String q = txtSearch.getText().trim().toLowerCase();

        List<RDV> filteredAttendus = loadedAttendus.stream().filter(r -> matchesQuery(r, q)).toList();
        List<RDV> filteredAttente = loadedAttente.stream().filter(r -> matchesQuery(r, q)).toList();

        attendusModel.setRowCount(0);
        for (RDV rdv : filteredAttendus) {
            attendusModel.addRow(new Object[]{
                    rdv.getIdRdv(),
                    formatSlot(rdv),
                    rdv.getPatientDisplay(),
                    rdv.getMedecinDisplay(),
                    rdv.getMotif() != null && !rdv.getMotif().isBlank() ? rdv.getMotif() : "—",
                    rdv.getStatut()
            });
        }

        attenteModel.setRowCount(0);
        for (int i = 0; i < filteredAttente.size(); i++) {
            RDV rdv = filteredAttente.get(i);
            String arriveeStr = rdv.getArriveeAt() != null
                    ? rdv.getArriveeAt().toLocalTime().format(TIME_FMT)
                    : (rdv.getDateHeure() != null ? rdv.getDateHeure().toLocalTime().format(TIME_FMT) : "—");
            attenteModel.addRow(new Object[]{
                    "#" + (i + 1),
                    rdv.getPatientDisplay(),
                    arriveeStr,
                    formatSlot(rdv),
                    rdv.getMedecinDisplay(),
                    rdv.getIdRdv()
            });
        }

        lblAttendusCount.setText(filteredAttendus.size() + " RDV");
        lblAttenteCount.setText(filteredAttente.size() + " en attente");

        lblKpiAttendus.setText("Attendus : " + loadedAttendus.size());
        lblKpiAttente.setText("Salle d'attente : " + loadedAttente.size());
        lblKpiEnCours.setText("En consultation : " + loadedEnCours.size());

        if (!loadedEnCours.isEmpty()) {
            RDV active = loadedEnCours.getFirst();
            lblEnCoursInfo.setText("Consultation en cours : " + active.getPatientDisplay()
                    + "   •   RDV #" + active.getIdRdv() + " (" + formatSlot(active) + ")"
                    + "   •   " + active.getMedecinDisplay()
                    + (loadedEnCours.size() > 1 ? "   (+" + (loadedEnCours.size() - 1) + " autre)" : ""));
            enCoursBanner.setVisible(true);
        } else {
            enCoursBanner.setVisible(false);
        }
        revalidate();
        repaint();
    }

    private boolean matchesQuery(RDV rdv, String q) {
        if (q.isEmpty()) {
            return true;
        }
        return String.valueOf(rdv.getIdPatient()).contains(q)
                || String.valueOf(rdv.getIdRdv()).contains(q)
                || (rdv.getPatientNomComplet() != null && rdv.getPatientNomComplet().toLowerCase().contains(q))
                || (rdv.getMotif() != null && rdv.getMotif().toLowerCase().contains(q));
    }

    private String formatSlot(RDV rdv) {
        String d = rdv.getDateHeure() != null ? rdv.getDateHeure().toLocalTime().format(TIME_FMT) : "?";
        String f = rdv.getDateHeureFin() != null ? rdv.getDateHeureFin().toLocalTime().format(TIME_FMT) : "?";
        return d + " - " + f;
    }

    private void changeSelectedStatus(
            JTable sourceTable,
            DefaultTableModel model,
            int idColumnIndex,
            StatutRDV targetStatut,
            String emptyMessage
    ) {
        int row = sourceTable.getSelectedRow();
        if (row == -1) {
            JOptionPane.showMessageDialog(this, emptyMessage, "Sélection requise", JOptionPane.WARNING_MESSAGE);
            return;
        }
        Long idRdv = Long.valueOf(model.getValueAt(row, idColumnIndex).toString());
        executeStatusUpdate(idRdv, targetStatut);
    }

    private void terminerConsultationEnCours() {
        if (loadedEnCours.isEmpty()) {
            return;
        }
        Long idRdv = loadedEnCours.getFirst().getIdRdv();
        executeStatusUpdate(idRdv, StatutRDV.TERMINE);
    }

    private void executeStatusUpdate(Long idRdv, StatutRDV targetStatut) {
        setBusy(true);
        new SwingWorker<Boolean, Void>() {
            @Override
            protected Boolean doInBackground() {
                if (targetStatut == StatutRDV.ARRIVE) {
                    return rdvService.marquerArrive(idRdv);
                }
                return rdvService.changerStatut(idRdv, targetStatut);
            }

            @Override
            protected void done() {
                setBusy(false);
                try {
                    boolean ok = get();
                    if (!ok) {
                        JOptionPane.showMessageDialog(FileAttentePanel.this,
                                "Aucune mise à jour effectuée pour le RDV #" + idRdv,
                                "Information", JOptionPane.WARNING_MESSAGE);
                        return;
                    }
                    chargerTout();
                    if (onDataChanged != null) {
                        onDataChanged.run();
                    }
                } catch (Exception ex) {
                    Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
                    JOptionPane.showMessageDialog(FileAttentePanel.this,
                            cause.getMessage(), "Erreur", JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }

    private static DefaultTableModel readOnlyModel(String[] cols) {
        return new DefaultTableModel(cols, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
    }

    private static JTable createStyledTable(DefaultTableModel model) {
        JTable t = new JTable(model);
        t.setRowHeight(30);
        t.setFont(FONT_REGULAR);
        t.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        t.setSelectionBackground(new Color(224, 242, 248));
        t.setSelectionForeground(Theme.TEXT);
        t.setGridColor(new Color(233, 240, 245));
        t.getTableHeader().setFont(FONT_BOLD);
        t.getTableHeader().setBackground(Theme.ACCENT_SOFT);
        t.getTableHeader().setForeground(Theme.PRIMARY);
        t.getTableHeader().setReorderingAllowed(false);
        return t;
    }

    private static JLabel createKpiPill(String text, Color bg, Color fg) {
        JLabel pill = new JLabel(text);
        pill.setFont(new Font("Segoe UI", Font.BOLD, 12));
        pill.setForeground(fg);
        pill.setOpaque(true);
        pill.setBackground(bg);
        pill.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Theme.BORDER),
                new EmptyBorder(5, 11, 5, 11)
        ));
        return pill;
    }

    private static JLabel createFieldLabel(String text) {
        JLabel lbl = new JLabel(text);
        lbl.setFont(new Font("Segoe UI", Font.BOLD, 12));
        lbl.setForeground(Theme.TEXT_MUTED);
        return lbl;
    }

    private static void styleField(JTextField field) {
        field.setFont(FONT_REGULAR);
        field.setBackground(Theme.FIELD_BACKGROUND);
        field.setForeground(Theme.TEXT);
        field.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Theme.BORDER),
                new EmptyBorder(5, 8, 5, 8)
        ));
    }

    private static void styleButton(JButton btn, String variant) {
        btn.setFont(new Font("Segoe UI", Font.BOLD, 12));
        btn.setFocusPainted(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setOpaque(true);
        switch (variant) {
            case "PRIMARY" -> {
                btn.setBackground(Theme.PRIMARY);
                btn.setForeground(Color.WHITE);
                btn.setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createLineBorder(Theme.PRIMARY),
                        new EmptyBorder(7, 13, 7, 13)));
            }
            case "ACCENT" -> {
                btn.setBackground(Theme.ACCENT);
                btn.setForeground(Color.WHITE);
                btn.setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createLineBorder(Theme.ACCENT),
                        new EmptyBorder(7, 14, 7, 14)));
            }
            case "SUCCESS" -> {
                btn.setBackground(Theme.SUCCESS);
                btn.setForeground(Color.WHITE);
                btn.setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createLineBorder(Theme.SUCCESS),
                        new EmptyBorder(6, 12, 6, 12)));
            }
            case "DANGER_SOFT" -> {
                btn.setBackground(new Color(253, 238, 239));
                btn.setForeground(Theme.ERROR);
                btn.setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createLineBorder(new Color(240, 198, 200)),
                        new EmptyBorder(7, 11, 7, 11)));
            }
            default -> {
                btn.setBackground(Theme.ACCENT_SOFT);
                btn.setForeground(Theme.PRIMARY);
                btn.setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createLineBorder(Theme.BORDER),
                        new EmptyBorder(7, 11, 7, 11)));
            }
        }
    }

    private static final class OrderBadgeRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                       boolean hasFocus, int row, int column) {
            JLabel c = (JLabel) super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
            c.setHorizontalAlignment(SwingConstants.CENTER);
            c.setFont(new Font("Segoe UI", Font.BOLD, 13));
            if (!isSelected) {
                c.setForeground(Theme.ACCENT);
                c.setBackground(row == 0 ? new Color(224, 248, 247) : Color.WHITE);
            }
            return c;
        }
    }

    private static final class StatusBadgeRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                       boolean hasFocus, int row, int column) {
            JLabel c = (JLabel) super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
            c.setHorizontalAlignment(SwingConstants.CENTER);
            c.setFont(new Font("Segoe UI", Font.BOLD, 11));
            if (!isSelected) {
                String s = value != null ? value.toString() : "";
                if ("CONFIRME".equals(s)) {
                    c.setForeground(Theme.SUCCESS);
                    c.setBackground(new Color(235, 249, 241));
                } else {
                    c.setForeground(Theme.PRIMARY);
                    c.setBackground(new Color(236, 243, 252));
                }
            }
            return c;
        }
    }
}
