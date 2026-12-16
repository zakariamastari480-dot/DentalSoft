package ma.dentalPro.domain.patient;

import java.time.LocalDate;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import ma.dentalPro.domain.enums.NiveauRisque;

/**
 * Association enrichie entre un dossier médical et un antécédent : elle porte
 * le niveau de risque et le commentaire propres à CE dossier (table
 * dossier_antecedents).
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DossierAntecedent {

    private Long idDossierAntecedent;
    private Long idDossier;
    private Antecedent antecedent;
    private NiveauRisque niveauRisque;
    private String commentairePatient;
    private LocalDate dateAjout;
}