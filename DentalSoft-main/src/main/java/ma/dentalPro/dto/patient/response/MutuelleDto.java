package ma.dentalPro.dto.patient.response;

import java.math.BigDecimal;

/** Mutuelle présentable dans une liste, un formulaire ou une liste déroulante. */
public record MutuelleDto(
        Long id,
        String nom,
        String code,
        BigDecimal tauxCouverture
) {
    /** Texte affiché dans les listes déroulantes. */
    public String libelle() {
        return nom + " (" + (tauxCouverture == null ? "0" : tauxCouverture.stripTrailingZeros().toPlainString()) + " %)";
    }
}
