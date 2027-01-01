package ma.dentalPro.ui.modules.patient.view;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;
import java.util.function.Supplier;
import javax.swing.JButton;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;
import ma.dentalPro.shared.RoleGuard;

public class StockCrudPanel<T> extends JPanel {

    private final DefaultTableModel model;
    private final JTable table;

    private final JButton addBtn = new JButton("Ajouter");
    private final JButton editBtn = new JButton("Modifier");
    private final JButton refBtn = new JButton("Actualiser");

    private final Supplier<List<T>> loadAllFn;
    private final Function<T, Object[]> rowMapperFn;
    private final Function<T, T> onAddFn;
    private final Function<T, T> onEditFn;

    private List<T> currentItems = List.of();

    public StockCrudPanel(
            String[] columns,
            Supplier<List<T>> loadAllFn,
            Function<T, Object[]> rowMapperFn,
            Function<T, T> onAddFn,
            Function<T, T> onEditFn
    ) {
        super(new BorderLayout(8, 8));
        this.loadAllFn = Objects.requireNonNull(loadAllFn, "loadAllFn ne doit pas être null");
        this.rowMapperFn = Objects.requireNonNull(rowMapperFn, "rowMapperFn ne doit pas être null");
        this.onAddFn = Objects.requireNonNull(onAddFn, "onAddFn ne doit pas être null");
        this.onEditFn = Objects.requireNonNull(onEditFn, "onEditFn ne doit pas être null");

        this.model = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int col) {
                return false;
            }
        };
        this.table = new JTable(model);
        add(new JScrollPane(table), BorderLayout.CENTER);

        addBtn.addActionListener(e -> handleAdd());
        editBtn.addActionListener(e -> handleEdit());
        refBtn.addActionListener(e -> reload());

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 6));
        actions.add(refBtn);
        actions.add(addBtn);
        actions.add(editBtn);
        add(actions, BorderLayout.SOUTH);

        reload();
    }

    private boolean canWriteCurrentRole() {
        return RoleGuard.isMedecin(RoleGuard.getCurrentRole());
    }

    public final void refreshPermissions() {
        boolean canWrite = canWriteCurrentRole();
        String role = String.valueOf(RoleGuard.getCurrentRole());
        String tooltip = canWrite
                ? null
                : "Accès refusé : réservé au médecin (rôle : " + role + ").";

        addBtn.setEnabled(canWrite);
        editBtn.setEnabled(canWrite);

        addBtn.setToolTipText(tooltip);
        editBtn.setToolTipText(tooltip);
    }

    private boolean ensureCanWrite() {
        refreshPermissions();
        if (canWriteCurrentRole()) {
            return true;
        }
        JOptionPane.showMessageDialog(
                this,
                "Action réservée au médecin (rôle actuel : " + RoleGuard.getCurrentRole() + ").",
                "Accès refusé",
                JOptionPane.WARNING_MESSAGE
        );
        return false;
    }

    public final void reload() {
        refreshPermissions();
        currentItems = loadAllFn.get();
        model.setRowCount(0);
        for (T item : currentItems) {
            model.addRow(rowMapperFn.apply(item));
        }
        table.clearSelection();
    }

    @Override
    public void addNotify() {
        super.addNotify();
        refreshPermissions();
    }

    private T getSelected() {
        int viewRow = table.getSelectedRow();
        if (viewRow < 0) {
            JOptionPane.showMessageDialog(this, "Sélectionne une ligne d'abord.");
            return null;
        }
        int row = table.convertRowIndexToModel(viewRow);
        if (row < 0 || row >= currentItems.size()) {
            JOptionPane.showMessageDialog(this, "Sélection invalide.");
            return null;
        }
        return currentItems.get(row);
    }

    private void handleAdd() {
        if (!ensureCanWrite()) return;
        try {
            T created = onAddFn.apply(null);
            if (created != null) reload();
        } catch (SecurityException ex) {
            showSecurityError(ex);
        } catch (Exception ex) {
            showActionError("Erreur ajout", ex);
        }
    }

    private void handleEdit() {
        if (!ensureCanWrite()) return;
        T selected = getSelected();
        if (selected == null) return;
        try {
            T updated = onEditFn.apply(selected);
            if (updated != null) reload();
        } catch (SecurityException ex) {
            showSecurityError(ex);
        } catch (Exception ex) {
            showActionError("Erreur modification", ex);
        }
    }

    private void showSecurityError(SecurityException ex) {
        refreshPermissions();
        JOptionPane.showMessageDialog(
                this,
                ex.getMessage() != null ? ex.getMessage() : "Accès refusé.",
                "Accès refusé",
                JOptionPane.ERROR_MESSAGE
        );
    }

    private void showActionError(String title, Exception ex) {
        ex.printStackTrace();
        JOptionPane.showMessageDialog(
                this,
                ex.getMessage() != null ? ex.getMessage() : ex.getClass().getSimpleName(),
                title,
                JOptionPane.ERROR_MESSAGE
        );
    }
}