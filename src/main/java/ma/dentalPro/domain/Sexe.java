package ma.dentalPro.domain;

public enum Sexe {
    HOMME("Homme"), FEMME("Femme");

    private final String libelle;

    Sexe(String libelle) {
        this.libelle = libelle;
    }

    @Override
    public String toString() {
        return libelle;
    }
}