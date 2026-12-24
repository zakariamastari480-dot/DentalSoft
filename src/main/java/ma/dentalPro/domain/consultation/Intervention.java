package ma.dentalPro.domain.consultation;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Intervention {

    private Long idIntervention;
    private Long idConsultation;
    private Long idActe;
    private Integer numeroDent;
    private String zoneDentaire;

    @Builder.Default
    private Integer quantite = 1;

    @Builder.Default
    private BigDecimal prixApplique = BigDecimal.ZERO;

    @Builder.Default
    private BigDecimal remise = BigDecimal.ZERO;

    @Builder.Default
    private BigDecimal totalLigne = BigDecimal.ZERO;

    private String note;

    /**
     * Calcule totalLigne = (prixApplique * quantite) - remise
     * et vérifie que le total ne devient jamais négatif.
     */
    public BigDecimal calculerEtVerifierTotal() {
        if (quantite == null || quantite <= 0) {
            throw new IllegalArgumentException("La quantité doit être strictement positive");
        }
        BigDecimal prix = prixApplique != null ? prixApplique : BigDecimal.ZERO;
        BigDecimal rem = remise != null ? remise : BigDecimal.ZERO;

        if (prix.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Le prix appliqué ne peut pas être négatif");
        }
        if (rem.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("La remise ne peut pas être négative");
        }

        BigDecimal brut = prix.multiply(BigDecimal.valueOf(quantite)).setScale(2, RoundingMode.HALF_UP);
        BigDecimal net = brut.subtract(rem.setScale(2, RoundingMode.HALF_UP));

        if (net.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("La remise ne peut pas rendre le total de l'intervention négatif");
        }

        this.totalLigne = net;
        return this.totalLigne;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Intervention that)) return false;
        return idIntervention != null && Objects.equals(idIntervention, that.idIntervention);
    }

    @Override
    public int hashCode() {
        return Objects.hash(idIntervention);
    }
}