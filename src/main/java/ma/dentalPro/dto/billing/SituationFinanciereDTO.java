package ma.dentalPro.dto.billing;

import java.math.BigDecimal;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import ma.dentalPro.domain.billing.Facture;
import ma.dentalPro.domain.billing.Paiement;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SituationFinanciereDTO {
    private Long idPatient;
    private BigDecimal totalFacture;
    private BigDecimal totalPaye;
    private BigDecimal resteAPayer;
    private List<Facture> factures;
    private List<Paiement> paiements;
}