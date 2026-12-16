package ma.dentalPro.domain.patient;

import java.time.LocalDateTime;
import ma.dentalPro.domain.enums.TypeActionPatient;

/**
 * Événement de l'historique administratif d'un patient (table historique_patient).
 * La description ne contient jamais de donnée clinique : l'historique est lisible
 * par la secrétaire.
 */
public class HistoriquePatient {

    private Long idHistorique;
    private Long idPatient;
    private Long idUtilisateur;
    private String utilisateurNom;
    private TypeActionPatient action;
    private String description;
    private LocalDateTime dateAction;

    public HistoriquePatient() { }

    public HistoriquePatient(Long idPatient, Long idUtilisateur,
                             TypeActionPatient action, String description) {
        this.idPatient = idPatient;
        this.idUtilisateur = idUtilisateur;
        this.action = action;
        this.description = description;
        this.dateAction = LocalDateTime.now();
    }

    public Long getIdHistorique() { return idHistorique; }
    public void setIdHistorique(Long idHistorique) { this.idHistorique = idHistorique; }
    public Long getIdPatient() { return idPatient; }
    public void setIdPatient(Long idPatient) { this.idPatient = idPatient; }
    public Long getIdUtilisateur() { return idUtilisateur; }
    public void setIdUtilisateur(Long idUtilisateur) { this.idUtilisateur = idUtilisateur; }
    public String getUtilisateurNom() { return utilisateurNom; }
    public void setUtilisateurNom(String utilisateurNom) { this.utilisateurNom = utilisateurNom; }
    public TypeActionPatient getAction() { return action; }
    public void setAction(TypeActionPatient action) { this.action = action; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public LocalDateTime getDateAction() { return dateAction; }
    public void setDateAction(LocalDateTime dateAction) { this.dateAction = dateAction; }
}
