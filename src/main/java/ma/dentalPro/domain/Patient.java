package ma.dentalPro.domain;

import java.time.LocalDate;
import java.time.Period;
import java.util.Objects;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

// Java Bean
@Data @AllArgsConstructor
@NoArgsConstructor @Builder
public class Patient implements Comparable<Patient> {
    private Long idPatient;
    private Integer age;
    private String nom;
    private String prenom;
    private LocalDate dateNaissance;
    private Sexe sexe;
    private String email;
    private String telephone;
    private String photo;          // chemin du fichier photo (dossier uploads)
    private Mutuelle mutuelle;     // 0..1
    private Long idCabinet;        // sera relié à Cabinet (module de l'étudiante 2)

    /** Calcule l'âge en années complètes à une date donnée. */
    public static int calculerAge(LocalDate naissance, LocalDate aujourdHui) {
        return Period.between(naissance, aujourdHui).getYears();
    }

    /**
     * Si la date de naissance existe, l'âge est calculé à partir d'elle.
     * Sinon on retourne l'âge saisi/stocké (cas du formulaire Swing et de la table patients).
     */
    public int getAge() {
        if (dateNaissance != null) {
            return calculerAge(dateNaissance, LocalDate.now());
        }
        return age == null ? 0 : age;
    }

    public String getNomComplet() {
        return prenom + " " + nom;
    }

    @Override
    public boolean equals(Object o) {
        if (!(o instanceof Patient patient)) return false;
        return Objects.equals(idPatient, patient.idPatient);
    }

    @Override
    public int hashCode() {
        return Objects.hash(idPatient);
    }

    @Override
    public int compareTo(Patient autre) {
        return nom.compareTo(autre.nom);
    }
}