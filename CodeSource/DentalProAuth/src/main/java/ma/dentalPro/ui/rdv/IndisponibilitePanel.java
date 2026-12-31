package ma.dentalPro.ui.rdv;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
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
import javax.swing.SwingWorker;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import ma.dentalPro.domain.enums.RoleType;
import ma.dentalPro.domain.rdv.Indisponibilite;
import ma.dentalPro.dto.security.authentication.UserPrincipal;
import ma.dentalPro.service.api.rdv.RdvService;
import ma.dentalPro.ui.view.palette.Theme;

/**
 * Module M4 — Agenda Médecin : Gestion dédiée des indisponibilités (BF-16, CA-16, BNF-04).
 * Déclaration multi-jours et horaires (09:00–19:00), blocage des doublons et signalement
 * des rendez-vous actifs à déplacer. Réservé au Médecin (lecture seule pour la Secrétaire).
 */
public class IndisponibilitePanel extends JPanel {

    private static final DateTimeFormatter DT_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final Font FONT_REGULAR = new Font("Segoe UI", Font.PLAIN, 13);
    private static final Font FONT_BOLD = new Font("Segoe UI", Font.BOLD, 13);

    private final RdvService rdvService;
    private final UserPrincipal principal;
    private final Runnable onDataChanged;
    private final boolean canEdit;

    private final JTextField txtMedecinId = new JTextField("2", 5);
    private final JTextField txtDateFiltre = new JTextField(LocalDate.now().toString(), 10);
    private final JButton btnCharger = new JButton("Charger");

    private final DefaultTableModel tableModel;
    private final JTable table;
    private final JButton btnSupprimer = new JButton("Supprimer l'indisponibilité");

    private final JTextField txtDateDebut = new JTextField(LocalDate.now().toString());
    private final JTextField txtDateFin = new JTextField(LocalDate.now().toString());
    private final JTextField txtHeureDebut = new JTextField("09:00");
    private final JTextField txtHeureFin = new JTextField("19:00");
    private final JTextField txtMotif = new JTextField();
    private final JButton btnAjouter = new JButton("Déclarer l'indisponibilité");

    public IndisponibilitePanel(RdvService rdvService, UserPrincipal principal, Runnable onDataChanged) {
        this.rdvService = Objects.requireNonNull(rdvService, "rdvService est obligatoire");
        this.principal = principal;
        this.onDataChanged = onDataChanged;
        this.canEdit = (principal == null
                || principal.role() == RoleType.MEDECIN
                || principal.role() == RoleType.ADMIN);

        if (principal != null && principal.role() == RoleType.MEDECIN && principal.id() != null) {
            txtMedecinId.setText(String.valueOf(principal.id()));
        }

        setLayout(new BorderLayout(12, 12));
        setBackground(Theme.BACKGROUND);
        setBorder(new EmptyBorder(12, 16, 12, 16));

        String[] cols = {"ID", "Médecin ID", "Début", "Fin", "Motif"};
        tableModel = new DefaultTableModel(cols, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        table = new JTable(tableModel);
        table.setRowHeight(30);
        table.setFont(FONT_REGULAR);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setSelectionBackground(new Color(224, 242, 248));
        table.setSelectionForeground(Theme.TEXT);
        table.getTableHeader().setFont(FONT_BOLD);
        table.getTableHeader().setBackground(Theme.ACCENT_SOFT);
        table.getTableHeader().setForeground(Theme.PRIMARY);

        styleFields();
        add(buildHeader(), BorderLayout.NORTH);
        add(buildBody(), BorderLayout.CENTER);

        wireActions();
        chargerIndisponibilites();
    }

    private void styleFields() {
        for (JTextField f : new JTextField[]{
                txtMedecinId, txtDateFiltre, txtDateDebut, txtDateFin, txtHeureDebut, txtHeureFin, txtMotif
        }) {
            f.setFont(FONT_REGULAR);
            f.setBackground(Theme.FIELD_BACKGROUND);
            f.setForeground(Theme.TEXT);
            f.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(Theme.BORDER),
                    new EmptyBorder(6, 9, 6, 9)
            ));
        }
    }

    private JPanel buildHeader() {
        JPanel card = new JPanel(new BorderLayout(10, 8));
        card.setBackground(Color.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Theme.BORDER),
                new EmptyBorder(12, 16, 12, 16)
        ));

        JPanel titles = new JPanel();
        titles.setLayout(new BoxLayout(titles, BoxLayout.Y_AXIS));
        titles.setOpaque(false);

        JLabel title = new JLabel("Agenda Médecin — Indisponibilités (M4)");
        title.setFont(new Font("Segoe UI", Font.BOLD, 19));
        title.setForeground(Theme.PRIMARY);

        JLabel sub = new JLabel("Blocage des plages d'absence multi-jours et horaires avec contrôle des RDV actifs (BF-16 / CA-16)");
        sub.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        sub.setForeground(Theme.TEXT_MUTED);
        titles.add(title);
        titles.add(sub);

        JPanel filterBar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 2));
        filterBar.setOpaque(false);
        filterBar.add(fieldLabel("ID Médecin :"));
        filterBar.add(txtMedecinId);
        filterBar.add(fieldLabel("Date :"));
        filterBar.add(txtDateFiltre);
        styleButton(btnCharger, true);
        filterBar.add(btnCharger);

        card.add(titles, BorderLayout.WEST);
        card.add(filterBar, BorderLayout.EAST);
        return card;
    }

    private JPanel buildBody() {
        JPanel body = new JPanel(new BorderLayout(14, 0));
        body.setOpaque(false);

        // Left: Table card
        JPanel listCard = new JPanel(new BorderLayout(0, 10));
        listCard.setBackground(Color.WHITE);
        listCard.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Theme.BORDER),
                new EmptyBorder(14, 14, 14, 14)
        ));

        JLabel listTitle = new JLabel("Périodes d'indisponibilité enregistrées");
        listTitle.setFont(new Font("Segoe UI", Font.BOLD, 15));
        listTitle.setForeground(Theme.PRIMARY);
        listCard.add(listTitle, BorderLayout.NORTH);

        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(BorderFactory.createLineBorder(Theme.BORDER));
        listCard.add(scroll, BorderLayout.CENTER);

        JPanel listBottom = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 2));
        listBottom.setOpaque(false);
        styleButton(btnSupprimer, false);
        btnSupprimer.setEnabled(canEdit);
        listBottom.add(btnSupprimer);
        listCard.add(listBottom, BorderLayout.SOUTH);

        // Right: Form card (BorderLayout + ScrollPane so header and button NEVER clip)
        JPanel formCard = new JPanel(new BorderLayout(0, 10));
        formCard.setBackground(Color.WHITE);
        formCard.setPreferredSize(new Dimension(375, 0));
        formCard.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Theme.BORDER),
                new EmptyBorder(14, 16, 14, 16)
        ));

        JPanel formTop = new JPanel();
        formTop.setLayout(new BoxLayout(formTop, BoxLayout.Y_AXIS));
        formTop.setOpaque(false);

        JLabel formTitle = new JLabel("Déclarer une indisponibilité");
        formTitle.setFont(new Font("Segoe UI", Font.BOLD, 15));
        formTitle.setForeground(Theme.PRIMARY);
        formTitle.setAlignmentX(LEFT_ALIGNMENT);
        formTop.add(formTitle);

        JPanel accentBar = new JPanel();
        accentBar.setBackground(Theme.ACCENT);
        accentBar.setMaximumSize(new Dimension(Integer.MAX_VALUE, 3));
        accentBar.setPreferredSize(new Dimension(100, 3));
        accentBar.setAlignmentX(LEFT_ALIGNMENT);
        formTop.add(javax.swing.Box.createVerticalStrut(6));
        formTop.add(accentBar);

        if (!canEdit) {
            JLabel lockNotice = new JLabel("<html><i>Lecture seule : déclaration réservée au Médecin (BF-16).</i></html>");
            lockNotice.setFont(new Font("Segoe UI", Font.PLAIN, 12));
            lockNotice.setForeground(new Color(148, 92, 18));
            lockNotice.setOpaque(true);
            lockNotice.setBackground(new Color(255, 248, 232));
            lockNotice.setBorder(new EmptyBorder(7, 9, 7, 9));
            lockNotice.setAlignmentX(LEFT_ALIGNMENT);
            formTop.add(javax.swing.Box.createVerticalStrut(8));
            formTop.add(lockNotice);
        }

        JPanel fieldsPanel = new JPanel();
        fieldsPanel.setLayout(new BoxLayout(fieldsPanel, BoxLayout.Y_AXIS));
        fieldsPanel.setBackground(Color.WHITE);

        JPanel datesPair = new JPanel(new java.awt.GridLayout(1, 2, 10, 0));
        datesPair.setOpaque(false);
        datesPair.setAlignmentX(LEFT_ALIGNMENT);
        datesPair.setMaximumSize(new Dimension(Integer.MAX_VALUE, 62));
        datesPair.add(labeledField("Date début *", txtDateDebut));
        datesPair.add(labeledField("Date fin *", txtDateFin));

        JPanel hoursPair = new JPanel(new java.awt.GridLayout(1, 2, 10, 0));
        hoursPair.setOpaque(false);
        hoursPair.setAlignmentX(LEFT_ALIGNMENT);
        hoursPair.setMaximumSize(new Dimension(Integer.MAX_VALUE, 62));
        hoursPair.add(labeledField("Heure début *", txtHeureDebut));
        hoursPair.add(labeledField("Heure fin *", txtHeureFin));

        JPanel motifGroup = labeledField("Motif (ex: Congé, Formation) *", txtMotif);
        motifGroup.setAlignmentX(LEFT_ALIGNMENT);
        motifGroup.setMaximumSize(new Dimension(Integer.MAX_VALUE, 62));

        JLabel formatHint = new JLabel("Formats : yyyy-MM-dd  •  HH:mm (dates passées bloquées)");
        formatHint.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        formatHint.setForeground(Theme.TEXT_MUTED);
        formatHint.setAlignmentX(LEFT_ALIGNMENT);

        fieldsPanel.add(datesPair);
        fieldsPanel.add(javax.swing.Box.createVerticalStrut(10));
        fieldsPanel.add(hoursPair);
        fieldsPanel.add(javax.swing.Box.createVerticalStrut(10));
        fieldsPanel.add(motifGroup);
        fieldsPanel.add(javax.swing.Box.createVerticalStrut(8));
        fieldsPanel.add(formatHint);

        JScrollPane formScroll = new JScrollPane(fieldsPanel);
        formScroll.setBorder(null);
        formScroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        formScroll.getViewport().setBackground(Color.WHITE);

        styleButton(btnAjouter, true);
        btnAjouter.setBackground(Theme.ACCENT);
        btnAjouter.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Theme.ACCENT),
                new EmptyBorder(10, 14, 10, 14)));

        txtDateDebut.setEnabled(canEdit);
        txtDateFin.setEnabled(canEdit);
        txtHeureDebut.setEnabled(canEdit);
        txtHeureFin.setEnabled(canEdit);
        txtMotif.setEnabled(canEdit);
        btnAjouter.setEnabled(canEdit);

        formCard.add(formTop, BorderLayout.NORTH);
        formCard.add(formScroll, BorderLayout.CENTER);
        formCard.add(btnAjouter, BorderLayout.SOUTH);

        body.add(listCard, BorderLayout.CENTER);
        body.add(formCard, BorderLayout.EAST);
        return body;
    }

    private JPanel labeledField(String label, JTextField field) {
        JPanel group = new JPanel(new BorderLayout(0, 4));
        group.setOpaque(false);
        group.add(fieldLabel(label), BorderLayout.NORTH);
        group.add(field, BorderLayout.CENTER);
        return group;
    }

    private void wireActions() {
        btnCharger.addActionListener(e -> chargerIndisponibilites());
        txtDateFiltre.addActionListener(e -> chargerIndisponibilites());
        btnAjouter.addActionListener(e -> declarerIndisponibilite());
        btnSupprimer.addActionListener(e -> supprimerSelection());
    }

    public void chargerIndisponibilites() {
        Long idMed = parseLong(txtMedecinId.getText(), "ID Médecin");
        LocalDate date = parseDate(txtDateFiltre.getText(), "Date de filtre");
        if (idMed == null || date == null) {
            return;
        }
        btnCharger.setEnabled(false);
        new SwingWorker<List<Indisponibilite>, Void>() {
            @Override
            protected List<Indisponibilite> doInBackground() {
                return rdvService.consulterIndisponibilites(idMed, date);
            }

            @Override
            protected void done() {
                btnCharger.setEnabled(true);
                try {
                    List<Indisponibilite> list = get();
                    tableModel.setRowCount(0);
                    for (Indisponibilite ind : list) {
                        tableModel.addRow(new Object[]{
                                ind.getIdIndispo(),
                                ind.getIdMedecin(),
                                ind.getDateDebut() != null ? ind.getDateDebut().format(DT_FMT) : "—",
                                ind.getDateFin() != null ? ind.getDateFin().format(DT_FMT) : "—",
                                ind.getMotif()
                        });
                    }
                } catch (Exception ex) {
                    Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
                    JOptionPane.showMessageDialog(IndisponibilitePanel.this,
                            cause.getMessage(), "Erreur", JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }

    private void declarerIndisponibilite() {
        Long idMed = parseLong(txtMedecinId.getText(), "ID Médecin");
        LocalDate d1 = parseDate(txtDateDebut.getText(), "Date début");
        LocalDate d2 = parseDate(txtDateFin.getText(), "Date fin");
        LocalTime t1 = parseTime(txtHeureDebut.getText(), "Heure début");
        LocalTime t2 = parseTime(txtHeureFin.getText(), "Heure fin");
        if (idMed == null || d1 == null || d2 == null || t1 == null || t2 == null) {
            return;
        }
        if (d1.isBefore(LocalDate.now())) {
            JOptionPane.showMessageDialog(this,
                    "Impossible de déclarer une indisponibilité sur une date passée.",
                    "Date passée refusée", JOptionPane.WARNING_MESSAGE);
            return;
        }
        LocalDateTime debut = LocalDateTime.of(d1, t1);
        LocalDateTime fin = LocalDateTime.of(d2, t2);
        if (!fin.isAfter(debut)) {
            JOptionPane.showMessageDialog(this,
                    "La date/heure de fin doit être strictement postérieure au début.",
                    "Période invalide", JOptionPane.WARNING_MESSAGE);
            return;
        }
        String motif = txtMotif.getText().isBlank() ? "Indisponibilité médecin" : txtMotif.getText().trim();

        btnAjouter.setEnabled(false);
        new SwingWorker<Indisponibilite, Void>() {
            @Override
            protected Indisponibilite doInBackground() {
                return rdvService.declarerIndisponibilite(idMed, debut, fin, motif);
            }

            @Override
            protected void done() {
                btnAjouter.setEnabled(canEdit);
                try {
                    Indisponibilite created = get();
                    txtMotif.setText("");
                    txtDateFiltre.setText(d1.toString());
                    chargerIndisponibilites();
                    if (onDataChanged != null) {
                        onDataChanged.run();
                    }
                    JOptionPane.showMessageDialog(IndisponibilitePanel.this,
                            "Indisponibilité #" + created.getIdIndispo() + " enregistrée avec succès.",
                            "Confirmation", JOptionPane.INFORMATION_MESSAGE);
                } catch (Exception ex) {
                    Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
                    JOptionPane.showMessageDialog(IndisponibilitePanel.this,
                            cause.getMessage(), "Déclaration refusée", JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }

    private void supprimerSelection() {
        int row = table.getSelectedRow();
        if (row == -1) {
            JOptionPane.showMessageDialog(this, "Sélectionnez une indisponibilité à supprimer.",
                    "Sélection requise", JOptionPane.WARNING_MESSAGE);
            return;
        }
        Long idIndispo = Long.valueOf(tableModel.getValueAt(row, 0).toString());
        btnSupprimer.setEnabled(false);
        new SwingWorker<Boolean, Void>() {
            @Override
            protected Boolean doInBackground() {
                return rdvService.supprimerIndisponibilite(idIndispo);
            }

            @Override
            protected void done() {
                btnSupprimer.setEnabled(canEdit);
                try {
                    get();
                    chargerIndisponibilites();
                    if (onDataChanged != null) {
                        onDataChanged.run();
                    }
                } catch (Exception ex) {
                    Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
                    JOptionPane.showMessageDialog(IndisponibilitePanel.this,
                            cause.getMessage(), "Suppression impossible", JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }

    private Long parseLong(String raw, String field) {
        try {
            return Long.parseLong(raw.trim());
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, field + " doit être un entier valide.",
                    "Format invalide", JOptionPane.WARNING_MESSAGE);
            return null;
        }
    }

    private LocalDate parseDate(String raw, String field) {
        try {
            return LocalDate.parse(raw.trim());
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, field + " doit être au format yyyy-MM-dd.",
                    "Format invalide", JOptionPane.WARNING_MESSAGE);
            return null;
        }
    }

    private LocalTime parseTime(String raw, String field) {
        try {
            return LocalTime.parse(raw.trim());
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, field + " doit être au format HH:mm.",
                    "Format invalide", JOptionPane.WARNING_MESSAGE);
            return null;
        }
    }

    private static JLabel fieldLabel(String text) {
        JLabel lbl = new JLabel(text);
        lbl.setFont(new Font("Segoe UI", Font.BOLD, 12));
        lbl.setForeground(Theme.TEXT_MUTED);
        return lbl;
    }

    private static void styleButton(JButton btn, boolean primary) {
        btn.setFont(new Font("Segoe UI", Font.BOLD, 12));
        btn.setFocusPainted(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setOpaque(true);
        if (primary) {
            btn.setBackground(Theme.PRIMARY);
            btn.setForeground(Color.WHITE);
        } else {
            btn.setBackground(Theme.ACCENT_SOFT);
            btn.setForeground(Theme.PRIMARY);
        }
        btn.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(primary ? Theme.PRIMARY : Theme.BORDER),
                new EmptyBorder(7, 12, 7, 12)
        ));
    }
}
