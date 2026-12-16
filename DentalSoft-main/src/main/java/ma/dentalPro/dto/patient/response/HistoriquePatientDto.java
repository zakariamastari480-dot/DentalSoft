package ma.dentalPro.dto.patient.response;

import java.time.LocalDateTime;
import ma.dentalPro.domain.enums.TypeActionPatient;

/** Ligne de l'historique administratif d'un patient (aucune donnée clinique). */
public record HistoriquePatientDto(
        Long id,
        Long idPatient,
        TypeActionPatient action,
        String description,
        String utilisateur,
        LocalDateTime dateAction
) { }
