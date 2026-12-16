package ma.dentalPro.dto.patient.request;

import ma.dentalPro.domain.enums.NiveauRisque;

/** Modification du niveau de risque et du commentaire d'un antécédent de dossier. */
public record DossierAntecedentUpdateRequest(
        Long id,
        NiveauRisque niveauRisque,
        String commentairePatient
) { }