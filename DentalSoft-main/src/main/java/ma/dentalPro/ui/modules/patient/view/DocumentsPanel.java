package ma.dentalPro.ui.modules.patient.view;

import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.File;
import java.util.List;
import javax.swing.*;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.DefaultTableModel;
import ma.dentalPro.domain.enums.TypeDocument;
import ma.dentalPro.dto.patient.request.DocumentAddRequest;
import ma.dentalPro.dto.patient.response.DocumentDto;
import ma.dentalPro.ui.modules.patient.controller.api.PatientController;
import ma.dentalPro.ui.view.palette.Theme;
import ma.dentalPro.ui.view.palette.alert.Alert;

/**
 * Onglet « Documents et radios » du dossier médical : ajout, ouverture et
 * suppression des fichiers archivés. Si le patient est archivé, l'onglet reste
 * consultable mais l'ajout et la suppression sont désactivés.
 */
public class DocumentsPanel extends JPanel {

    private static final String[] FORMATS =
            {"pdf", "png", "jpg", "jpeg", "bmp", "gif", "tif", "tiff", "dcm", "doc", "docx"};

    private final PatientController controller;
    private final long patientId;
    private final boolean readOnly;
    private final DefaultTableModel model = new DefaultTableModel(new Object[] {
            "Titre", "Type", "Fichier", "Ajouté le", "Disponible"
    }, 0) {
        @Override public boolean isCellEditable(int row, int column) { return false; }
    };
    private final JTable table = new JTable(model);
    private TablePager pager;
    private final JLabel count = new JLabel();
    private List<DocumentDto> documents = List.of();

    public DocumentsPanel(PatientController controller, long patientId, boolean readOnly) {
        super(new BorderLayout(0, Theme.SPACE_SM));
        this.controller = controller;
        this.patientId = patientId;
        this.readOnly = readOnly;
        setBackground(Theme.SURFACE);
        setBorder(BorderFactory.createEmptyBorder(
                Theme.SPACE_SM, Theme.SPACE_SM, Theme.SPACE_SM, Theme.SPACE_SM));

        table.setFont(Theme.font(Font.PLAIN, 14));
        table.setRowHeight(28);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.getTableHeader().setFont(Theme.font(Font.BOLD, 14));
        table.getColumnModel().getColumn(0).setPreferredWidth(260);
        table.getColumnModel().getColumn(2).setPreferredWidth(260);
        table.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent event) {
                if (event.getClickCount() == 2) openSelected();
            }
        });
        pager = new TablePager(table);
        add(pager, BorderLayout.CENTER);
        add(buildFooter(), BorderLayout.SOUTH);
        reload();
    }

    private JPanel buildFooter() {
        var footer = new JPanel(new FlowLayout(FlowLayout.LEFT, Theme.SPACE_SM, 0));
        footer.setOpaque(false);

        var addButton = Theme.actionButton("Ajouter un document / une radio", Theme.Symbol.ADD, true);
        var openButton = Theme.actionButton("Ouvrir", Theme.Symbol.DETAILS, false);
        var deleteButton = Theme.actionButton("Supprimer", Theme.Symbol.DELETE, false);
        addButton.addActionListener(event -> addDocument());
        openButton.addActionListener(event -> openSelected());
        deleteButton.addActionListener(event -> deleteSelected());
        if (readOnly) {
            var hint = "Patient archivé : désarchivez-le pour modifier ses documents";
            addButton.setEnabled(false); addButton.setToolTipText(hint);
            deleteButton.setEnabled(false); deleteButton.setToolTipText(hint);
        }
        footer.add(addButton);
        footer.add(openButton);
        footer.add(deleteButton);
        count.setForeground(Theme.TEXT_MUTED);
        footer.add(count);
        return footer;
    }

    private void reload() {
        try {
            var liste = new java.util.ArrayList<>(controller.getDocuments(patientId));
            // ordre déterministe : les plus récents d'abord, puis l'identifiant
            liste.sort(java.util.Comparator
                    .comparing((DocumentDto d) -> d.dateAjout(),
                            java.util.Comparator.nullsLast(java.util.Comparator.reverseOrder()))
                    .thenComparing(d -> d.id()));
            documents = liste;
        } catch (RuntimeException exception) {
            documents = List.of();
            Alert.error(this, message(exception, "Impossible de charger les documents."));
        }
        model.setRowCount(0);
        for (var document : documents) {
            model.addRow(new Object[] {
                    document.titre(), document.type().libelle(), document.nomFichier(),
                    Theme.formatDateTime(document.dateAjout()),
                    document.fichierDisponible() ? "Oui" : "Fichier manquant"
            });
        }
        pager.apply();
        count.setText(documents.isEmpty()
                ? "Aucun document dans ce dossier"
                : documents.size() + " document(s) dans ce dossier");
    }

    private DocumentDto selected() {
        var row = table.getSelectedRow();
        if (row < 0) {
            Alert.warning(this, "Sélectionnez d'abord un document dans le tableau.");
            return null;
        }
        return documents.get(table.convertRowIndexToModel(row));
    }

    private void addDocument() {
        var titleField = new JTextField(28);
        var typeBox = new JComboBox<>(TypeDocument.values());
        var fileField = new JTextField(28);
        fileField.setEditable(false);
        var browse = new JButton("Parcourir…");
        var chosen = new File[1];
        browse.addActionListener(event -> {
            var chooser = new JFileChooser();
            chooser.setDialogTitle("Choisir un fichier");
            chooser.setFileFilter(new FileNameExtensionFilter(
                    "Documents et images (" + String.join(", ", FORMATS) + ")", FORMATS));
            if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
                chosen[0] = chooser.getSelectedFile();
                fileField.setText(chosen[0].getName());
                if (titleField.getText().isBlank()) {
                    var name = chosen[0].getName();
                    var dot = name.lastIndexOf('.');
                    titleField.setText(dot > 0 ? name.substring(0, dot) : name);
                }
            }
        });

        var form = new JPanel(new GridBagLayout());
        var constraints = new GridBagConstraints();
        constraints.insets = new Insets(4, 4, 4, 4);
        constraints.anchor = GridBagConstraints.WEST;
        constraints.gridx = 0; constraints.gridy = 0; form.add(new JLabel("Titre"), constraints);
        constraints.gridx = 1; constraints.gridwidth = 2; form.add(titleField, constraints);
        constraints.gridx = 0; constraints.gridy = 1; constraints.gridwidth = 1; form.add(new JLabel("Type"), constraints);
        constraints.gridx = 1; constraints.gridwidth = 2; form.add(typeBox, constraints);
        constraints.gridx = 0; constraints.gridy = 2; constraints.gridwidth = 1; form.add(new JLabel("Fichier"), constraints);
        constraints.gridx = 1; form.add(fileField, constraints);
        constraints.gridx = 2; form.add(browse, constraints);

        while (true) {
            var answer = JOptionPane.showConfirmDialog(this, form, "Ajouter un document ou une radio",
                    JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
            if (answer != JOptionPane.OK_OPTION) return;
            if (chosen[0] == null) {
                Alert.warning(this, "Choisissez d'abord un fichier.");
                continue;
            }
            try {
                var created = controller.addDocument(new DocumentAddRequest(patientId,
                        titleField.getText(), (TypeDocument) typeBox.getSelectedItem(), chosen[0].toPath()));
                reload();
                Alert.success(this, "Document « " + created.titre() + " » ajouté au dossier.");
                return;
            } catch (RuntimeException exception) {
                Alert.error(this, message(exception, "Impossible d'ajouter ce document."));
            }
        }
    }

    private void openSelected() {
        var document = selected();
        if (document == null) return;
        try {
            var file = controller.getDocumentFile(document.id()).toFile();
            if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.OPEN)) {
                Desktop.getDesktop().open(file);
            } else {
                Alert.info(this, "Aucune application disponible pour ouvrir le fichier :\n" + file);
            }
        } catch (java.io.IOException | RuntimeException exception) {
            Alert.error(this, message(exception, "Impossible d'ouvrir ce document."));
        }
    }

    private void deleteSelected() {
        var document = selected();
        if (document == null) return;
        if (!Alert.confirm(this, "Supprimer définitivement le document « " + document.titre() + " » ?")) return;
        try {
            controller.deleteDocument(document.id());
            reload();
        } catch (RuntimeException exception) {
            Alert.error(this, message(exception, "Impossible de supprimer ce document."));
        }
    }

    private String message(Throwable error, String fallback) {
        var text = new StringBuilder();
        for (var current = error; current != null; current = current.getCause()) {
            var m = current.getMessage();
            if (m != null && !m.isBlank() && text.indexOf(m) < 0) {
                text.append(text.length() == 0 ? "" : "\n— ").append(m);
            }
        }
        return text.length() == 0 ? fallback : text.toString();
    }
}cd.