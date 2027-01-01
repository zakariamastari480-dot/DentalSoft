package ma.dentalPro.domain.billing;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import ma.dentalPro.domain.enums.ModePaiement;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Paiement {
    private Long idPaiement;
    private Long idFacture;
    private String referenceUnique;
    private LocalDateTime datePaiement;
    private BigDecimal montant;
    private ModePaiement modePaiement;
}