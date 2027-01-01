package ma.dentalPro.domain.billing;

import java.math.BigDecimal;
import java.time.LocalDate;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import ma.dentalPro.domain.enums.StatutFacture;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Facture {
    private Long idFacture;
    private Long idConsultation;
    private String numeroFacture;
    private LocalDate dateEmission;
    private BigDecimal montantBrut;
    private BigDecimal partMutuelle;
    private BigDecimal montantNet;
    private BigDecimal resteAPayer;
    private StatutFacture statut;
}