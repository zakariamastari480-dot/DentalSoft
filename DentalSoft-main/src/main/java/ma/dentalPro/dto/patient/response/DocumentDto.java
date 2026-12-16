package ma.dentalPro.dto.patient.response;

import java.time.LocalDateTime;
import ma.dentalPro.domain.enums.TypeDocument;

/** Document affiché dans l'onglet « Documents et radios » du dossier médical. */
public record DocumentDto(
        Long id,
        Long idDossier,
        String titre,
        TypeDocument type,
        String nomFichier,
        LocalDateTime dateAjout,
        boolean fichierDisponible
) { }
