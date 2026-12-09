package ma.dentalPro.domain;



public enum GroupeSanguin {
    INCONNU("Inconnu"),
    A_POSITIF("A+"),
    A_NEGATIF("A-"),
    B_POSITIF("B+"),
    B_NEGATIF("B-"),
    AB_POSITIF("AB+"),
    AB_NEGATIF("AB-"),
    O_POSITIF("O+"),
    O_NEGATIF("O-");

    private final String libelle;

    GroupeSanguin(String libelle) {
        this.libelle = libelle;
    }

    public String getLibelle() {
        return libelle;
    }

    /** Affichage dans les ComboBox et les tableaux (A+, O-...). */
    @Override
    public String toString() {
        return libelle;
    }
}