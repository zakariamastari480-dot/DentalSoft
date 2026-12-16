package ma.dentalPro.domain.patient;

import java.math.BigDecimal;
import java.math.RoundingMode;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Organisme de couverture (CNSS, CNOPS, assurance privée...) auquel un patient
 * peut être rattaché. Le taux de couverture sert au calcul de la part prise en
 * charge dans la facturation.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Mutuelle {

    private Long idMutuelle;
    private String nom;
    private String code;
    /** Pourcentage pris en charge, entre 0 et 100 (colonne DECIMAL(5,2)). */
    @Builder.Default
    private BigDecimal tauxCouverture = BigDecimal.ZERO;

    /** Part de la mutuelle sur un montant brut, arrondie à 2 décimales. */
    public BigDecimal calculerPartMutuelle(BigDecimal montantBrut) {
        if (montantBrut == null || tauxCouverture == null) return BigDecimal.ZERO.setScale(2);
        return montantBrut.multiply(tauxCouverture)
                .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
    }

    /** Reste à la charge du patient après intervention de la mutuelle. */
    public BigDecimal calculerResteAPayer(BigDecimal montantBrut) {
        if (montantBrut == null) return BigDecimal.ZERO.setScale(2);
        return montantBrut.subtract(calculerPartMutuelle(montantBrut)).setScale(2, RoundingMode.HALF_UP);
    }
}
