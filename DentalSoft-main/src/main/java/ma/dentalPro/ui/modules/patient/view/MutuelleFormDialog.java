package ma.dentalPro.ui.modules.patient.view;

import java.awt.*;
import java.math.BigDecimal;
import java.util.function.Consumer;
import javax.swing.*;
import ma.dentalPro.dto.patient.response.MutuelleDto;
import ma.dentalPro.ui.view.palette.Theme;
import ma.dentalPro.ui.view.palette.alert.Alert;
import ma.dentalPro.ui.view.palette.fields.CustomTextField;

/** Formulaire d'ajout et de modification d'une mutuelle. */
public final class MutuelleFormDialog extends JDialog {
    private final CustomTextField nom = textField("Ex. CNSS, CNOPS, Assurance privée");
    private final CustomTextField code = textField("Code unique, ex. CNSS");
    private final CustomTextField taux = textField("Entre 0 et 100, ex. 70");
    private final JLabel formError = new JLabel(" ");
    private final MutuelleDto current;

    private MutuelleFormDialog(Component owner, MutuelleDto current, Consumer<MutuelleDto> action) {
        super(SwingUtilities.getWindowAncestor(owner),
                current == null ? "Nouvelle mutuelle" : "Modifier la mutuelle",
                ModalityType.APPLICATION_MODAL);
        this.current = current;
        setMinimumSize(new Dimension(560, 380));
        setSize(780, 640);
        setResizable(true);
        setLocationRelativeTo(owner);
        setLayout(new BorderLayout());
        getContentPane().setBackground(Theme.BACKGROUND);
        add(buildHeader(), BorderLayout.NORTH);
        add(withScroll(buildForm()), BorderLayout.CENTER);
        add(buildFooter(action), BorderLayout.SOUTH);
        if (current != null) fill(current);
    }

    public static void show(Component owner, MutuelleDto item, Consumer<MutuelleDto> action) {
        new MutuelleFormDialog(owner, item, action).setVisible(true);
    }

    private JPanel buildHeader() {
        var header = new JPanel(new BorderLayout(Theme.SPACE_MD, 0));
        header.setBackground(Theme.SURFACE);
        header.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.BORDER),
                BorderFactory.createEmptyBorder(18, Theme.SPACE_LG, 18, Theme.SPACE_LG)));
        var titles = new JPanel(new GridLayout(0, 1));
        titles.setOpaque(false);
        var title = new JLabel(current == null ? "Ajouter une mutuelle" : "Modifier la mutuelle",
                Theme.symbol(current == null ? Theme.Symbol.ADD : Theme.Symbol.EDIT, 28, Theme.ACCENT),
                JLabel.LEFT);
        title.setFont(Theme.font(Font.BOLD, 28));
        title.setForeground(Theme.TEXT);
        var subtitle = new JLabel("Organisme de couverture et taux de prise en charge");
        subtitle.setFont(Theme.subtitleFont());
        subtitle.setForeground(Theme.TEXT_MUTED);
        titles.add(title);
        titles.add(subtitle);
        header.add(titles, BorderLayout.WEST);
        header.add(new JLabel(Theme.symbol(Theme.Symbol.INSURANCE, 54, Theme.ACCENT)), BorderLayout.EAST);
        return header;
    }

    private JPanel buildForm() {
        var page = new JPanel(new BorderLayout(0, Theme.SPACE_MD));
        page.setBackground(Theme.BACKGROUND);
        page.setBorder(BorderFactory.createEmptyBorder(
                Theme.SPACE_LG, Theme.SPACE_LG, Theme.SPACE_LG, Theme.SPACE_LG));
        var card = new JPanel(new GridLayout(0, 1, 0, Theme.SPACE_MD));
        card.setBackground(Theme.SURFACE);
        card.setBorder(Theme.cardBorder());
        card.add(fieldBlock("Nom *", Theme.Symbol.INSURANCE, nom));
        card.add(fieldBlock("Code *", Theme.Symbol.ID_CARD, code));
        card.add(fieldBlock("Taux de couverture (%) *", Theme.Symbol.FINANCE, taux));
        var holder = new JPanel(new BorderLayout());
        holder.setOpaque(false);
        holder.add(card, BorderLayout.NORTH);
        page.add(holder, BorderLayout.CENTER);
        formError.setForeground(Theme.ERROR);
        formError.setFont(Theme.errorFont());
        page.add(formError, BorderLayout.SOUTH);
        return page;
    }
    private JScrollPane withScroll(JPanel content) {
        var scroll = new JScrollPane(content,
                ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,
                ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.setBorder(null);
        scroll.getVerticalScrollBar().setUnitIncrement(20);
        scroll.getViewport().setBackground(Theme.BACKGROUND);
        return scroll;
    }
    private JPanel buildFooter(Consumer<MutuelleDto> action) {
        var footer = new JPanel(new BorderLayout());
        footer.setBackground(Theme.SURFACE);
        footer.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, Theme.BORDER),
                BorderFactory.createEmptyBorder(12, Theme.SPACE_LG, 12, Theme.SPACE_LG)));
        var hint = new JLabel("* Champs obligatoires");
        hint.setForeground(Theme.TEXT_MUTED);
        footer.add(hint, BorderLayout.WEST);
        var actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, Theme.SPACE_SM, 0));
        actions.setOpaque(false);
        var cancel = Theme.actionButton("Annuler", Theme.Symbol.CANCEL_ACTION, false);
        var save = Theme.actionButton(current == null ? "Ajouter la mutuelle" : "Enregistrer",
                current == null ? Theme.Symbol.ADD : Theme.Symbol.SAVE, true);
        cancel.addActionListener(event -> dispose());
        save.addActionListener(event -> save(action));
        actions.add(cancel);
        actions.add(save);
        footer.add(actions, BorderLayout.EAST);
        return footer;
    }

    private JPanel fieldBlock(String label, Theme.Symbol symbol, Component field) {
        var block = new JPanel(new BorderLayout(0, Theme.SPACE_XS));
        block.setOpaque(false);
        var caption = new JLabel(label, Theme.symbol(symbol, 16, Theme.PRIMARY), JLabel.LEFT);
        caption.setFont(Theme.font(Font.BOLD, 14));
        caption.setIconTextGap(Theme.SPACE_XS);
        block.add(caption, BorderLayout.NORTH);
        block.add(field, BorderLayout.CENTER);
        return block;
    }

    private void save(Consumer<MutuelleDto> action) {
        clearErrors();
        try {
            action.accept(toDto());
            dispose();
        } catch (IllegalArgumentException exception) {
            formError.setText(exception.getMessage());
            Theme.showFieldError(nom, nom.getText().isBlank());
            Theme.showFieldError(code, code.getText().isBlank());
            Theme.showFieldError(taux, taux.getText().isBlank() || exception.getMessage().contains("taux"));
        } catch (RuntimeException exception) {
            // ServiceException : code déjà utilisé, taux hors limites, etc.
            Alert.error(this, exception.getMessage());
        }
    }

    private MutuelleDto toDto() {
        if (nom.getText().isBlank() || code.getText().isBlank() || taux.getText().isBlank()) {
            throw new IllegalArgumentException("Le nom, le code et le taux sont obligatoires");
        }
        BigDecimal value;
        try {
            value = new BigDecimal(taux.getText().trim().replace(',', '.'));
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException("Le taux doit être un nombre, ex. 70 ou 82.5");
        }
        if (value.compareTo(BigDecimal.ZERO) < 0 || value.compareTo(BigDecimal.valueOf(100)) > 0) {
            throw new IllegalArgumentException("Le taux doit être compris entre 0 et 100");
        }
        return new MutuelleDto(current == null ? null : current.id(),
                nom.getText().trim(), code.getText().trim(), value);
    }

    private void fill(MutuelleDto item) {
        nom.setText(item.nom());
        code.setText(item.code());
        taux.setText(item.tauxCouverture() == null ? ""
                : item.tauxCouverture().stripTrailingZeros().toPlainString());
    }

    private void clearErrors() {
        formError.setText(" ");
        Theme.showFieldError(nom, false);
        Theme.showFieldError(code, false);
        Theme.showFieldError(taux, false);
    }

    private static CustomTextField textField(String hint) {
        var field = new CustomTextField(hint);
        Theme.style(field);
        return field;
    }
}
