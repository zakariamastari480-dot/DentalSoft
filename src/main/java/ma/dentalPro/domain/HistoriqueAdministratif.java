package ma.dentalPro.domain;

import java.time.LocalDateTime;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class HistoriqueAdministratif {
    private Long idHistorique;
    private Long idPatient;
    private String action;
    private String details;
    private String auteurRole;
    private LocalDateTime dateAction;
}