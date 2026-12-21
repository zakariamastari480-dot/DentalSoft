package ma.dentalPro.domain.consultation;

import java.math.BigDecimal;
import java.util.Objects;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Acte {

    private Long idActe;
    private String code;
    private String libelle;
    private String categorie;

    @Builder.Default
    private BigDecimal tarifBase = BigDecimal.ZERO;

    @Builder.Default
    private boolean acteGlobal = false;

    @Builder.Default
    private boolean actif = true;

    public boolean estTarifValide() {
        return tarifBase != null && tarifBase.compareTo(BigDecimal.ZERO) >= 0;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Acte acte)) return false;
        return idActe != null && Objects.equals(idActe, acte.idActe);
    }

    @Override
    public int hashCode() {
        return Objects.hash(idActe);
    }
}