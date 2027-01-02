package ma.dentalPro.domain.billing;

import java.math.BigDecimal;
import java.time.LocalDate;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Charge {
    private Long idCharge;
    private Long idCabinet;
    private String libelle;
    private String categorie;
    private BigDecimal montant;
    private LocalDate dateCharge;
}