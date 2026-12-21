package ma.dentalPro.dto.billing;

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
public class TableauBordDTO {
    private LocalDate dateDebut;
    private LocalDate dateFin;
    private BigDecimal recettes;
    private BigDecimal charges;
    private BigDecimal solde;
    private BigDecimal chiffreAffaires;
    private long rendezVousJour;
    private long patientsRecus;
    private long nombreConsultations;
}