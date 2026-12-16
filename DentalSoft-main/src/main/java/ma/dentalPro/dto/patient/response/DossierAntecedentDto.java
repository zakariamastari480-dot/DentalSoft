package ma.dentalPro.dto.patient.response;

import java.time.LocalDate;
import ma.dentalPro.domain.enums.NiveauRisque;

/** Antécédent d'un dossier médical avec son niveau de risque et son commentaire. */
public record DossierAntecedentDto(
        Long id,
        Long idDossier,
        AntecedentDto antecedent,
        NiveauRisque niveauRisque,
        String commentairePatient,
        LocalDate dateAjout
) { }