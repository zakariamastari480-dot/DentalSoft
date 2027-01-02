package ma.dentalPro.ui.modules.patient.view;

import java.awt.*;
import java.util.List;
import javax.swing.*;
import ma.dentalPro.dto.patient.response.MutuelleDto;
import ma.dentalPro.dto.patient.response.PatientDetailsDto;
import ma.dentalPro.ui.view.palette.Theme;
import ma.dentalPro.ui.view.palette.alert.Alert;

/** Onglet « Mutuelle » du dossier médical : attacher, détacher et gérer la mutuelle du patient. */
public final class MutuellePanel extends JPanel {

    public interface Actions {
        void attach(MutuelleDto item, String numeroAssurance);
        void detach();
        void create();
        void edit(MutuelleDto item);
        void delete(MutuelleDto item);
    }

    private final JComboBox<MutuelleDto> combo = new JComboBox<>();
    private final JTextField numero = new JTextField(20);

    public MutuellePanel(PatientDetailsDto patient, List<MutuelleDto> mutuelles, Actions actions) {
        super(new BorderLayout(0, Theme.SPACE_MD));
        setBackground(Theme.SURFACE);
        setBorder(BorderFactory.createEmptyBorder(
                Theme.SPACE_MD, Theme.SPACE_MD, Theme.SPACE_MD, Theme.SPACE_MD));

        var current = mutuelles.stream()
                .filter(item -> item.id().equals(patient.idMutuelle()))
                .findFirst().orElse(null);

        var summary = new JLabel(current == null
                ? "Aucune mutuelle attachée à ce patient"
                : "Mutuelle actuelle : " + current.libelle() + "   •   Code " + current.code()
                + "   •   N° d'assurance : "
                + (patient.numeroAssurance() == null || patient.numeroAssurance().isBlank()
                ? "Non renseigné" : patient.numeroAssurance()),
                Theme.symbol(Theme.Symbol.INSURANCE, 26, Theme.ACCENT), JLabel.LEFT);
        summary.setFont(Theme.font(Font.BOLD, 16));
        summary.setForeground(Theme.TEXT);
        add(summary, BorderLayout.NORTH);

        combo.setRenderer(new DefaultListCellRenderer() {
            @Override public Component getListCellRendererComponent(JList<?> list, Object value,
                                                                    int index, boolean selected, boolean focus) {
                super.getListCellRendererComponent(list, value, index, selected, focus);
                setText(value instanceof MutuelleDto item ? item.libelle() : "Choisir une mutuelle");
                return this;
            }
        });
        mutuelles.forEach(combo::addItem);
        combo.setSelectedItem(current);
        numero.setText(patient.numeroAssurance() == null ? "" : patient.numeroAssurance());

        var form = new JPanel(new GridLayout(0, 1, 0, Theme.SPACE_XS));
        form.setOpaque(false);
        form.add(new JLabel("Mutuelle"));
        form.add(combo);
        form.add(new JLabel("Numéro d'assurance"));
        form.add(numero);

        var attach = Theme.actionButton(current == null ? "Attacher" : "Changer / enregistrer",
                Theme.Symbol.SAVE, true);
        var detach = Theme.actionButton("Détacher", Theme.Symbol.CANCEL_ACTION, false);
        attach.addActionListener(e -> {
            var item = selected();
            if (item != null) actions.attach(item, numero.getText());
        });
        detach.addActionListener(e -> actions.detach());
        attach.setEnabled(!patient.archive());
        detach.setEnabled(!patient.archive() && patient.idMutuelle() != null);

        var patientActions = new JPanel(new FlowLayout(FlowLayout.LEFT, Theme.SPACE_SM, 0));
        patientActions.setOpaque(false);
        patientActions.add(attach);
        patientActions.add(detach);

        var top = new JPanel(new BorderLayout(0, Theme.SPACE_SM));
        top.setOpaque(false);
        top.add(form, BorderLayout.NORTH);
        top.add(patientActions, BorderLayout.CENTER);
        var holder = new JPanel(new BorderLayout());
        holder.setOpaque(false);
        holder.add(top, BorderLayout.NORTH);
        add(holder, BorderLayout.CENTER);

        var create = Theme.actionButton("Nouvelle mutuelle", Theme.Symbol.ADD, false);
        var edit = Theme.actionButton("Modifier la mutuelle", Theme.Symbol.EDIT, false);
        var delete = Theme.actionButton("Supprimer la mutuelle", Theme.Symbol.DELETE, false);
        create.addActionListener(e -> actions.create());
        edit.addActionListener(e -> {
            var item = selected();
            if (item != null) actions.edit(item);
        });
        delete.addActionListener(e -> {
            var item = selected();
            if (item != null) actions.delete(item);
        });
        var catalog = new JPanel(new FlowLayout(FlowLayout.LEFT, Theme.SPACE_SM, 0));
        catalog.setOpaque(false);
        catalog.add(create);
        catalog.add(edit);
        catalog.add(delete);
        add(catalog, BorderLayout.SOUTH);
    }

    private MutuelleDto selected() {
        var item = (MutuelleDto) combo.getSelectedItem();
        if (item == null) Alert.warning(this, "Choisissez d'abord une mutuelle dans la liste.");
        return item;
    }
}
