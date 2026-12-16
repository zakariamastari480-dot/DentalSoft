package ma.dentalPro.ui.modules.certificat.controller;

import ma.dentalPro.ui.modules.certificat.view.CertificatView;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.print.PrinterException;
import java.lang.reflect.Method;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.*;

public class CertificatController {

    private final CertificatView view;
    private final Object certificatService;

    private Object currentPatientOrDossierId;
    private String currentContextLabel = "";
    private final List<Object> certificatList = new ArrayList<>();

    public CertificatController(CertificatView view, Object certificatService) {
        this.view = view;
        this.certificatService = certificatService;
        initListeners();
    }

    private void initListeners() {
        view.getBtnCreate().addActionListener(e -> handleCreate());
        view.getBtnPrintPdf().addActionListener(e -> handlePrintCertificat());
        view.getBtnDelete().addActionListener(e -> handleDelete());
        view.getBtnClear().addActionListener(e -> view.clearForm());
        view.getBtnRefresh().addActionListener(e -> loadCertificats());
    }

    public void setContextPatientOrDossier(Object patientOrDossierId, String labelInfo) {
        this.currentPatientOrDossierId = patientOrDossierId;
        this.currentContextLabel = (labelInfo != null && !labelInfo.isBlank())
                ? labelInfo
                : "Patient / Dossier ID : " + patientOrDossierId;
        view.setContextLabel(this.currentContextLabel);
        view.clearForm();
        loadCertificats();
    }

    public void loadCertificats() {
        certificatList.clear();
        DefaultTableModel model = view.getTableModel();
        model.setRowCount(0);

        if (certificatService == null || currentPatientOrDossierId == null) {
            return;
        }

        try {
            Object res = invokeById(
                    certificatService,
                    List.of("findByDossierId", "findByPatientId", "getCertificatsByDossier", "findAll"),
                    currentPatientOrDossierId
            );
            if (res instanceof Collection<?> col) {
                for (Object cert : col) {
                    certificatList.add(cert);
                    Object id = extractValue(cert, List.of("getId", "getCertificatId"));
                    String type = extractString(cert, List.of("getType", "getTypeCertificat", "getMotif"), "");
                    Object dateDebut = extractValue(cert, List.of("getDateDebut", "getDateCreation", "getDate"));
                    Object dateFin = extractValue(cert, List.of("getDateFin", "getDateExpiration"));
                    Object jours = extractValue(cert, List.of("getDureeJours", "getJoursRepos", "getNombreJours"));
                    String note = extractString(cert, List.of("getObservation", "getRemarques", "getDescription"), "");

                    model.addRow(new Object[]{
                            id != null ? id : "",
                            type,
                            dateDebut != null ? dateDebut.toString() : "",
                            dateFin != null ? dateFin.toString() : "",
                            jours != null ? jours : "",
                            note
                    });
                }
            }
        } catch (Exception ex) {
            showError("Erreur lors du chargement des certificats : " + ex.getMessage());
        }
    }

    private void handleCreate() {
        if (currentPatientOrDossierId == null) {
            showError("Veuillez selectionner un dossier patient.");
            return;
        }

        String type = (String) view.getCmbType().getSelectedItem();
        String debutStr = view.getTxtDateDebut().getText().trim();
        String finStr = view.getTxtDateFin().getText().trim();
        String joursStr = view.getTxtJoursRepos().getText().trim();
        String observation = view.getTxtObservation().getText().trim();

        LocalDate dateDebut;
        LocalDate dateFin;
        try {
            dateDebut = LocalDate.parse(debutStr);
            dateFin = LocalDate.parse(finStr);
        } catch (DateTimeParseException ex) {
            showError("Format de date invalide. Utilisez AAAA-MM-JJ.");
            return;
        }

        if (dateFin.isBefore(dateDebut)) {
            showError("La date de fin doit etre superieure ou egale a la date de debut.");
            return;
        }

        int jours = 0;
        if (!joursStr.isEmpty()) {
            try {
                jours = Integer.parseInt(joursStr);
                if (jours < 0) {
                    throw new NumberFormatException();
                }
            } catch (NumberFormatException ex) {
                showError("La duree de repos doit etre un entier positif.");
                return;
            }
        }

        try {
            Map<String, Object> payload = new LinkedHashMap<>();
            payload.put("patientOrDossierId", currentPatientOrDossierId);
            payload.put("type", type);
            payload.put("dateDebut", dateDebut);
            payload.put("dateFin", dateFin);
            payload.put("dureeJours", jours);
            payload.put("observation", observation);

            if (certificatService != null) {
                invokeWithPayload(
                        certificatService,
                        List.of("create", "save", "ajouter", "enregistrer"),
                        payload
                );
            }

            showInfo("Certificat cree avec succes.");
            view.clearForm();
            loadCertificats();
        } catch (Exception ex) {
            showError("Impossible de creer le certificat : " + ex.getMessage());
        }
    }

    private void handlePrintCertificat() {
        int row = view.getTable().getSelectedRow();
        String type;
        String dateDebut;
        String dateFin;
        String jours;
        String observation;

        if (row >= 0 && row < view.getTableModel().getRowCount()) {
            DefaultTableModel model = view.getTableModel();
            type = String.valueOf(model.getValueAt(row, 1));
            dateDebut = String.valueOf(model.getValueAt(row, 2));
            dateFin = String.valueOf(model.getValueAt(row, 3));
            jours = String.valueOf(model.getValueAt(row, 4));
            observation = String.valueOf(model.getValueAt(row, 5));
        } else {
            type = String.valueOf(view.getCmbType().getSelectedItem());
            dateDebut = view.getTxtDateDebut().getText().trim();
            dateFin = view.getTxtDateFin().getText().trim();
            jours = view.getTxtJoursRepos().getText().trim();
            observation = view.getTxtObservation().getText().trim();
        }

        String content = "CERTIFICAT MEDICAL\n"
                + "Date d'edition : " + LocalDate.now() + "\n"
                + "Contexte : " + currentContextLabel + "\n"
                + "--------------------------------------------------\n"
                + "Type : " + type + "\n"
                + "Date debut : " + dateDebut + "\n"
                + "Date fin : " + dateFin + "\n"
                + "Jours de repos : " + (jours.isEmpty() ? "0" : jours) + "\n"
                + "Observation : " + observation + "\n";

        JTextArea area = new JTextArea(content);
        area.setEditable(false);
        area.setFont(new java.awt.Font("Monospaced", java.awt.Font.PLAIN, 12));

        try {
            boolean printed = area.print();
            if (printed) {
                showInfo("Certificat delivre / imprime avec succes.");
            }
        } catch (PrinterException ex) {
            showError("Erreur lors de l'impression du certificat : " + ex.getMessage());
        }
    }

    private void handleDelete() {
        int row = view.getTable().getSelectedRow();
        if (row < 0 || row >= certificatList.size()) {
            showError("Veuillez selectionner un certificat a supprimer.");
            return;
        }

        int confirm = JOptionPane.showConfirmDialog(
                view,
                "Voulez-vous vraiment supprimer ce certificat ?",
                "Confirmation de suppression",
                JOptionPane.YES_NO_OPTION
        );
        if (confirm != JOptionPane.YES_OPTION) {
            return;
        }

        Object cert = certificatList.get(row);
        try {
            Object id = extractValue(cert, List.of("getId", "getCertificatId"));
            if (id != null) {
                invokeWithPayload(certificatService, List.of("deleteById", "delete", "supprimer"), id);
            } else {
                invokeWithPayload(certificatService, List.of("delete", "supprimer"), cert);
            }
            showInfo("Certificat supprime avec succes.");
            loadCertificats();
        } catch (Exception ex) {
            showError("Impossible de supprimer le certificat : " + ex.getMessage());
        }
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

    private void invokeWithPayload(Object target, List<String> methodNames, Object arg) throws Exception {
        for (String name : methodNames) {
            for (Method m : target.getClass().getMethods()) {
                if (m.getName().equals(name) && m.getParameterCount() == 1) {
                    m.invoke(target, arg);
                    return;
                }
            }
        }
        throw new NoSuchMethodException("Impossible d'invoquer la methode de creation.");
    }

    private Object invokeById(Object target, List<String> methodNames, Object id) throws Exception {
        for (String name : methodNames) {
            for (Method m : target.getClass().getMethods()) {
                if (m.getName().equals(name) && m.getParameterCount() == 1) {
                    return m.invoke(target, id);
                }
            }
        }
        for (Method m : target.getClass().getMethods()) {
            if ((m.getName().equals("findAll") || m.getName().equals("getAll")) && m.getParameterCount() == 0) {
                return m.invoke(target);
            }
        }
        return Collections.emptyList();
    }

    private void showInfo(String msg) {
        JOptionPane.showMessageDialog(view, msg, "Information", JOptionPane.INFORMATION_MESSAGE);
    }

    private void showError(String msg) {
        JOptionPane.showMessageDialog(view, msg, "Erreur", JOptionPane.ERROR_MESSAGE);
    }
}