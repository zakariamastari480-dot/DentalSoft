package ma.dentalPro.service.billing;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

public final class MontantsFacturationRules {

    public static final BigDecimal ZERO_MONETAIRE = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);

    private MontantsFacturationRules() {
    }

    public static BigDecimal arrondirMad(BigDecimal montant) {
        Objects.requireNonNull(montant, "Le montant ne peut pas être nul.");
        return montant.setScale(2, RoundingMode.HALF_UP);
    }

    public static BigDecimal validerEtNormaliserPaiement(BigDecimal montantPaiement, BigDecimal resteAPayer) {
        BigDecimal paiement = arrondirMad(montantPaiement);
        BigDecimal reste = arrondirMad(resteAPayer);

        if (paiement.compareTo(ZERO_MONETAIRE) <= 0) {
            throw new IllegalArgumentException("Le montant du paiement doit être strictement positif.");
        }
        if (reste.compareTo(ZERO_MONETAIRE) <= 0) {
            throw new IllegalStateException("Cette facture est déjà soldée (reste à payer : 0,00 MAD).");
        }
        if (paiement.compareTo(reste) > 0) {
            throw new IllegalArgumentException(
                    "Paiement refusé : le montant (" + paiement + " MAD) dépasse le reste à payer (" + reste + " MAD)."
            );
        }
        return paiement;
    }

    public static BigDecimal validerMontantCharge(BigDecimal montantCharge) {
        BigDecimal charge = arrondirMad(montantCharge);
        if (charge.compareTo(ZERO_MONETAIRE) <= 0) {
            throw new IllegalArgumentException("Le montant d'une charge doit être strictement positif.");
        }
        return charge;
    }

    public static BigDecimal calculerResteAPayer(BigDecimal montantTotal, BigDecimal totalPaye) {
        BigDecimal total = (montantTotal == null) ? ZERO_MONETAIRE : arrondirMad(montantTotal);
        BigDecimal paye = (totalPaye == null) ? ZERO_MONETAIRE : arrondirMad(totalPaye);
        BigDecimal reste = total.subtract(paye).setScale(2, RoundingMode.HALF_UP);
        return reste.compareTo(ZERO_MONETAIRE) < 0 ? ZERO_MONETAIRE : reste;
    }

    public static BigDecimal calculerSoldeNet(BigDecimal recettes, BigDecimal charges) {
        BigDecimal rec = (recettes == null) ? ZERO_MONETAIRE : arrondirMad(recettes);
        BigDecimal chg = (charges == null) ? ZERO_MONETAIRE : arrondirMad(charges);
        return rec.subtract(chg).setScale(2, RoundingMode.HALF_UP);
    }
}