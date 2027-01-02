package ma.dentalPro.ui.modules.patient.view;

import java.awt.*;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Locale;
import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.TableModel;
import javax.swing.table.TableRowSorter;

/** BF-36 : recherche et pagination d'un tableau. L'ordre est celui des données chargées. */
final class TablePager extends JPanel {

    private static final int PAR_PAGE = 10;

    private final JTable table;
    private final TableRowSorter<TableModel> sorter;
    private final JTextField recherche = new JTextField(20);
    private final JButton precedent = new JButton("Précédent");
    private final JButton suivant = new JButton("Suivant");
    private final JLabel info = new JLabel();
    private int page;

    TablePager(JTable table) {
        super(new BorderLayout(0, 4));
        this.table = table;
        setOpaque(false);
        table.setAutoCreateRowSorter(false);
        sorter = new TableRowSorter<>(table.getModel());
        for (int i = 0; i < table.getModel().getColumnCount(); i++) sorter.setSortable(i, false);
        table.setRowSorter(sorter);

        var barre = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        barre.setOpaque(false);
        barre.add(new JLabel("Rechercher"));
        barre.add(recherche);
        barre.add(precedent);
        barre.add(info);
        barre.add(suivant);
        add(new JScrollPane(table), BorderLayout.CENTER);
        add(barre, BorderLayout.SOUTH);

        recherche.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { filtrer(); }
            @Override public void removeUpdate(DocumentEvent e) { filtrer(); }
            @Override public void changedUpdate(DocumentEvent e) { filtrer(); }
        });
        precedent.addActionListener(e -> { page--; apply(); });
        suivant.addActionListener(e -> { page++; apply(); });
        apply();
    }

    private void filtrer() {
        page = 0;
        apply();
    }

    /** À rappeler après chaque rechargement des données. */
    void apply() {
        var model = table.getModel();
        var mot = recherche.getText().trim().toLowerCase(Locale.ROOT);
        var trouves = new ArrayList<Integer>();
        for (int ligne = 0; ligne < model.getRowCount(); ligne++) {
            for (int colonne = 0; colonne < model.getColumnCount(); colonne++) {
                var valeur = model.getValueAt(ligne, colonne);
                if (mot.isEmpty() || valeur != null
                        && valeur.toString().toLowerCase(Locale.ROOT).contains(mot)) {
                    trouves.add(ligne);
                    break;
                }
            }
        }
        int pages = Math.max(1, (trouves.size() + PAR_PAGE - 1) / PAR_PAGE);
        page = Math.max(0, Math.min(page, pages - 1));
        var visibles = new HashSet<>(trouves.subList(page * PAR_PAGE,
                Math.min(trouves.size(), (page + 1) * PAR_PAGE)));
        sorter.setRowFilter(new RowFilter<TableModel, Integer>() {
            @Override public boolean include(Entry<? extends TableModel, ? extends Integer> entry) {
                return visibles.contains(entry.getIdentifier());
            }
        });
        info.setText("Page " + (page + 1) + " / " + pages + "  (" + trouves.size() + ")");
        precedent.setEnabled(page > 0);
        suivant.setEnabled(page < pages - 1);
    }
}