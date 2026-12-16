package ma.dentalPro.ui.modules.patient.model;

import java.util.ArrayList;
import java.util.List;
import javax.swing.table.AbstractTableModel;
import ma.dentalPro.dto.patient.response.MutuelleDto;

/** Modèle de table du référentiel des mutuelles. */
public final class MutuelleTableModel extends AbstractTableModel {
    private final String[] columns = {"Code", "Nom", "Taux de couverture"};
    private final List<MutuelleDto> rows = new ArrayList<>();

    public void setRows(List<MutuelleDto> values) {
        rows.clear();
        if (values != null) rows.addAll(values);
        fireTableDataChanged();
    }

    public MutuelleDto getAt(int row) { return rows.get(row); }
    @Override public int getRowCount() { return rows.size(); }
    @Override public int getColumnCount() { return columns.length; }
    @Override public String getColumnName(int column) { return columns[column]; }
    @Override public Object getValueAt(int row, int column) {
        var item = rows.get(row);
        return switch (column) {
            case 0 -> item.code();
            case 1 -> item.nom();
            default -> item.tauxCouverture() == null ? ""
                    : item.tauxCouverture().stripTrailingZeros().toPlainString() + " %";
        };
    }
}
