package ma.dentalPro.domain;


import java.time.LocalDate;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

// Java Bean : un dossier médical par patient (relation 1-1)
@Data @AllArgsConstructor
@NoArgsConstructor @Builder

public class DossierMedical {
    private Long idDossier;
    private Long idPatient;
    private String medecinTraitant;
    private LocalDate dateCreation;
}
