package ma.dentalPro.ui.modules.patient.view;

import java.awt.*;
import java.util.List;
import javax.swing.*;
import ma.dentalPro.domain.enums.NiveauRisque;
import ma.dentalPro.dto.patient.response.AntecedentDto;
import ma.dentalPro.ui.view.palette.Theme;
import ma.dentalPro.ui.view.palette.alert.Alert;
import ma.dentalPro.ui.view.palette.combos.CustomEnumComboBox;

/** Ajout d'un antécédent du référentiel au dossier médical d'un patient. */
public final class DossierAntecedentAddDialog extends JDialog {

    /** Action exécutée quand l'utilisateur valide le formulaire. */
    @FunctionalInterface
    public interface OnAdd {
        void accept(Long idAntecedent, NiveauRisque niveauRisque, String commentairePatient);
    }

    private final JComboBox<AntecedentDto> antecedent;
    private final CustomEnumComboBox<NiveauRisque> niveau =
            new CustomEnumComboBox<>(NiveauRisque.class, "Sélectionner le niveau de risque");
    private final JTextArea commentaire = new JTextArea(6, 40);
    private final JLabel formError = new JLabel(" ");

    private DossierAntecedentAddDialog(Component owner, List<AntecedentDto> disponibles,
                                       OnAdd action) {
        super(SwingUtilities.getWindowAncestor(owner), "Ajouter un antécédent au dossier",
                ModalityType.APPLICATION_MODAL);
        antecedent = new JComboBox<>(disponibles.toArray(new AntecedentDto[0]));
        antecedent.setFont(Theme.fieldFont());
        antecedent.setRenderer(new DefaultListCellRenderer() {
            @Override public Component getListCellRendererComponent(JList<?> list, Object value,
                                                                    int index, boolean isSelected, boolean cellHasFocus) {
                super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                if (value instanceof AntecedentDto item) {
                    setText(item.libelle() + "   [" + item.type() + " • " + item.priorite() + "]");
                }
                return this;
            }
        });
        niveau.setLabeler(NiveauRisque::libelle);
        // propose par défaut le niveau correspondant à la priorité du référentiel
        antecedent.addActionListener(event -> proposerNiveau());
        proposerNiveau();

        setMinimumSize(new Dimension(640, 520));
        setSize(720, 560);
        setLocationRelativeTo(owner);
        setLayout(new BorderLayout());
        getContentPane().setBackground(Theme.BACKGROUND);
        add(buildHeader(), BorderLayout.NORTH);
        add(buildForm(), BorderLayout.CENTER);
        add(buildFooter(action), BorderLayout.SOUTH);
    }

    public static void show(Component owner, List<AntecedentDto> disponibles, OnAdd action) {
        new DossierAntecedentAddDialog(owner, disponibles, action).setVisible(true);
    }

    private void proposerNiveau() {
        var choisi = (AntecedentDto) antecedent.getSelectedItem();
        if (choisi == null || choisi.priorite() == null) return;
        niveau.setSelectedEnum(switch (choisi.priorite()) {
            case CRITIQUE -> NiveauRisque.CRITIQUE;
            case ELEVEE -> NiveauRisque.ELEVE;
            case MOYENNE -> NiveauRisque.MODERE;
            case FAIBLE -> NiveauRisque.FAIBLE;
        });
    }

    private JPanel buildHeader() {
        var header = new JPanel(new GridLayout(0, 1));
        header.setBackground(Theme.SURFACE);
        header.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.BORDER),
                BorderFactory.createEmptyBorder(16, Theme.SPACE_LG, 16, Theme.SPACE_LG)));
        var title = new JLabel("Ajouter un antécédent",
                Theme.symbol(Theme.Symbol.ANTECEDENT, 26, Theme.ACCENT), JLabel.LEFT);
        title.setFont(Theme.font(java.awt.Font.BOLD, 24));
        title.setForeground(Theme.TEXT);
        var subtitle = new JLabel("Choisissez un antécédent du référentiel, son niveau de risque "
                + "et un commentaire");
        subtitle.setFont(Theme.subtitleFont());
        subtitle.setForeground(Theme.TEXT_MUTED);
        header.add(title);
        header.add(subtitle);
        return header;
    }

    private JPanel buildForm() {
        var page = new JPanel(new BorderLayout(0, Theme.SPACE_MD));
        page.setBackground(Theme.BACKGROUND);
        page.setBorder(BorderFactory.createEmptyBorder(
                Theme.SPACE_LG, Theme.SPACE_LG, Theme.SPACE_MD, Theme.SPACE_LG));
        var card = new JPanel(new BorderLayout(0, Theme.SPACE_MD));
        card.setBackground(Theme.SURFACE);
        card.setBorder(Theme.cardBorder());

        var top = new JPanel(new GridLayout(0, 1, 0, Theme.SPACE_MD));
        top.setOpaque(false);
        top.add(block("Antécédent *", Theme.Symbol.ANTECEDENT, antecedent));
        top.add(block("Niveau de risque pour ce dossier *", Theme.Symbol.EMERGENCY, niveau));
        card.add(top, BorderLayout.NORTH);

        commentaire.setFont(Theme.fieldFont());
        commentaire.setForeground(Theme.TEXT);
        commentaire.setBackground(Theme.FIELD_BACKGROUND);
        commentaire.setLineWrap(true);
        commentaire.setWrapStyleWord(true);
        commentaire.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        var scroll = new JScrollPane(commentaire);
        scroll.setBorder(BorderFactory.createLineBorder(Theme.BORDER));
        card.add(block("Commentaire du patient", Theme.Symbol.CERTIFICATE, scroll),
                BorderLayout.CENTER);

        page.add(card, BorderLayout.CENTER);
        formError.setForeground(Theme.ERROR);
        formError.setFont(Theme.errorFont());
        page.add(formError, BorderLayout.SOUTH);
        return page;
    }

    private JPanel buildFooter(OnAdd action) {
        var footer = new JPanel(new BorderLayout());
        footer.setBackground(Theme.SURFACE);
        footer.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, Theme.BORDER),
                BorderFactory.createEmptyBorder(12, Theme.SPACE_LG, 12, Theme.SPACE_LG)));
        var hint = new JLabel("* Champ obligatoire");
        hint.setForeground(Theme.TEXT_MUTED);
        footer.add(hint, BorderLayout.WEST);
        var actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, Theme.SPACE_SM, 0));
        actions.setOpaque(false);
        var cancel = Theme.actionButton("Annuler", Theme.Symbol.CANCEL_ACTION, false);
        var save = Theme.actionButton("Ajouter", Theme.Symbol.SAVE, true);
        cancel.addActionListener(event -> dispose());
        save.addActionListener(event -> save(action));
        actions.add(cancel);
        actions.add(save);
        footer.add(actions, BorderLayout.EAST);
        return footer;
    }

    private JPanel block(String label, Theme.Symbol symbol, Component field) {
        var block = new JPanel(new BorderLayout(0, Theme.SPACE_XS));
        block.setOpaque(false);
        var caption = new JLabel(label, Theme.symbol(symbol, 16, Theme.PRIMARY), JLabel.LEFT);
        caption.setFont(Theme.font(java.awt.Font.BOLD, 14));
        caption.setIconTextGap(Theme.SPACE_XS);
        block.add(caption, BorderLayout.NORTH);
        block.add(field, BorderLayout.CENTER);
        return block;
    }

    private void save(OnAdd action) {
        formError.setText(" ");
        var choisi = (AntecedentDto) antecedent.getSelectedItem();
        if (choisi == null) {
            formError.setText("L'antécédent est obligatoire");
            return;
        }
        if (niveau.getSelectedEnum() == null) {
            formError.setText("Le niveau de risque est obligatoire");
            return;
        }
        try {
            action.accept(choisi.id(), niveau.getSelectedEnum(), commentaire.getText().trim());
            dispose();
        } catch (RuntimeException exception) {
            Alert.error(this, exception.getMessage());
        }
    }
}
