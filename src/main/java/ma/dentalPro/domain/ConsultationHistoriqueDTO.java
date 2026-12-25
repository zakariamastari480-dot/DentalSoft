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
public class ConsultationHistoriqueDTO {
    private Long idConsultation;
    private Long idRdv;
    private LocalDateTime dateConsultation;
    private String statutRdv;
    private String medecinNom;
    /** Renseigné uniquement pour le rôle MEDECIN ; null pour SECRETAIRE. */
    private String diagnostic;
    /** Renseigné uniquement pour le rôle MEDECIN ; null pour SECRETAIRE. */
    private String notes;
}