package ma.dentalPro.domain;

public enum NiveauRisque {
    FAIBLE("Faible"),
    MODERE("Modéré"),
    ELEVE("Élevé"),
    CRITIQUE("Critique");

    private final String libelle;

    NiveauRisque(String libelle) {
        this.libelle = libelle;
    }

    public String getLibelle() {
        return libelle;
    }

    @Override
    public String toString() {
        return libelle;
    }
}