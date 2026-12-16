package ma.dentalPro.domain.enums;

/** Niveau de risque d'un antécédent pour un dossier médical précis (BF-13). */
public enum NiveauRisque {
    FAIBLE("Faible"),
    MODERE("Modéré"),
    ELEVE("Élevé"),
    CRITIQUE("Critique");

    private final String libelle;

    NiveauRisque(String libelle) { this.libelle = libelle; }

    public String libelle() { return libelle; }

    /** Lit la valeur stockée en base ; retourne null si elle est vide ou inconnue. */
    public static NiveauRisque fromDb(String valeur) {
        if (valeur == null || valeur.isBlank()) return null;
        try {
            return NiveauRisque.valueOf(valeur.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}