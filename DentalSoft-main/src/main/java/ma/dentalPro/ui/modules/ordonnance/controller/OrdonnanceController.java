package ma.dentalPro.ui.modules.ordonnance.controller;

import ma.dentalPro.ui.modules.ordonnance.view.OrdonnanceView;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.print.PrinterException;
import java.lang.reflect.Method;
import java.time.LocalDate;
import java.util.*;

public class OrdonnanceController {

    private final OrdonnanceView view;
    private final Object ordonnanceService;
    private final Object medicamentService;

    private Object currentPatientOrDossierId;
    private String currentContextLabel = "";
    private final List<Object> availableMedicaments = new ArrayList<>();
    private final List<PrescriptionLine> currentLines = new ArrayList<>();
    private final List<Object> savedOrdonnances = new ArrayList<>();

    public static class PrescriptionLine {
        private final Object medicament;
        private final String medicamentNom;
        private final String posologie;
        private final String duree;
        private final int quantite;

        public PrescriptionLine(Object medicament, String medicamentNom, String posologie, String duree, int quantite) {
            this.medicament = medicament;
            this.medicamentNom = medicamentNom;
            this.posologie = posologie;
            this.duree = duree;
            this.quantite = quantite;
        }

        public Object getMedicament() { return medicament; }
        public String getMedicamentNom() { return medicamentNom; }
        public String getPosologie() { return posologie; }
        public String getDuree() { return duree; }
        public int getQuantite() { return quantite; }
    }

    public OrdonnanceController(OrdonnanceView view, Object ordonnanceService, Object medicamentService) {
        this.view = view;
        this.ordonnanceService = ordonnanceService;
        this.medicamentService = medicamentService;
        initListeners();
        loadMedicamentsCatalog();
    }

    private void initListeners() {
        view.getBtnAddLine().addActionListener(e -> handleAddLine());
        view.getBtnRemoveLine().addActionListener(e -> handleRemoveLine());
        view.getBtnSaveOrdonnance().addActionListener(e -> handleSaveOrdonnance());
        view.getBtnPrintPdf().addActionListener(e -> handlePrintOrdonnance());
        view.getBtnNewOrdonnance().addActionListener(e -> clearPrescriptionDraft());

        view.getHistoryTable().getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                int row = view.getHistoryTable().getSelectedRow();
                if (row >= 0 && row < savedOrdonnances.size()) {
                    loadOrdonnanceLines(savedOrdonnances.get(row));
                }
            }
        });
    }

    public void setContextPatientOrDossier(Object patientOrDossierId, String labelInfo) {
        this.currentPatientOrDossierId = patientOrDossierId;
        this.currentContextLabel = (labelInfo != null && !labelInfo.isBlank())
                ? labelInfo
                : "Dossier / Patient ID : " + patientOrDossierId;
        view.setContextLabel(this.currentContextLabel);
        clearPrescriptionDraft();
        loadPatientOrdonnances();
    }

    public void loadMedicamentsCatalog() {
        availableMedicaments.clear();
        DefaultComboBoxModel<String> comboModel = view.getMedicamentComboModel();
        comboModel.removeAllElements();

        if (medicamentService == null) {
            return;
        }

        try {
            Object res = invokeFirstMatching(medicamentService, List.of("findAll", "getAll", "listerTous"));
            if (res instanceof Collection<?> col) {
                for (Object med : col) {
                    availableMedicaments.add(med);
                    String name = extractString(med, List.of("getNom", "getName", "getLibelle"), med.toString());
                    boolean actif = isMedicamentActif(med);
                    comboModel.addElement(actif ? name : name + " (Inactif)");
                }
            }
        } catch (Exception ex) {
            showError("Erreur lors du chargement des medicaments : " + ex.getMessage());
        }
    }

    private boolean isMedicamentActif(Object med) {
        Object actifVal = extractValue(med, List.of("isActif", "getActif", "isActive", "getActive", "isDisponible"));
        if (actifVal == null) {
            return true;
        }
        if (actifVal instanceof Boolean b) {
            return b;
        }
        String s = actifVal.toString().trim().toLowerCase(Locale.ROOT);
        if (s.equals("false") || s.equals("0") || s.equals("inactif") || s.equals("inactive")) {
            return false;
        }
        String statut = extractString(med, List.of("getStatut", "getEtat", "getStatus"), "").trim().toUpperCase(Locale.ROOT);
        return !statut.equals("INACTIF") && !statut.equals("INACTIVE") && !statut.equals("ARCHIVE") && !statut.equals("DESACTIVE");
    }

    private void handleAddLine() {
        int idx = view.getCmbMedicament().getSelectedIndex();
        if (idx < 0 || idx >= availableMedicaments.size()) {
            showError("Veuillez selectionner un medicament.");
            return;
        }

        Object med = availableMedicaments.get(idx);
        if (!isMedicamentActif(med)) {
            showError("Ce medicament est inactif et ne peut pas etre prescrit.");
            return;
        }

        String posologie = view.getTxtPosologie().getText().trim();
        String duree = view.getTxtDuree().getText().trim();
        String qteStr = view.getTxtQuantite().getText().trim();

        if (posologie.isEmpty()) {
            showError("Veuillez saisir la posologie.");
            return;
        }

        int quantite = 1;
        if (!qteStr.isEmpty()) {
            try {
                quantite = Integer.parseInt(qteStr);
                if (quantite <= 0) {
                    throw new NumberFormatException();
                }
            } catch (NumberFormatException ex) {
                showError("La quantite doit etre un entier positif.");
                return;
            }
        }

        String medNom = extractString(med, List.of("getNom", "getName", "getLibelle"), med.toString());
        PrescriptionLine line = new PrescriptionLine(med, medNom, posologie, duree, quantite);
        currentLines.add(line);
        view.getLinesTableModel().addRow(new Object[]{medNom, posologie, duree, quantite});
        view.clearLineInputs();
    }

    private void handleRemoveLine() {
        int row = view.getLinesTable().getSelectedRow();
        if (row < 0 || row >= currentLines.size()) {
            showError("Veuillez selectionner une ligne a retirer.");
            return;
        }
        currentLines.remove(row);
        view.getLinesTableModel().removeRow(row);
    }

    private void handleSaveOrdonnance() {
        if (currentPatientOrDossierId == null) {
            showError("Veuillez selectionner un dossier patient.");
            return;
        }
        if (currentLines.isEmpty()) {
            showError("L'ordonnance doit contenir au moins une prescription avant l'enregistrement.");
            return;
        }

        try {
            Map<String, Object> payload = new LinkedHashMap<>();
            payload.put("patientOrDossierId", currentPatientOrDossierId);
            payload.put("dateCreation", LocalDate.now());
            payload.put("remarques", view.getTxtRemarques().getText().trim());
            payload.put("prescriptions", new ArrayList<>(currentLines));

            if (ordonnanceService != null) {
                invokeWithPayload(
                        ordonnanceService,
                        List.of("create", "save", "creerOrdonnance", "enregistrer"),
                        payload
                );
            }

            showInfo("Ordonnance enregistree avec succes.");
            clearPrescriptionDraft();
            loadPatientOrdonnances();
        } catch (Exception ex) {
            showError("Impossible d'enregistrer l'ordonnance : " + ex.getMessage());
        }
    }

    private void handlePrintOrdonnance() {
        if (currentLines.isEmpty() && view.getLinesTableModel().getRowCount() == 0) {
            showError("Aucune prescription a imprimer.");
            return;
        }

        StringBuilder sb = new StringBuilder();
        sb.append("ORDONNANCE MEDICALE\n");
        sb.append("Date : ").append(LocalDate.now()).append("\n");
        sb.append("Contexte : ").append(currentContextLabel).append("\n");
        sb.append("--------------------------------------------------\n");

        DefaultTableModel model = view.getLinesTableModel();
        for (int i = 0; i < model.getRowCount(); i++) {
            sb.append("- Medicament : ").append(model.getValueAt(i, 0))
                    .append(" | Posologie : ").append(model.getValueAt(i, 1))
                    .append(" | Duree : ").append(model.getValueAt(i, 2))
                    .append(" | Qte : ").append(model.getValueAt(i, 3))
                    .append("\n");
        }

        if (!view.getTxtRemarques().getText().trim().isEmpty()) {
            sb.append("--------------------------------------------------\n");
            sb.append("Remarques : ").append(view.getTxtRemarques().getText().trim()).append("\n");
        }

        JTextArea area = new JTextArea(sb.toString());
        area.setEditable(false);
        area.setFont(new java.awt.Font("Monospaced", java.awt.Font.PLAIN, 12));

        try {
            boolean printed = area.print();
            if (printed) {
                showInfo("Impression / export PDF lance avec succes.");
            }
        } catch (PrinterException ex) {
            showError("Erreur lors de l'impression de l'ordonnance : " + ex.getMessage());
        }
    }

    private void loadPatientOrdonnances() {
        savedOrdonnances.clear();
        DefaultTableModel histModel = view.getHistoryTableModel();
        histModel.setRowCount(0);

        if (ordonnanceService == null || currentPatientOrDossierId == null) {
            return;
        }

        try {
            Object res = invokeById(
                    ordonnanceService,
                    List.of("findByDossierId", "findByPatientId", "getOrdonnancesByDossier", "findAll"),
                    currentPatientOrDossierId
            );
            if (res instanceof Collection<?> col) {
                for (Object ord : col) {
                    savedOrdonnances.add(ord);
                    Object id = extractValue(ord, List.of("getId", "getOrdonnanceId"));
                    Object date = extractValue(ord, List.of("getDateCreation", "getDate", "getCreatedAt"));
                    String remarques = extractString(ord, List.of("getRemarques", "getNotes", "getObservation"), "");
                    histModel.addRow(new Object[]{id != null ? id : "", date != null ? date.toString() : "", remarques});
                }
            }
        } catch (Exception ignored) {
        }
    }

    private void loadOrdonnanceLines(Object ordonnance) {
        currentLines.clear();
        DefaultTableModel linesModel = view.getLinesTableModel();
        linesModel.setRowCount(0);

        Object linesObj = extractValue(ordonnance, List.of("getPrescriptions", "getLignes", "getItems", "getDetails"));
        if (linesObj instanceof Collection<?> col) {
            for (Object p : col) {
                String medNom = extractString(p, List.of("getMedicamentNom", "getNomMedicament"), "");
                if (medNom.isEmpty()) {
                    Object med = extractValue(p, List.of("getMedicament"));
                    medNom = extractString(med, List.of("getNom", "getName"), "");
                }
                String posologie = extractString(p, List.of("getPosologie", "getDosage"), "");
                String duree = extractString(p, List.of("getDuree", "getDuration"), "");
                Object qte = extractValue(p, List.of("getQuantite", "getQuantity"));
                linesModel.addRow(new Object[]{medNom, posologie, duree, qte != null ? qte : 1});
            }
        }
    }

    public void clearPrescriptionDraft() {
        currentLines.clear();
        view.getLinesTableModel().setRowCount(0);
        view.getTxtRemarques().setText("");
        view.clearLineInputs();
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
        throw new NoSuchMethodException("Impossible d'invoquer la methode d'enregistrement.");
    }

    private Object invokeById(Object target, List<String> methodNames, Object id) throws Exception {
        for (String name : methodNames) {
            for (Method m : target.getClass().getMethods()) {
                if (m.getName().equals(name) && m.getParameterCount() == 1) {
                    return m.invoke(target, id);
                }
            }
        }
        return invokeFirstMatching(target, List.of("findAll", "getAll"));
    }

    private void showInfo(String msg) {
        JOptionPane.showMessageDialog(view, msg, "Information", JOptionPane.INFORMATION_MESSAGE);
    }

    private void showError(String msg) {
        JOptionPane.showMessageDialog(view, msg, "Erreur", JOptionPane.ERROR_MESSAGE);
    }
}