package ma.dentalPro.ui.consultation;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.SwingWorker;
import ma.dentalPro.domain.consultation.Dent;
import ma.dentalPro.domain.enums.EtatDent;
import ma.dentalPro.repository.consultation.DentRepository;

public class OdontogrammePanel extends JPanel {

    private static final int[] QUADRANTS_FDI = {
            18, 17, 16, 15, 14, 13, 12, 11, 21, 22, 23, 24, 25, 26, 27, 28,
            48, 47, 46, 45, 44, 43, 42, 41, 31, 32, 33, 34, 35, 36, 37, 38
    };

    private final DentRepository dentRepository;
    private final Map<Integer, Dent> dentsParCode = new HashMap<>();
    private final Map<Integer, JButton> boutonsParCode = new HashMap<>();

    private final JLabel lblSelection = new JLabel("Dent sélectionnée : aucune");
    private final JLabel lblStatut = new JLabel("Prêt");
    private final JComboBox<EtatDent> cbEtat = new JComboBox<>(EtatDent.values());
    private final JTextField txtRemarque = new JTextField(20);
    private final JButton btnEnregistrer = new JButton("Enregistrer dent");

    private Long idDossierActif;
    private Integer codeSelectionne;
    private boolean consultationCloturee;
    private boolean autoriseEdition = true;
    private Consumer<Dent> onDentSelectionnee;

    public OdontogrammePanel(DentRepository dentRepository) {
        this.dentRepository = dentRepository;
        setLayout(new BorderLayout(8, 8));
        setBorder(BorderFactory.createTitledBorder("Odontogramme (32 dents FDI)"));

        add(buildHeader(), BorderLayout.NORTH);
        add(buildGrilleDents(), BorderLayout.CENTER);
        add(buildBarreEdition(), BorderLayout.SOUTH);

        initialiserDentsParDefaut();
        rafraichirEtatComposants();
    }

    private JPanel buildHeader() {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 4));
        panel.add(lblSelection);
        panel.add(lblStatut);
        return panel;
    }

    private JPanel buildGrilleDents() {
        JPanel grid = new JPanel(new GridLayout(2, 16, 4, 4));
        for (int code : QUADRANTS_FDI) {
            JButton btn = new JButton(String.valueOf(code));
            btn.setToolTipText("Dent FDI " + code);
            btn.addActionListener(e -> selectionnerDent(code));
            boutonsParCode.put(code, btn);
            grid.add(btn);
        }
        return grid;
    }

    private JPanel buildBarreEdition() {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        panel.add(new JLabel("État :"));
        panel.add(cbEtat);
        panel.add(new JLabel("Remarque :"));
        panel.add(txtRemarque);
        btnEnregistrer.addActionListener(e -> enregistrerDentCourante());
        panel.add(btnEnregistrer);
        return panel;
    }

    public void setOnDentSelectionnee(Consumer<Dent> callback) {
        this.onDentSelectionnee = callback;
    }

    public void appliquerDroitsEtEtat(boolean medecinOuAutorise, boolean cloturee) {
        this.autoriseEdition = medecinOuAutorise;
        this.consultationCloturee = cloturee;
        rafraichirEtatComposants();
    }

    private void rafraichirEtatComposants() {
        boolean modifiable = autoriseEdition && !consultationCloturee && idDossierActif != null && codeSelectionne != null;
        cbEtat.setEnabled(modifiable);
        txtRemarque.setEnabled(modifiable);
        btnEnregistrer.setEnabled(modifiable);
    }

    private void initialiserDentsParDefaut() {
        for (int code : QUADRANTS_FDI) {
            Dent d = Dent.builder()
                    .idDossier(idDossierActif)
                    .codeFdi(code)
                    .nom("Dent " + code)
                    .etat(EtatDent.SAINE)
                    .build();
            dentsParCode.put(code, d);
            appliquerCouleurBouton(code, EtatDent.SAINE);
        }
    }

    public void chargerDossierAsync(Long idDossier) {
        this.idDossierActif = idDossier;
        this.codeSelectionne = null;
        lblStatut.setText("Chargement odontogramme...");
        btnEnregistrer.setEnabled(false);

        new SwingWorker<List<Dent>, Void>() {
            @Override
            protected List<Dent> doInBackground() throws Exception {
                return dentRepository.findByDossierId(idDossier);
            }

            @Override
            protected void done() {
                try {
                    initialiserDentsParDefaut();
                    for (Dent d : get()) {
                        d.setIdDossier(idDossier);
                        dentsParCode.put(d.getCodeFdi(), d);
                        appliquerCouleurBouton(d.getCodeFdi(), d.getEtat());
                    }
                    lblSelection.setText("Dent sélectionnée : aucune");
                    lblStatut.setText("Odontogramme chargé (dossier #" + idDossier + ")");
                } catch (Exception ex) {
                    lblStatut.setText("Erreur chargement odontogramme");
                    JOptionPane.showMessageDialog(
                            OdontogrammePanel.this,
                            "Impossible de charger l'odontogramme : " + ex.getMessage(),
                            "Erreur",
                            JOptionPane.ERROR_MESSAGE
                    );
                } finally {
                    rafraichirEtatComposants();
                }
            }
        }.execute();
    }

    private void selectionnerDent(int codeFdi) {
        this.codeSelectionne = codeFdi;
        Dent dent = dentsParCode.computeIfAbsent(codeFdi, k -> Dent.builder()
                .idDossier(idDossierActif)
                .codeFdi(k)
                .nom("Dent " + k)
                .etat(EtatDent.SAINE)
                .build());
        lblSelection.setText("Dent sélectionnée : FDI " + codeFdi + " (" + dent.getNom() + ")");
        cbEtat.setSelectedItem(dent.getEtat() != null ? dent.getEtat() : EtatDent.SAINE);
        txtRemarque.setText(dent.getRemarque() != null ? dent.getRemarque() : "");
        rafraichirEtatComposants();
        if (onDentSelectionnee != null) {
            onDentSelectionnee.accept(dent);
        }
    }

    private void enregistrerDentCourante() {
        if (idDossierActif == null || codeSelectionne == null || consultationCloturee || !autoriseEdition) {
            return;
        }
        Dent courante = dentsParCode.get(codeSelectionne);
        Dent aSauver = Dent.builder()
                .idDent(courante != null ? courante.getIdDent() : null)
                .idDossier(idDossierActif)
                .codeFdi(codeSelectionne)
                .nom(courante != null && courante.getNom() != null ? courante.getNom() : "Dent " + codeSelectionne)
                .etat((EtatDent) cbEtat.getSelectedItem())
                .remarque(txtRemarque.getText().trim())
                .build();

        btnEnregistrer.setEnabled(false);
        lblStatut.setText("Enregistrement dent " + codeSelectionne + "...");

        new SwingWorker<Dent, Void>() {
            @Override
            protected Dent doInBackground() throws Exception {
                return dentRepository.upsert(aSauver);
            }

            @Override
            protected void done() {
                try {
                    Dent sauvegardee = get();
                    dentsParCode.put(codeSelectionne, sauvegardee);
                    appliquerCouleurBouton(codeSelectionne, sauvegardee.getEtat());
                    lblStatut.setText("Dent " + codeSelectionne + " enregistrée");
                    if (onDentSelectionnee != null) {
                        onDentSelectionnee.accept(sauvegardee);
                    }
                } catch (Exception ex) {
                    lblStatut.setText("Échec enregistrement");
                    JOptionPane.showMessageDialog(
                            OdontogrammePanel.this,
                            "Erreur lors de l'enregistrement : " + ex.getMessage(),
                            "Erreur",
                            JOptionPane.ERROR_MESSAGE
                    );
                } finally {
                    rafraichirEtatComposants();
                }
            }
        }.execute();
    }

    private void appliquerCouleurBouton(int codeFdi, EtatDent etat) {
        JButton btn = boutonsParCode.get(codeFdi);
        if (btn == null) {
            return;
        }
        Color bg = switch (etat != null ? etat : EtatDent.SAINE) {
            case SAINE -> new Color(232, 245, 233);
            case CARIE -> new Color(255, 235, 238);
            case SOIN -> new Color(227, 242, 253);
            case COURONNE -> new Color(255, 248, 225);
            case ABSENTE, EXTRAITE -> new Color(224, 224, 224);
        };
        btn.setBackground(bg);
        btn.setOpaque(true);
    }
}