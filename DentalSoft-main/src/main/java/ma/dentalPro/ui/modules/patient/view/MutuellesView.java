package ma.dentalPro.ui.modules.patient.view;

import java.awt.*;
import java.util.List;
import javax.swing.*;
import ma.dentalPro.dto.patient.response.MutuelleDto;
import ma.dentalPro.ui.modules.patient.model.MutuelleTableModel;
import ma.dentalPro.ui.view.palette.Theme;
import ma.dentalPro.ui.view.palette.alert.Alert;

/** Écran de gestion du référentiel des mutuelles. */
public final class MutuellesView extends JPanel {
    public interface Actions {
        List<MutuelleDto> load();
        void add();
        void edit(MutuelleDto item);
        void delete(MutuelleDto item);
        void back();
    }
    private final Actions actions;
    private final MutuelleTableModel model = new MutuelleTableModel();
    private final JTable table = new JTable(model);
    private TablePager pager;

    public MutuellesView(Actions actions) {
        super(new BorderLayout(Theme.SPACE_MD, Theme.SPACE_MD));
        this.actions = actions; setBackground(Theme.BACKGROUND);
        setBorder(BorderFactory.createEmptyBorder(Theme.SPACE_LG, Theme.SPACE_LG,
                Theme.SPACE_LG, Theme.SPACE_LG));
        var header = new JPanel(new BorderLayout()); header.setOpaque(false);
        var title = new JLabel("Référentiel des mutuelles",
                Theme.symbol(Theme.Symbol.INSURANCE, 28, Theme.ACCENT), JLabel.LEFT);
        title.setFont(Theme.titleFont()); title.setForeground(Theme.TEXT);
        var description = new JLabel("Organismes de couverture proposés dans la fiche patient et utilisés pour la facturation.");
        description.setForeground(Theme.TEXT_MUTED);
        var headings = new JPanel(new GridLayout(0, 1)); headings.setOpaque(false);
        headings.add(title); headings.add(description); header.add(headings, BorderLayout.WEST);
        add(header, BorderLayout.NORTH);
        table.setRowHeight(38); table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.getTableHeader().setFont(Theme.font(Font.BOLD, 14));
        pager = new TablePager(table);
        add(pager, BorderLayout.CENTER);
        var tools = new JPanel(new FlowLayout(FlowLayout.LEFT, Theme.SPACE_SM, 0)); tools.setOpaque(false);
        var back = Theme.actionButton("Patients", Theme.Symbol.BACK, false);
        var add = Theme.actionButton("Nouvelle mutuelle", Theme.Symbol.ADD, true);
        var edit = Theme.actionButton("Modifier", Theme.Symbol.EDIT, false);
        var delete = Theme.actionButton("Supprimer", Theme.Symbol.DELETE, false);
        back.addActionListener(e -> actions.back()); add.addActionListener(e -> actions.add());
        edit.addActionListener(e -> { var selected = selected(); if (selected != null) actions.edit(selected); else warnNoSelection(); });
        delete.addActionListener(e -> { var selected = selected(); if (selected != null) actions.delete(selected); else warnNoSelection(); });
        tools.add(back); tools.add(add); tools.add(edit); tools.add(delete); add(tools, BorderLayout.SOUTH);
        refresh();
    }
    public void refresh() {
        var rows = new java.util.ArrayList<>(actions.load());
        rows.sort(java.util.Comparator
                .comparing((ma.dentalPro.dto.patient.response.MutuelleDto item) -> item.nom(), String.CASE_INSENSITIVE_ORDER)
                .thenComparing(item -> item.id()));
        model.setRows(rows);
        pager.apply();
    }
    private void warnNoSelection() { Alert.warning(this, "Sélectionnez d'abord une mutuelle dans la liste."); }
    private MutuelleDto selected() {
        var row = table.getSelectedRow();
        return row < 0 ? null : model.getAt(table.convertRowIndexToModel(row));
    }
}