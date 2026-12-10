package ma.dentalPro.ui.rdv;

import ma.dentalPro.domain.enums.StatutRDV;
import ma.dentalPro.domain.rdv.RDV;
import ma.dentalPro.service.api.rdv.RdvService;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class AgendaMatrixView extends JPanel {

    private static final Color PRIMARY = new Color(15, 118, 110);
    private static final Color BG = new Color(248, 250, 252);
    private static final Color TEXT = new Color(30, 41, 59);
    private static final Color MUTED = new Color(100, 116, 139);

    private static final String[] COLUMNS = {
            "JOUR / HEURE", "08:00", "09:00", "10:00",
            "11:00", "12:00", "13:00", "14:00",
            "15:00", "16:00", "17:00", "18:00"
    };

    private static final String[] DAYS = {
            "Lun. 5", "Mar. 6", "Mer. 7",
            "Jeu. 8", "Ven. 9", "Sam. 10"
    };

    public record SlotItem(Long rdvId, String time, String title, String status) {}

    private final RdvService rdvService;
    private final Map<String, SlotItem> appointments = new HashMap<>();
    private JTable table;

    public AgendaMatrixView() {
        this(null);
    }

    public AgendaMatrixView(RdvService rdvService) {
        this.rdvService = rdvService;

        setLayout(new BorderLayout(0, 18));
        setBackground(BG);
        setBorder(new EmptyBorder(22, 22, 22, 22));

        loadAppointments();

        add(createHeader(), BorderLayout.NORTH);
        add(createAgendaTable(), BorderLayout.CENTER);
    }

    private void loadAppointments() {
        appointments.clear();

        appointments.put("0|1", new SlotItem(null, "08:30", "Slim Chaa...", "CONFIRMED"));
        appointments.put("0|2", new SlotItem(null, "09:00", "Hamza Za...", "CONFIRMED"));
        appointments.put("0|3", new SlotItem(null, "10:00", "Walid Gue...", "CONFIRMED"));
        appointments.put("1|1", new SlotItem(null, "09:15", "Lamia Salmi", "CANCELLED"));
        appointments.put("1|2", new SlotItem(null, "10:00", "Yasmine G...", "PENDING"));
        appointments.put("2|1", new SlotItem(null, "08:30", "Sonia Gharbi", "CANCELLED"));
        appointments.put("2|4", new SlotItem(null, "11:15", "Aicha Hajji", "CONFIRMED"));

        if (rdvService != null) {
            try {
                List<RDV> fileAttente = rdvService.consulterFileAttente(LocalDate.now());
                DateTimeFormatter fmt = DateTimeFormatter.ofPattern("HH:mm");
                int rowIndex = 0;
                for (RDV rdv : fileAttente) {
                    if (rdv.getDateHeure() != null) {
                        int colIndex = rdv.getDateHeure().getHour() - 7;
                        if (colIndex >= 1 && colIndex < COLUMNS.length && rowIndex < DAYS.length) {
                            String statusKey = mapStatutToUiKey(rdv.getStatut());
                            String label = "Patient #" + (rdv.getIdPatient() != null ? rdv.getIdPatient() : "");
                            appointments.put(
                                    rowIndex + "|" + colIndex,
                                    new SlotItem(rdv.getIdRdv(), rdv.getDateHeure().format(fmt), label, statusKey)
                            );
                            rowIndex++;
                        }
                    }
                }
            } catch (Exception ex) {
                // Keep visual items if DB is empty or unavailable
            }
        }
    }

    private String mapStatutToUiKey(StatutRDV statut) {
        if (statut == null) {
            return "CONFIRMED";
        }
        String name = statut.name();
        if (name.contains("ANNUL")) {
            return "CANCELLED";
        }
        if (name.contains("ATTENT") || name.contains("PEND")) {
            return "PENDING";
        }
        return "CONFIRMED";
    }

    private StatutRDV mapUiKeyToStatut(String uiKey) {
        if ("CANCELLED".equals(uiKey)) {
            return StatutRDV.ANNULE;
        }
        if ("PENDING".equals(uiKey)) {
            return StatutRDV.EN_ATTENTE;
        }
        return StatutRDV.CONFIRME;
    }

    private JPanel createHeader() {
        JPanel header = new JPanel(new BorderLayout(0, 15));
        header.setOpaque(false);

        JPanel topBar = new JPanel(new BorderLayout(16, 0));
        topBar.setOpaque(false);

        JPanel titlePanel = new JPanel();
        titlePanel.setLayout(new BoxLayout(titlePanel, BoxLayout.Y_AXIS));
        titlePanel.setOpaque(false);

        JLabel title = new JLabel("Agenda des rendez-vous");
        title.setFont(new Font("SansSerif", Font.BOLD, 23));
        title.setForeground(TEXT);

        JLabel subtitle = new JLabel(
                "Consultez et gérez les rendez-vous de votre cabinet dentaire"
        );
        subtitle.setFont(new Font("SansSerif", Font.PLAIN, 13));
        subtitle.setForeground(MUTED);

        titlePanel.add(title);
        titlePanel.add(Box.createVerticalStrut(5));
        titlePanel.add(subtitle);

        topBar.add(titlePanel, BorderLayout.WEST);
        topBar.add(createActionButtons(), BorderLayout.EAST);

        header.add(topBar, BorderLayout.NORTH);
        header.add(createLegend(), BorderLayout.SOUTH);

        return header;
    }

    private JPanel createActionButtons() {
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        actions.setOpaque(false);

        JButton addBtn = createActionButton("+ Ajouter RDV", PRIMARY, Color.WHITE, PRIMARY);
        addBtn.addActionListener(e -> openAppointmentDialog());

        JButton statusBtn = createActionButton("Statut", Color.WHITE, TEXT, new Color(203, 213, 225));
        statusBtn.addActionListener(e -> changeSelectedStatus());

        JButton deleteBtn = createActionButton("Supprimer", new Color(254, 242, 242),
                new Color(185, 28, 28), new Color(252, 165, 165));
        deleteBtn.addActionListener(e -> deleteSelectedAppointment());

        actions.add(addBtn);
        actions.add(statusBtn);
        actions.add(deleteBtn);

        return actions;
    }

    private JButton createActionButton(String text, Color bg, Color fg, Color border) {
        JButton btn = new JButton(text);
        btn.setFont(new Font("SansSerif", Font.BOLD, 12));
        btn.setBackground(bg);
        btn.setForeground(fg);
        btn.setFocusPainted(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(border, 1),
                new EmptyBorder(8, 14, 8, 14)
        ));
        return btn;
    }

    private void openAppointmentDialog() {
        int row = table.getSelectedRow();
        int col = table.getSelectedColumn();

        if (row < 0 || col <= 0) {
            JOptionPane.showMessageDialog(
                    this,
                    "Sélectionnez d'abord une case jour / heure dans le tableau.",
                    "Aucune case sélectionnée",
                    JOptionPane.INFORMATION_MESSAGE
            );
            return;
        }

        String key = row + "|" + col;
        SlotItem existing = appointments.get(key);

        JTextField timeField = new JTextField(
                existing != null ? existing.time() : COLUMNS[col], 10
        );
        JTextField patientField = new JTextField(
                existing != null ? existing.title() : "", 18
        );
        JComboBox<String> statusCombo = new JComboBox<>(
                new String[]{"CONFIRMED", "PENDING", "CANCELLED"}
        );
        if (existing != null) {
            statusCombo.setSelectedItem(existing.status());
        }

        JPanel form = new JPanel(new GridLayout(0, 2, 8, 8));
        form.add(new JLabel("Jour :"));
        form.add(new JLabel(DAYS[row]));
        form.add(new JLabel("Heure :"));
        form.add(timeField);
        form.add(new JLabel("Patient :"));
        form.add(patientField);
        form.add(new JLabel("Statut :"));
        form.add(statusCombo);

        int result = JOptionPane.showConfirmDialog(
                this,
                form,
                existing == null ? "Ajouter un rendez-vous" : "Modifier le rendez-vous",
                JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE
        );

        if (result == JOptionPane.OK_OPTION) {
            String title = patientField.getText().trim();
            if (title.isEmpty()) {
                JOptionPane.showMessageDialog(
                        this,
                        "Le nom du patient est obligatoire.",
                        "Champ requis",
                        JOptionPane.WARNING_MESSAGE
                );
                return;
            }
            String time = timeField.getText().trim().isEmpty() ? COLUMNS[col] : timeField.getText().trim();
            String status = (String) statusCombo.getSelectedItem();
            Long createdId = existing != null ? existing.rdvId() : null;

            if (rdvService != null && existing == null) {
                try {
                    LocalTime parsedTime;
                    try {
                        parsedTime = LocalTime.parse(time, DateTimeFormatter.ofPattern("H:mm"));
                    } catch (Exception ex) {
                        parsedTime = LocalTime.of(8 + (col - 1), 0);
                    }
                    LocalDateTime dateTime = LocalDate.now().plusDays(row).atTime(parsedTime);
                    RDV created = rdvService.planifierRdv(1L, 1L, dateTime);
                    if (created != null) {
                        createdId = created.getIdRdv();
                    }
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(
                            this,
                            "Affiché localement (Service : " + ex.getMessage() + ")",
                            "Information",
                            JOptionPane.INFORMATION_MESSAGE
                    );
                }
            }

            appointments.put(key, new SlotItem(createdId, time, title, status));
            table.repaint();
        }
    }

    private void changeSelectedStatus() {
        int row = table.getSelectedRow();
        int col = table.getSelectedColumn();

        if (row < 0 || col <= 0) {
            JOptionPane.showMessageDialog(
                    this,
                    "Sélectionnez un rendez-vous dans le tableau.",
                    "Aucune sélection",
                    JOptionPane.INFORMATION_MESSAGE
            );
            return;
        }

        String key = row + "|" + col;
        SlotItem existing = appointments.get(key);
        if (existing == null) {
            JOptionPane.showMessageDialog(
                    this,
                    "Aucun rendez-vous sur cette case.",
                    "Créneau vide",
                    JOptionPane.INFORMATION_MESSAGE
            );
            return;
        }

        String[] options = {"CONFIRMED", "PENDING", "CANCELLED"};
        String nextStatus = (String) JOptionPane.showInputDialog(
                this,
                "Choisissez le nouveau statut pour " + existing.title() + " :",
                "Changer le statut",
                JOptionPane.PLAIN_MESSAGE,
                null,
                options,
                existing.status()
        );

        if (nextStatus != null) {
            if (rdvService != null && existing.rdvId() != null) {
                try {
                    rdvService.changerStatut(existing.rdvId(), mapUiKeyToStatut(nextStatus));
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(
                            this,
                            "Erreur lors de la mise à jour : " + ex.getMessage(),
                            "Erreur",
                            JOptionPane.ERROR_MESSAGE
                    );
                    return;
                }
            }
            appointments.put(key, new SlotItem(existing.rdvId(), existing.time(), existing.title(), nextStatus));
            table.repaint();
        }
    }

    private void deleteSelectedAppointment() {
        int row = table.getSelectedRow();
        int col = table.getSelectedColumn();

        if (row < 0 || col <= 0) {
            JOptionPane.showMessageDialog(
                    this,
                    "Sélectionnez un rendez-vous à supprimer.",
                    "Aucune sélection",
                    JOptionPane.INFORMATION_MESSAGE
            );
            return;
        }

        String key = row + "|" + col;
        SlotItem existing = appointments.get(key);
        if (existing == null) {
            JOptionPane.showMessageDialog(
                    this,
                    "Aucun rendez-vous sur cette case.",
                    "Créneau vide",
                    JOptionPane.INFORMATION_MESSAGE
            );
            return;
        }

        int confirm = JOptionPane.showConfirmDialog(
                this,
                "Supprimer le rendez-vous de " + existing.title() + " (" + existing.time() + ") ?",
                "Confirmation",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE
        );

        if (confirm == JOptionPane.YES_OPTION) {
            if (rdvService != null && existing.rdvId() != null) {
                try {
                    rdvService.annulerRdv(existing.rdvId());
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(
                            this,
                            "Erreur lors de l'annulation : " + ex.getMessage(),
                            "Erreur",
                            JOptionPane.ERROR_MESSAGE
                    );
                    return;
                }
            }
            appointments.remove(key);
            table.repaint();
        }
    }

    private JPanel createLegend() {
        JPanel legend = new JPanel(new FlowLayout(FlowLayout.LEFT, 18, 5));
        legend.setOpaque(false);

        legend.add(createLegendItem("Confirmé", new Color(22, 163, 74)));
        legend.add(createLegendItem("En attente", new Color(2, 132, 199)));
        legend.add(createLegendItem("Annulé", new Color(220, 38, 38)));

        return legend;
    }

    private JPanel createLegendItem(String text, Color fg) {
        JPanel item = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        item.setOpaque(false);

        JLabel dot = new JLabel("●");
        dot.setForeground(fg);
        dot.setFont(new Font("SansSerif", Font.BOLD, 12));

        JLabel label = new JLabel(text);
        label.setForeground(MUTED);
        label.setFont(new Font("SansSerif", Font.PLAIN, 12));

        item.add(dot);
        item.add(label);

        return item;
    }

    private JScrollPane createAgendaTable() {
        DefaultTableModel model = new DefaultTableModel(COLUMNS, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        for (String day : DAYS) {
            Object[] row = new Object[COLUMNS.length];
            row[0] = day;
            model.addRow(row);
        }

        table = new JTable(model);

        table.setRowHeight(105);
        table.setShowGrid(true);
        table.setGridColor(new Color(226, 232, 240));
        table.setIntercellSpacing(new Dimension(5, 5));
        table.setBackground(Color.WHITE);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setCellSelectionEnabled(true);
        table.setFillsViewportHeight(true);
        table.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);

        table.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    openAppointmentDialog();
                }
            }
        });

        JTableHeader tableHeader = table.getTableHeader();
        tableHeader.setReorderingAllowed(false);
        tableHeader.setPreferredSize(new Dimension(0, 48));
        tableHeader.setBackground(new Color(241, 245, 249));
        tableHeader.setForeground(TEXT);
        tableHeader.setFont(new Font("SansSerif", Font.BOLD, 12));

        tableHeader.setDefaultRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(
                    JTable table, Object value,
                    boolean selected, boolean focus,
                    int row, int column) {

                JLabel label = new JLabel(value != null ? value.toString() : "", CENTER);
                label.setOpaque(true);
                label.setBackground(new Color(241, 245, 249));
                label.setForeground(column == 0 ? PRIMARY : MUTED);
                label.setFont(new Font("SansSerif", Font.BOLD, 12));
                label.setBorder(new EmptyBorder(10, 5, 10, 5));
                return label;
            }
        });

        table.getColumnModel().getColumn(0).setPreferredWidth(100);
        for (int i = 1; i < COLUMNS.length; i++) {
            table.getColumnModel().getColumn(i).setPreferredWidth(125);
        }

        table.setDefaultRenderer(Object.class, new AppointmentRenderer());

        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(BorderFactory.createLineBorder(new Color(226, 232, 240)));
        scroll.getViewport().setBackground(Color.WHITE);
        scroll.getViewport().setOpaque(true);
        scroll.getHorizontalScrollBar().setUnitIncrement(20);
        scroll.getVerticalScrollBar().setUnitIncrement(20);

        return scroll;
    }

    private class AppointmentRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(
                JTable table, Object value,
                boolean selected, boolean focus,
                int row, int column) {

            JPanel wrapper = new JPanel(new BorderLayout());
            wrapper.setOpaque(true);
            wrapper.setBackground(selected
                    ? new Color(241, 245, 249)
                    : Color.WHITE);

            if (column == 0) {
                JLabel day = new JLabel(value != null ? value.toString() : "");
                day.setFont(new Font("SansSerif", Font.BOLD, 13));
                day.setForeground(TEXT);
                day.setBorder(new EmptyBorder(10, 12, 10, 5));
                wrapper.add(day, BorderLayout.CENTER);
                return wrapper;
            }

            SlotItem item = appointments.get(row + "|" + column);
            if (item == null) {
                return wrapper;
            }

            Color bg;
            Color fg;
            Color border;
            String statusText;

            switch (item.status()) {
                case "CANCELLED" -> {
                    bg = new Color(254, 242, 242);
                    fg = new Color(185, 28, 28);
                    border = new Color(252, 165, 165);
                    statusText = "Annulé";
                }
                case "PENDING" -> {
                    bg = new Color(240, 249, 255);
                    fg = new Color(3, 105, 161);
                    border = new Color(125, 211, 252);
                    statusText = "En attente";
                }
                default -> {
                    bg = new Color(236, 253, 245);
                    fg = new Color(4, 120, 87);
                    border = new Color(110, 231, 183);
                    statusText = "Confirmé";
                }
            }

            RoundedPanel card = new RoundedPanel(bg, 14);
            card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
            card.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(border, 1),
                    new EmptyBorder(9, 9, 9, 9)
            ));

            JLabel time = new JLabel("◷  " + item.time());
            time.setFont(new Font("SansSerif", Font.BOLD, 12));
            time.setForeground(fg);
            time.setAlignmentX(Component.LEFT_ALIGNMENT);

            JLabel name = new JLabel(item.title());
            name.setFont(new Font("SansSerif", Font.BOLD, 12));
            name.setForeground(TEXT);
            name.setAlignmentX(Component.LEFT_ALIGNMENT);

            JLabel status = new JLabel(statusText);
            status.setFont(new Font("SansSerif", Font.PLAIN, 10));
            status.setForeground(fg);
            status.setAlignmentX(Component.LEFT_ALIGNMENT);

            card.add(time);
            card.add(Box.createVerticalStrut(7));
            card.add(name);
            card.add(Box.createVerticalStrut(6));
            card.add(status);

            wrapper.setBorder(new EmptyBorder(5, 5, 5, 5));
            wrapper.add(card, BorderLayout.CENTER);

            return wrapper;
        }
    }

    private static class RoundedPanel extends JPanel {
        private final Color backgroundColor;
        private final int radius;

        public RoundedPanel(Color color, int radius) {
            this.backgroundColor = color;
            this.radius = radius;
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(
                    RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON
            );
            g2.setColor(backgroundColor);
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), radius, radius);
            g2.dispose();
            super.paintComponent(g);
        }
    }
}