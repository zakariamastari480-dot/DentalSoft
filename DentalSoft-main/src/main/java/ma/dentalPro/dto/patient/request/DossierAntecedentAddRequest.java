package ma.dentalPro.dto.patient.request;

import ma.dentalPro.domain.enums.NiveauRisque;

public record DossierAntecedentAddRequest(
        Long idPatient, Long idAntecedent,
        NiveauRisque niveauRisque, String commentairePatient) { }