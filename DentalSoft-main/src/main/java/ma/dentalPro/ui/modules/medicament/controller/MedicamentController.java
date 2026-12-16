package ma.dentalPro.ui.modules.medicament.controller;

import ma.dentalPro.ui.modules.medicament.view.MedicamentView;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.lang.reflect.Method;
import java.util.*;

public class MedicamentController {

    private final MedicamentView view;
    private final Object medicamentService;
    private final List<Object> currentList = new ArrayList<>();

    public MedicamentController(MedicamentView view, Object medicamentService) {
        this.view = view;
        this.medicamentService = medicamentService;
        initListeners();
        loadMedicaments();
    }

    private void initListeners() {
        view.getBtnAdd().addActionListener(e -> handleAdd());
        view.getBtnUpdate().addActionListener(e -> handleUpdate());
        view.getBtnDelete().addActionListener(e -> handleDelete());
        view.getBtnClear().addActionListener(e -> view.clearForm());
        view.getBtnRefresh().addActionListener(e -> loadMedicaments());

        view.getTable().getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                int row = view.getTable().getSelectedRow();
                if (row >= 0 && row < currentList.size()) {
                    view.populateForm(currentList.get(row));
                }
            }
        });
    }

    public void loadMedicaments() {
        currentList.clear();
        DefaultTableModel model = view.getTableModel();
        model.setRowCount(0);

        if (medicamentService == null) {
            return;
        }

        try {
            Object result = invokeFirstMatching(
                    medicamentService,
                    List.of("findAll", "getAll", "listerTous", "findAllMedicaments")
            );
            if (result instanceof Collection<?> col) {
                for (Object item : col) {
                    currentList.add(item);
                    model.addRow(toTableRow(item));
                }
            }
        } catch (Exception ex) {
            showError("Erreur lors du chargement des medicaments : " + ex.getMessage());
        }
    }

    private void handleAdd() {
        String nom = view.getTxtNom().getText().trim();
        String forme = view.getTxtForme().getText().trim();
        String dosage = view.getTxtDosage().getText().trim();
        String prixStr = view.getTxtPrix().getText().trim();

        if (nom.isEmpty()) {
            showError("Veuillez saisir le nom du medicament.");
            return;
        }

        Double prix = parseDoubleOrNull(prixStr);
        if (!prixStr.isEmpty() && prix == null) {
            showError("Le prix saisi est invalide.");
            return;
        }

        try {
            Object payload = buildMedicamentPayload(null, nom, forme, dosage, prix);
            invokeWithPayload(medicamentService, List.of("create", "save", "ajouter", "add"), payload);
            showInfo("Medicament ajoute avec succes.");
            view.clearForm();
            loadMedicaments();
        } catch (Exception ex) {
            showError("Impossible d'ajouter le medicament : " + ex.getMessage());
        }
    }

    private void handleUpdate() {
        int row = view.getTable().getSelectedRow();
        if (row < 0 || row >= currentList.size()) {
            showError("Veuillez selectionner un medicament a modifier.");
            return;
        }

        Object selected = currentList.get(row);
        String nom = view.getTxtNom().getText().trim();
        String forme = view.getTxtForme().getText().trim();
        String dosage = view.getTxtDosage().getText().trim();
        String prixStr = view.getTxtPrix().getText().trim();

        if (nom.isEmpty()) {
            showError("Veuillez saisir le nom du medicament.");
            return;
        }

        Double prix = parseDoubleOrNull(prixStr);
        if (!prixStr.isEmpty() && prix == null) {
            showError("Le prix saisi est invalide.");
            return;
        }

        try {
            Object id = extractId(selected);
            Object payload = buildMedicamentPayload(id, nom, forme, dosage, prix);
            invokeWithPayload(medicamentService, List.of("update", "modifier", "saveOrUpdate"), payload);
            showInfo("Medicament mis a jour avec succes.");
            view.clearForm();
            loadMedicaments();
        } catch (Exception ex) {
            showError("Impossible de modifier le medicament : " + ex.getMessage());
        }
    }

    private void handleDelete() {
        int row = view.getTable().getSelectedRow();
        if (row < 0 || row >= currentList.size()) {
            showError("Veuillez selectionner un medicament a supprimer.");
            return;
        }

        int confirm = JOptionPane.showConfirmDialog(
                view,
                "Voulez-vous vraiment supprimer ce medicament ?",
                "Confirmation de suppression",
                JOptionPane.YES_NO_OPTION
        );
        if (confirm != JOptionPane.YES_OPTION) {
            return;
        }

        Object selected = currentList.get(row);
        try {
            Object id = extractId(selected);
            if (id != null) {
                invokeWithPayload(medicamentService, List.of("deleteById", "delete", "supprimer"), id);
            } else {
                invokeWithPayload(medicamentService, List.of("delete", "supprimer"), selected);
            }
            showInfo("Medicament supprime avec succes.");
            view.clearForm();
            loadMedicaments();
        } catch (Exception ex) {
            showError("Impossible de supprimer le medicament : " + ex.getMessage());
        }
    }

    private Object[] toTableRow(Object item) {
        Object id = extractId(item);
        String nom = extractString(item, List.of("getNom", "getName", "getLibelle", "getDesignation"), item.toString());
        String forme = extractString(item, List.of("getForme", "getFormeGalenique", "getType"), "");
        String dosage = extractString(item, List.of("getDosage", "getConcentration"), "");
        Object prix = extractValue(item, List.of("getPrix", "getPrixUnitaire", "getPrice"));
        return new Object[]{id != null ? id : "", nom, forme, dosage, prix != null ? prix : ""};
    }

    private Object buildMedicamentPayload(Object id, String nom, String forme, String dosage, Double prix) {
        Map<String, Object> map = new LinkedHashMap<>();
        if (id != null) {
            map.put("id", id);
        }
        map.put("nom", nom);
        map.put("forme", forme);
        map.put("dosage", dosage);
        map.put("prix", prix);
        return map;
    }

    private Object extractId(Object item) {
        return extractValue(item, List.of("getId", "getMedicamentId", "getIdMedicament"));
    }

    private String extractString(Object item, List<String> getters, String fallback) {
        Object val = extractValue(item, getters);
        return val != null ? val.toString() : fallback;
    }

    private Object extractValue(Object item, List<String> getters) {
        if (item == null) {
            return null;
        }
        if (item instanceof Map<?, ?> map) {
            for (String g : getters) {
                String key = g.startsWith("get") && g.length() > 3
                        ? Character.toLowerCase(g.charAt(3)) + g.substring(4)
                        : g;
                if (map.containsKey(key)) {
                    return map.get(key);
                }
            }
        }
        for (String name : getters) {
            try {
                Method m = item.getClass().getMethod(name);
                return m.invoke(item);
            } catch (Exception ignored) {
            }
        }
        return null;
    }

    private Object invokeFirstMatching(Object target, List<String> methodNames) throws Exception {
        for (String name : methodNames) {
            try {
                Method m = target.getClass().getMethod(name);
                return m.invoke(target);
            } catch (NoSuchMethodException ignored) {
            }
        }
        throw new NoSuchMethodException("Aucune methode de lecture trouvee sur le service.");
    }

    private void invokeWithPayload(Object target, List<String> methodNames, Object arg) throws Exception {
        for (String name : methodNames) {
            for (Method m : target.getClass().getMethods()) {
                if (m.getName().equals(name) && m.getParameterCount() == 1) {
                    m.invoke(target, arg);
                    return;
                }
            }
        }
        throw new NoSuchMethodException("Aucune methode correspondante trouvee : " + methodNames);
    }

    private Double parseDoubleOrNull(String val) {
        if (val == null || val.isBlank()) {
            return null;
        }
        try {
            return Double.parseDouble(val.replace(',', '.'));
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private void showInfo(String msg) {
        JOptionPane.showMessageDialog(view, msg, "Information", JOptionPane.INFORMATION_MESSAGE);
    }

    private void showError(String msg) {
        JOptionPane.showMessageDialog(view, msg, "Erreur", JOptionPane.ERROR_MESSAGE);
    }
}