package ma.dentalPro.ui.consultation;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.math.BigDecimal;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingWorker;
import javax.swing.table.DefaultTableModel;
import ma.dentalPro.domain.consultation.Acte;
import ma.dentalPro.domain.consultation.Consultation;
import ma.dentalPro.domain.consultation.Intervention;
import ma.dentalPro.repository.consultation.ActeRepository;
import ma.dentalPro.repository.consultation.DentRepository;
import ma.dentalPro.service.consultation.ConsultationService;

public class ConsultationPanel extends JPanel {

    private final ConsultationService consultationService;
    private final ActeRepository acteRepository;
    private final OdontogrammePanel odontogrammePanel;

    private final JLabel lblContexte = new JLabel("Patient / Dossier : - | RDV : - | Statut : -");
    private final JLabel lblTotal = new JLabel("Total actes : 0.00 DH");

    private final JComboBox<Acte> cbActes = new JComboBox<>();
    private final JSpinner spQuantite = new JSpinner(new SpinnerNumberModel(1, 1, 50, 1));
    private final JTextField txtRemise = new JTextField("0.00", 8);
    private final JButton btnAjouterActe = new JButton("Ajouter acte");

    private final DefaultTableModel tableModel = new DefaultTableModel(
            new Object[]{"ID", "Acte", "Dent", "Qté", "Prix", "Remise", "Total"}, 0
    );
    private final JTable tableInterventions = new JTable(tableModel);

    private final JTextArea txtObservation = new JTextArea(3, 40);
    private final JTextArea txtDiagnostic = new JTextArea(2, 40);
    private final JButton btnCloturer = new JButton("Clôturer consultation");

    private Consultation consultationActive;
    private Integer dentSelectionnee;
    private boolean estMedecin;

    public ConsultationPanel(
            ConsultationService consultationService,
            ActeRepository acteRepository,
            DentRepository dentRepository) {
        this.consultationService = consultationService;
        this.acteRepository = acteRepository;
        this.odontogrammePanel = new OdontogrammePanel(dentRepository);

        setLayout(new BorderLayout(8, 8));
        add(buildHaut(), BorderLayout.NORTH);
        add(buildCentre(), BorderLayout.CENTER);
        add(buildBas(), BorderLayout.SOUTH);

        odontogrammePanel.setOnDentSelectionnee(dent -> this.dentSelectionnee = dent.getCodeFdi());

        btnAjouterActe.addActionListener(e -> ajouterActeAsync());
        btnCloturer.addActionListener(e -> cloturerAsync());

        chargerActesAsync();
        appliquerEtatUi();
    }

    private JPanel buildHaut() {
        JPanel p = new JPanel(new BorderLayout());
        p.setBorder(BorderFactory.createTitledBorder("Contexte consultation"));
        p.add(lblContexte, BorderLayout.WEST);
        p.add(lblTotal, BorderLayout.EAST);
        return p;
    }

    private JPanel buildCentre() {
        JPanel center = new JPanel(new BorderLayout(6, 6));
        center.add(odontogrammePanel, BorderLayout.NORTH);

        JPanel barreActes = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        barreActes.add(new JLabel("Acte :"));
        barreActes.add(cbActes);
        barreActes.add(new JLabel("Qté :"));
        barreActes.add(spQuantite);
        barreActes.add(new JLabel("Remise (DH) :"));
        barreActes.add(txtRemise);
        barreActes.add(btnAjouterActe);

        JPanel actesPanel = new JPanel(new BorderLayout(4, 4));
        actesPanel.setBorder(BorderFactory.createTitledBorder("Actes réalisés"));
        actesPanel.add(barreActes, BorderLayout.NORTH);
        actesPanel.add(new JScrollPane(tableInterventions), BorderLayout.CENTER);

        center.add(actesPanel, BorderLayout.CENTER);
        return center;
    }

    private JPanel buildBas() {
        JPanel bas = new JPanel(new BorderLayout(6, 6));
        bas.setBorder(BorderFactory.createTitledBorder("Synthèse & Clôture"));

        JPanel champs = new JPanel(new BorderLayout(4, 4));
        champs.add(new JScrollPane(txtObservation), BorderLayout.CENTER);
        champs.add(new JScrollPane(txtDiagnostic), BorderLayout.SOUTH);

        bas.add(champs, BorderLayout.CENTER);
        bas.add(btnCloturer, BorderLayout.EAST);
        return bas;
    }

    public void chargerConsultation(Consultation consultation, String resumeContexte, boolean medecin) {
        this.consultationActive = consultation;
        this.estMedecin = medecin;

        lblContexte.setText(resumeContexte + " | Statut : " + consultation.getStatut());
        txtObservation.setText(consultation.getObservationClinique() != null ? consultation.getObservationClinique() : "");
        txtDiagnostic.setText(consultation.getDiagnostic() != null ? consultation.getDiagnostic() : "");

        odontogrammePanel.appliquerDroitsEtEtat(medecin, consultation.estCloturee());
        odontogrammePanel.chargerDossierAsync(consultation.getIdDossier());

        appliquerEtatUi();
        rafraichirInterventionsAsync();
    }

    private void appliquerEtatUi() {
        boolean active = consultationActive != null;
        boolean modifiable = active && estMedecin && !consultationActive.estCloturee();

        cbActes.setEnabled(modifiable);
        spQuantite.setEnabled(modifiable);
        txtRemise.setEnabled(modifiable);
        btnAjouterActe.setEnabled(modifiable);
        txtObservation.setEditable(modifiable);
        txtDiagnostic.setEditable(modifiable);
        btnCloturer.setEnabled(modifiable);
    }

    private void chargerActesAsync() {
        new SwingWorker<List<Acte>, Void>() {
            @Override
            protected List<Acte> doInBackground() throws Exception {
                return acteRepository.findAllActifs();
            }

            @Override
            protected void done() {
                try {
                    cbActes.removeAllItems();
                    for (Acte a : get()) {
                        cbActes.addItem(a);
                    }
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(ConsultationPanel.this, ex.getMessage(), "Erreur", JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }

    private void rafraichirInterventionsAsync() {
        if (consultationActive == null || consultationActive.getIdConsultation() == null) {
            return;
        }
        Long idConsult = consultationActive.getIdConsultation();
        new SwingWorker<List<Intervention>, Void>() {
            @Override
            protected List<Intervention> doInBackground() throws Exception {
                return consultationService.chargerInterventions(idConsult);
            }

            @Override
            protected void done() {
                try {
                    List<Intervention> rows = get();
                    tableModel.setRowCount(0);
                    BigDecimal total = BigDecimal.ZERO;
                    for (Intervention it : rows) {
                        tableModel.addRow(new Object[]{
                                it.getIdIntervention(),
                                "#" + it.getIdActe(),
                                it.getNumeroDent(),
                                it.getQuantite(),
                                it.getPrixApplique(),
                                it.getRemise(),
                                it.getTotalLigne()
                        });
                        if (it.getTotalLigne() != null) {
                            total = total.add(it.getTotalLigne());
                        }
                    }
                    lblTotal.setText("Total actes : " + total + " DH");
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(ConsultationPanel.this, ex.getMessage(), "Erreur", JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }

    private void ajouterActeAsync() {
        Acte acte = (Acte) cbActes.getSelectedItem();
        if (acte == null || consultationActive == null) {
            return;
        }
        int qte = (Integer) spQuantite.getValue();
        BigDecimal remise;
        try {
            remise = new BigDecimal(txtRemise.getText().trim().replace(',', '.'));
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Remise invalide.", "Validation", JOptionPane.WARNING_MESSAGE);
            return;
        }

        btnAjouterActe.setEnabled(false);
        new SwingWorker<Intervention, Void>() {
            @Override
            protected Intervention doInBackground() throws Exception {
                return consultationService.ajouterIntervention(
                        consultationActive, acte.getIdActe(), dentSelectionnee, null, qte, remise, null
                );
            }

            @Override
            protected void done() {
                try {
                    get();
                    rafraichirInterventionsAsync();
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(ConsultationPanel.this, ex.getMessage(), "Erreur", JOptionPane.ERROR_MESSAGE);
                } finally {
                    appliquerEtatUi();
                }
            }
        }.execute();
    }

    private void cloturerAsync() {
        if (consultationActive == null) {
            return;
        }
        btnCloturer.setEnabled(false);
        String obs = txtObservation.getText();
        String diag = txtDiagnostic.getText();
        new SwingWorker<Consultation, Void>() {
            @Override
            protected Consultation doInBackground() throws Exception {
                return consultationService.cloturerConsultation(consultationActive, obs, diag);
            }

            @Override
            protected void done() {
                try {
                    consultationActive = get();
                    lblContexte.setText("Consultation #" + consultationActive.getIdConsultation()
                            + " | Statut : " + consultationActive.getStatut());
                    odontogrammePanel.appliquerDroitsEtEtat(estMedecin, true);
                    appliquerEtatUi();
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(ConsultationPanel.this, ex.getMessage(), "Erreur", JOptionPane.ERROR_MESSAGE);
                    appliquerEtatUi();
                }
            }
        }.execute();
    }
}