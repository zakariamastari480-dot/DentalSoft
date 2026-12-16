package ma.dentalPro.ui.modules.medicament.controller;

import ma.dentalPro.ui.modules.medicament.view.MedicamentFournisseurAssociationView;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.lang.reflect.Method;
import java.util.*;

public class MedicamentFournisseurAssociationController {

    private final MedicamentFournisseurAssociationView view;
    private final Object medicamentService;
    private final Object fournisseurService;
    private final Object associationService;

    private final List<Object> fournisseurs = new ArrayList<>();
    private final List<Object> medicaments = new ArrayList<>();
    private final List<AssociationItem> associations = new ArrayList<>();

    public static class AssociationItem {
        private final Object fournisseur;
        private final String fournisseurNom;
        private final Object medicament;
        private final String medicamentNom;
        private final Double prix;
        private final Integer delaiJours;

        public AssociationItem(
                Object fournisseur,
                String fournisseurNom,
                Object medicament,
                String medicamentNom,
                Double prix,
                Integer delaiJours
        ) {
            this.fournisseur = fournisseur;
            this.fournisseurNom = fournisseurNom;
            this.medicament = medicament;
            this.medicamentNom = medicamentNom;
            this.prix = prix;
            this.delaiJours = delaiJours;
        }

        public Object getFournisseur() { return fournisseur; }
        public String getFournisseurNom() { return fournisseurNom; }
        public Object getMedicament() { return medicament; }
        public String getMedicamentNom() { return medicamentNom; }
        public Double getPrix() { return prix; }
        public Integer getDelaiJours() { return delaiJours; }
    }

    public MedicamentFournisseurAssociationController(
            MedicamentFournisseurAssociationView view,
            Object medicamentService,
            Object fournisseurService,
            Object associationService
    ) {
        this.view = view;
        this.medicamentService = medicamentService;
        this.fournisseurService = fournisseurService;
        this.associationService = associationService;
        initListeners();
        reloadAll();
    }

    private void initListeners() {
        view.getBtnAssocier().addActionListener(e -> handleAssocier());
        view.getBtnDissocier().addActionListener(e -> handleDissocier());
        view.getBtnRefresh().addActionListener(e -> reloadAll());
    }

    public void reloadAll() {
        loadFournisseurs();
        loadMedicaments();
        loadAssociations();
    }

    private void loadFournisseurs() {
        fournisseurs.clear();
        DefaultComboBoxModel<String> model = view.getFournisseurComboModel();
        model.removeAllElements();

        if (fournisseurService == null) {
            return;
        }
        try {
            Object res = invokeFirstMatching(fournisseurService, List.of("findAll", "getAll", "listerTous"));
            if (res instanceof Collection<?> col) {
                for (Object f : col) {
                    fournisseurs.add(f);
                    model.addElement(extractString(f, List.of("getNom", "getRaisonSociale", "getName"), f.toString()));
                }
            }
        } catch (Exception ex) {
            showError("Erreur lors du chargement des fournisseurs : " + ex.getMessage());
        }
    }

    private void loadMedicaments() {
        medicaments.clear();
        DefaultComboBoxModel<String> model = view.getMedicamentComboModel();
        model.removeAllElements();

        if (medicamentService == null) {
            return;
        }
        try {
            Object res = invokeFirstMatching(medicamentService, List.of("findAll", "getAll", "listerTous"));
            if (res instanceof Collection<?> col) {
                for (Object m : col) {
                    medicaments.add(m);
                    model.addElement(extractString(m, List.of("getNom", "getName", "getLibelle"), m.toString()));
                }
            }
        } catch (Exception ex) {
            showError("Erreur lors du chargement des medicaments : " + ex.getMessage());
        }
    }

    private void loadAssociations() {
        associations.clear();
        DefaultTableModel model = view.getTableModel();
        model.setRowCount(0);

        Object targetService = associationService != null ? associationService : medicamentService;
        if (targetService == null) {
            return;
        }

        try {
            Object res = invokeFirstMatching(
                    targetService,
                    List.of("findAllAssociations", "getAssociations", "findAllMedicamentFournisseur", "findAll")
            );
            if (res instanceof Collection<?> col) {
                for (Object item : col) {
                    Object f = extractValue(item, List.of("getFournisseur", "getSupplier"));
                    Object m = extractValue(item, List.of("getMedicament", "getMedication"));
                    String fNom = f != null
                            ? extractString(f, List.of("getNom", "getRaisonSociale", "getName"), f.toString())
                            : extractString(item, List.of("getFournisseurNom", "getNomFournisseur"), "");
                    String mNom = m != null
                            ? extractString(m, List.of("getNom", "getName", "getLibelle"), m.toString())
                            : extractString(item, List.of("getMedicamentNom", "getNomMedicament"), "");
                    Double prix = parseDoubleOrNull(extractString(item, List.of("getPrix", "getPrixFournisseur", "getTarif"), ""));
                    Integer delai = parseIntOrNull(extractString(item, List.of("getDelaiLivraison", "getDelai", "getDelaiJours"), ""));

                    if (!fNom.isEmpty() || !mNom.isEmpty()) {
                        AssociationItem assoc = new AssociationItem(f, fNom, m, mNom, prix, delai);
                        associations.add(assoc);
                        model.addRow(new Object[]{
                                fNom,
                                mNom,
                                prix != null ? prix : "",
                                delai != null ? delai : ""
                        });
                    }
                }
            }
        } catch (Exception ignored) {
        }
    }

    private void handleAssocier() {
        int fIdx = view.getCmbFournisseur().getSelectedIndex();
        int mIdx = view.getCmbMedicament().getSelectedIndex();

        if (fIdx < 0 || fIdx >= fournisseurs.size()) {
            showError("Veuillez selectionner un fournisseur.");
            return;
        }
        if (mIdx < 0 || mIdx >= medicaments.size()) {
            showError("Veuillez selectionner un medicament.");
            return;
        }

        String prixStr = view.getTxtPrixFournisseur().getText().trim();
        Double prix = parseDoubleOrNull(prixStr);
        if (!prixStr.isEmpty() && prix == null) {
            showError("Le prix fournisseur est invalide.");
            return;
        }

        String delaiStr = view.getTxtDelaiLivraison().getText().trim();
        Integer delai = parseIntOrNull(delaiStr);
        if (!delaiStr.isEmpty() && (delai == null || delai < 0)) {
            showError("Le delai de livraison doit etre un entier positif.");
            return;
        }

        Object f = fournisseurs.get(fIdx);
        Object m = medicaments.get(mIdx);
        String fNom = extractString(f, List.of("getNom", "getRaisonSociale", "getName"), f.toString());
        String mNom = extractString(m, List.of("getNom", "getName", "getLibelle"), m.toString());

        boolean exists = associations.stream().anyMatch(a ->
                Objects.equals(extractId(a.getFournisseur()), extractId(f))
                        && Objects.equals(extractId(a.getMedicament()), extractId(m))
                        && a.getFournisseurNom().equals(fNom)
                        && a.getMedicamentNom().equals(mNom)
        );
        if (exists) {
            showError("Ce medicament est deja associe a ce fournisseur.");
            return;
        }

        try {
            Map<String, Object> payload = new LinkedHashMap<>();
            payload.put("fournisseur", f);
            payload.put("fournisseurId", extractId(f));
            payload.put("medicament", m);
            payload.put("medicamentId", extractId(m));
            payload.put("prix", prix);
            payload.put("delaiLivraison", delai);

            Object targetService = associationService != null ? associationService : medicamentService;
            if (targetService != null) {
                invokeWithPayload(
                        targetService,
                        List.of("associerMedicament", "associer", "ajouterAssociation", "createAssociation", "save"),
                        payload
                );
            }

            AssociationItem item = new AssociationItem(f, fNom, m, mNom, prix, delai);
            associations.add(item);
            view.getTableModel().addRow(new Object[]{
                    fNom,
                    mNom,
                    prix != null ? prix : "",
                    delai != null ? delai : ""
            });
            view.clearInputs();
            showInfo("Association enregistree avec succes.");
        } catch (Exception ex) {
            showError("Impossible d'enregistrer l'association : " + ex.getMessage());
        }
    }

    private void handleDissocier() {
        int row = view.getTable().getSelectedRow();
        if (row < 0 || row >= associations.size()) {
            showError("Veuillez selectionner une association a supprimer.");
            return;
        }

        int confirm = JOptionPane.showConfirmDialog(
                view,
                "Voulez-vous vraiment supprimer cette association ?",
                "Confirmation",
                JOptionPane.YES_NO_OPTION
        );
        if (confirm != JOptionPane.YES_OPTION) {
            return;
        }

        AssociationItem item = associations.get(row);
        try {
            Object targetService = associationService != null ? associationService : medicamentService;
            if (targetService != null) {
                Map<String, Object> payload = new LinkedHashMap<>();
                payload.put("fournisseurId", extractId(item.getFournisseur()));
                payload.put("medicamentId", extractId(item.getMedicament()));
                invokeWithPayload(
                        targetService,
                        List.of("dissocierMedicament", "dissocier", "supprimerAssociation", "deleteAssociation"),
                        payload
                );
            }
        } catch (Exception ignored) {
        }

        associations.remove(row);
        view.getTableModel().removeRow(row);
        showInfo("Association supprimee.");
    }

    private Object extractId(Object item) {
        return extractValue(item, List.of("getId", "getFournisseurId", "getMedicamentId"));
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
        throw new NoSuchMethodException("Methode introuvable.");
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
        throw new NoSuchMethodException("Methode d'association introuvable.");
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

    private Integer parseIntOrNull(String val) {
        if (val == null || val.isBlank()) {
            return null;
        }
        try {
            return Integer.parseInt(val.trim());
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