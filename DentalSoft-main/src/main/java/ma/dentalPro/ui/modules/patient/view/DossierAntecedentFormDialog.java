package ma.dentalPro.ui.modules.patient.view;

import java.awt.*;
import java.util.function.Consumer;
import javax.swing.*;
import ma.dentalPro.domain.enums.NiveauRisque;
import ma.dentalPro.dto.patient.request.DossierAntecedentUpdateRequest;
import ma.dentalPro.dto.patient.response.DossierAntecedentDto;
import ma.dentalPro.ui.view.palette.Theme;
import ma.dentalPro.ui.view.palette.alert.Alert;
import ma.dentalPro.ui.view.palette.combos.CustomEnumComboBox;

/** Saisie du niveau de risque et du commentaire d'un antécédent pour un dossier (BF-13). */
public final class DossierAntecedentFormDialog extends JDialog {

    private final CustomEnumComboBox<NiveauRisque> niveau =
            new CustomEnumComboBox<>(NiveauRisque.class, "Sélectionner le niveau de risque");
    private final JTextArea commentaire = new JTextArea(7, 40);
    private final JLabel formError = new JLabel(" ");
    private final DossierAntecedentDto current;

    private DossierAntecedentFormDialog(Component owner, DossierAntecedentDto current,
                                        Consumer<DossierAntecedentUpdateRequest> action) {
        super(SwingUtilities.getWindowAncestor(owner), "Antécédent du dossier",
                ModalityType.APPLICATION_MODAL);
        this.current = current;
        niveau.setLabeler(NiveauRisque::libelle);
        niveau.setSelectedEnum(current.niveauRisque());
        commentaire.setText(current.commentairePatient() == null ? "" : current.commentairePatient());
        setMinimumSize(new Dimension(640, 520));
        setSize(720, 560);
        setLocationRelativeTo(owner);
        setLayout(new BorderLayout());
        getContentPane().setBackground(Theme.BACKGROUND);
        add(buildHeader(), BorderLayout.NORTH);
        add(buildForm(), BorderLayout.CENTER);
        add(buildFooter(action), BorderLayout.SOUTH);
    }

    public static void show(Component owner, DossierAntecedentDto item,
                            Consumer<DossierAntecedentUpdateRequest> action) {
        new DossierAntecedentFormDialog(owner, item, action).setVisible(true);
    }

    private JPanel buildHeader() {
        var header = new JPanel(new GridLayout(0, 1));
        header.setBackground(Theme.SURFACE);
        header.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.BORDER),
                BorderFactory.createEmptyBorder(16, Theme.SPACE_LG, 16, Theme.SPACE_LG)));
        var antecedent = current.antecedent();
        var title = new JLabel(antecedent.libelle(),
                Theme.symbol(Theme.Symbol.ANTECEDENT, 26, Theme.ACCENT), JLabel.LEFT);
        title.setFont(Theme.font(java.awt.Font.BOLD, 24));
        title.setForeground(Theme.TEXT);
        var subtitle = new JLabel("Type : " + antecedent.type() + "   •   Priorité du référentiel : "
                + antecedent.priorite());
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
        card.add(block("Niveau de risque pour ce dossier *", Theme.Symbol.EMERGENCY, niveau),
                BorderLayout.NORTH);

        commentaire.setFont(Theme.fieldFont());
        commentaire.setForeground(Theme.TEXT);
        commentaire.setBackground(Theme.FIELD_BACKGROUND);
        commentaire.setLineWrap(true);
        commentaire.setWrapStyleWord(true);
        commentaire.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        var scroll = new JScrollPane(commentaire);
        scroll.setBorder(BorderFactory.createLineBorder(Theme.BORDER));
        card.add(block("Commentaire du patient", Theme.Symbol.CERTIFICATE, scroll), BorderLayout.CENTER);
        page.add(card, BorderLayout.CENTER);
        formError.setForeground(Theme.ERROR);
        formError.setFont(Theme.errorFont());
        page.add(formError, BorderLayout.SOUTH);
        return page;
    }

    private JPanel buildFooter(Consumer<DossierAntecedentUpdateRequest> action) {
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
        var save = Theme.actionButton("Enregistrer", Theme.Symbol.SAVE, true);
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

    private void save(Consumer<DossierAntecedentUpdateRequest> action) {
        formError.setText(" ");
        if (niveau.getSelectedEnum() == null) {
            formError.setText("Le niveau de risque est obligatoire");
            return;
        }
        try {
            action.accept(new DossierAntecedentUpdateRequest(
                    current.id(), niveau.getSelectedEnum(), commentaire.getText().trim()));
            dispose();
        } catch (RuntimeException exception) {
            Alert.error(this, exception.getMessage());
        }
    }
}