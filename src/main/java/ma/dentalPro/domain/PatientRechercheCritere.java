package ma.dentalPro.domain;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class PatientRechercheCritere {
    /** Recherche par nom, téléphone ou identifiant numérique. */
    private String recherche;
    private Boolean archive;
    private Long idMutuelle;
    private Sexe sexe;
    @Builder.Default
    private int page = 0;
    @Builder.Default
    private int taillePage = 15;
}