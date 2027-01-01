package ma.dentalPro.domain;

import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class DossierAntecedent {
    private Long idDossierAntecedent;
    private Long idDossier;
    private Long idAntecedent;
    private TypeAntecedent typeAntecedent;
    private String descriptionAntecedent;
    private NiveauRisque niveauRisque;
    private String commentaire;
    private LocalDateTime dateAjout;
}