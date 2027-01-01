package ma.dentalPro.domain;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

// Java Bean
@Data @AllArgsConstructor
@NoArgsConstructor @Builder
public class Mutuelle {
    private Long idMutuelle;
    private String nom;
    private Double tauxCouverture;   // en pourcentage, de 0 à 100
}
