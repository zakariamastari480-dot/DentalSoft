package ma.dentalPro.domain;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DossierMedical {

    private Long idDossier;
    private Long idPatient;

    @Builder.Default
    private String numeroDossier = genererNumeroDossier();

    private Patient patientProprietaire;
    private Medecin medecinCreateur;
    private String medecinTraitant;

    @Builder.Default
    private LocalDate dateCreation = LocalDate.now();

    @Builder.Default
    private LocalDateTime dateDerniereMiseAJour = LocalDateTime.now();

    public DossierMedical(Long idDossier, Long idPatient, String medecinTraitant, LocalDate dateCreation) {
        this.idDossier = idDossier;
        this.idPatient = idPatient;
        this.numeroDossier = genererNumeroDossier();
        this.medecinTraitant = medecinTraitant;
        this.dateCreation = dateCreation == null ? LocalDate.now() : dateCreation;
        this.dateDerniereMiseAJour = this.dateCreation.atStartOfDay();
    }

    public DossierMedical(Patient patientProprietaire, Medecin medecinCreateur) {
        this.numeroDossier = genererNumeroDossier();
        this.patientProprietaire = patientProprietaire;
        if (patientProprietaire != null) {
            this.idPatient = patientProprietaire.getIdPatient();
        }
        this.medecinCreateur = medecinCreateur;
        if (medecinCreateur != null) {
            this.medecinTraitant = medecinCreateur.toString();
        }
        this.dateCreation = LocalDate.now();
        this.dateDerniereMiseAJour = this.dateCreation.atStartOfDay();
    }

    public void actualiserDateModification() {
        this.dateDerniereMiseAJour = LocalDateTime.now();
    }

    public static String genererNumeroDossier() {
        return "DM-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
    }
}