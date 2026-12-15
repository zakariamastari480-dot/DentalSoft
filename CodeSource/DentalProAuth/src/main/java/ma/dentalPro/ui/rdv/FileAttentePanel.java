package ma.dentalPro.ui.rdv;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Objects;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;
import ma.dentalPro.domain.enums.StatutRDV;
import ma.dentalPro.domain.rdv.RDV;
import ma.dentalPro.service.api.rdv.RdvService;

public class FileAttentePanel extends JPanel {

    private static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("HH:mm");

    private final RdvService rdvService;
    private final DefaultTableModel tableModel;
    private final JTable table;
    private final JTextField txtDate = new JTextField(12);
    private final JTextField txtIdRdvArrive = new JTextField(8);

    public FileAttentePanel(RdvService rdvService) {
        this.rdvService = Objects.requireNonNull(rdvService, "rdvService ne doit pas etre nul");
        setLayout(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        txtDate.setText(LocalDate.now().toString());

        String[] colonnes = {"Ordre", "ID RDV", "Heure", "Patient ID", "Médecin ID", "Statut"};
        tableModel = new DefaultTableModel(colonnes, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        table = new JTable(tableModel);

        add(buildTopPanel(), BorderLayout.NORTH);
        add(new JScrollPane(table), BorderLayout.CENTER);
        add(buildBottomPanel(), BorderLayout.SOUTH);

        chargerFile();
    }

    private JPanel buildTopPanel() {
        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        top.setBorder(BorderFactory.createTitledBorder("File d'attente du jour"));

        top.add(new JLabel("Date (yyyy-MM-dd):"));
        top.add(txtDate);

        JButton btnActualiser = new ButtonWrapper("Actualiser").get();
        btnActualiser.addActionListener(e -> chargerFile());
        top.add(btnActualiser);

        top.add(new JLabel(" | ID RDV arrivé:"));
        top.add(txtIdRdvArrive);

        JButton btnMarquerArrive = new JButton("Marquer Arrivé");
        btnMarquerArrive.addActionListener(e -> onMarquerArriveParId());
        top.add(btnMarquerArrive);

        return top;
    }

    private JPanel buildBottomPanel() {
        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));

        JButton btnAppeler = new JButton("Appeler (EN_COURS)");
        btnAppeler.addActionListener(e -> onChangerStatutSelection(StatutRDV.EN_COURS));

        JButton btnTerminer = new JButton("Terminer (TERMINE)");
        btnTerminer.addActionListener(e -> onChangerStatutSelection(StatutRDV.TERMINE));

        JButton btnAbsent = new JButton("Absent (ABSENT)");
        btnAbsent.addActionListener(e -> onChangerStatutSelection(StatutRDV.ABSENT));

        bottom.add(btnAppeler);
        bottom.add(btnTerminer);
        bottom.add(btnAbsent);
        return bottom;
    }

    private void chargerFile() {
        try {
            LocalDate date = LocalDate.parse(txtDate.getText().trim());
            List<RDV> liste = rdvService.consulterFileAttente(date);
            tableModel.setRowCount(0);
            int ordre = 1;
            for (RDV rdv : liste) {
                tableModel.addRow(new Object[]{
                        ordre++,
                        rdv.getIdRdv(),
                        rdv.getDateHeure().toLocalTime().format(TIME_FORMATTER),
                        rdv.getIdPatient(),
                        rdv.getIdMedecin(),
                        rdv.getStatut()
                });
            }
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Erreur", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void onMarquerArriveParId() {
        try {
            Long idRdv = Long.parseLong(txtIdRdvArrive.getText().trim());
            rdvService.marquerArrive(idRdv);
            txtIdRdvArrive.setText("");
            chargerFile();
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Erreur", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void onChangerStatutSelection(StatutRDV statut) {
        int row = table.getSelectedRow();
        if (row == -1) {
            JOptionPane.showMessageDialog(this, "Sélectionnez un patient dans la file d'attente.", "Info", JOptionPane.WARNING_MESSAGE);
            return;
        }
        try {
            Long idRdv = (Long) tableModel.getValueAt(row, 1);
            rdvService.changerStatut(idRdv, statut);
            chargerFile();
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Erreur", JOptionPane.ERROR_MESSAGE);
        }
    }

    private record ButtonWrapper(String text) {
        JButton get() {
            return new JButton(text);
        }
    }
}