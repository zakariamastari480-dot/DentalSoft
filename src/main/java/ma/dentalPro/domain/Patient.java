package ma.dentalPro.domain;

import java.time.LocalDate;
import java.time.Period;
import java.util.*;
import lombok.Data;
import lombok.ToString;
import ma.dentalPro.domain.GroupeSanguin;
import ma.dentalPro.domain.Sexe;
import java.time.LocalDateTime;


/**
 * Patient du cabinet et propriétaire de son dossier médical.
 */
@Data
public class Patient implements Comparable<Patient> {

    private Long idPatient;
    private String nom;
    private String prenom;
    private Integer age;
    private LocalDate dateNaissance;
    private Sexe sexe;
    private String cin;
    private String telephone;
    private String email;
    private String adresse;
    private String profession;
    private GroupeSanguin groupeSanguin = GroupeSanguin.INCONNU;
    private String mutuelle;
    private String numeroAssurance;
    private String contactUrgenceNom;
    private String contactUrgenceTelephone;

    /** AJOUT : clé étrangère vers la table mutuelles (rattachement) ; `mutuelle` contient le nom affiché. */
    private Long idMutuelle;
    private boolean archive;
    private LocalDateTime dateArchivage;

    /** Antécédents sélectionnés pour ce patient dans le référentiel. */
    private final List<Antecedent> antecedents = new ArrayList<>();

    @ToString.Exclude
    private DossierMedical dossierMedical;

    public Patient() {
        initialiserDossierMedical(null);
    }

    /**
     * Constructeur historique conservé pour les repositories et exemples actuels.
     */
    public Patient(Long idPatient, String nom, Integer age) {
        this.idPatient = idPatient;
        this.nom = nom;
        this.age = age;
        initialiserDossierMedical(null);
    }

    /**
     * Crée un patient avec ses informations principales et initialise
     * automatiquement son dossier médical avec le médecin responsable.
     */
    public Patient(
            String nom,
            String prenom,
            LocalDate dateNaissance,
            Sexe sexe,
            String telephone,
            String email,
            Medecin medecinCreateur
    ) {
        this.nom = nom;
        this.prenom = prenom;
        this.dateNaissance = dateNaissance;
        this.sexe = sexe;
        this.telephone = telephone;
        this.email = email;
        initialiserDossierMedical(medecinCreateur);
    }

    /**
     * Garantit l'existence du dossier médical et complète son médecin créateur
     * lorsque celui-ci n'était pas encore connu.
     */
    public final void initialiserDossierMedical(Medecin medecinCreateur) {
        if (dossierMedical == null) {
            dossierMedical = new DossierMedical(this, medecinCreateur);
        } else {
            dossierMedical.setPatientProprietaire(this);
            if (dossierMedical.getMedecinCreateur() == null) {
                dossierMedical.setMedecinCreateur(medecinCreateur);
            }
        }
    }

    public String getNomComplet() {
        return ((prenom == null ? "" : prenom) + " " + (nom == null ? "" : nom)).trim();
    }

    /** AJOUT : calcule l'âge en années complètes à une date donnée. */
    public static int calculerAge(LocalDate dateNaissance, LocalDate reference) {
        return Period.between(dateNaissance, reference).getYears();
    }

    /** AJOUT : l'âge est calculé à partir de la date de naissance (sinon on retourne le champ `age`). */
    public Integer getAge() {
        return dateNaissance != null ? calculerAge(dateNaissance, LocalDate.now()) : age;
    }

    /** Retourne une vue non modifiable des antécédents du patient. */
    public List<Antecedent> getAntecedents() {
        return Collections.unmodifiableList(antecedents);
    }

    /**
     * Remplace les antécédents du patient par ceux cochés dans l'interface.
     */
    public void chargerAntecedents(Collection<Antecedent> antecedentsSelectionnes) {
        antecedents.clear();
        if (antecedentsSelectionnes != null) {
            antecedentsSelectionnes.forEach(this::ajouterAntecedent);
        }
    }

    /** Associe au patient un antécédent coché dans l'interface. */
    public void ajouterAntecedent(Antecedent antecedent) {
        if (antecedent == null) {
            throw new IllegalArgumentException("L'antécédent ne peut pas être null");
        }
        if (!contientAntecedent(antecedent)) {
            antecedents.add(antecedent);
        }
    }

    /** Retire du patient un antécédent décoché dans l'interface. */
    public boolean supprimerAntecedent(Antecedent antecedent) {
        if (antecedent == null) return false;
        return antecedents.removeIf(existant -> memeAntecedent(existant, antecedent));
    }

    private boolean contientAntecedent(Antecedent antecedent) {
        return antecedents.stream().anyMatch(existant -> memeAntecedent(existant, antecedent));
    }

    private boolean memeAntecedent(Antecedent premier, Antecedent second) {
        if (premier.getIdAntecedent() != null && second.getIdAntecedent() != null) {
            return premier.getIdAntecedent().equals(second.getIdAntecedent());
        }
        return premier.getCode() != null
                && second.getCode() != null
                && premier.getCode().equalsIgnoreCase(second.getCode());
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Patient patient)) return false;
        return idPatient != null && Objects.equals(idPatient, patient.idPatient);
    }

    @Override
    public int hashCode() {
        return Objects.hash(idPatient);
    }

    @Override
    public int compareTo(Patient autre) {
        if (autre == null) return 1;
        return getNomComplet().compareToIgnoreCase(autre.getNomComplet());
    }
}