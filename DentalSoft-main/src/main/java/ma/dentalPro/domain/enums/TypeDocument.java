package ma.dentalPro.domain.enums;

/** Catégorie d'un document archivé dans le dossier médical (colonne documents.type_document). */
public enum TypeDocument {
    RADIO("Radio"),
    SCANNER("Scanner / imagerie"),
    ANALYSE("Analyse / bilan"),
    ORDONNANCE_EXTERNE("Ordonnance externe"),
    CERTIFICAT("Certificat"),
    ADMINISTRATIF("Document administratif"),
    AUTRE("Autre");

    private final String libelle;

    TypeDocument(String libelle) {
        this.libelle = libelle;
    }

    public String libelle() {
        return libelle;
    }

    /** Relit la valeur stockée en base ; une valeur inconnue devient AUTRE. */
    public static TypeDocument fromCode(String code) {
        if (code == null) return AUTRE;
        try {
            return valueOf(code.trim().toUpperCase());
        } catch (IllegalArgumentException exception) {
            return AUTRE;
        }
    }

    @Override
    public String toString() {
        return libelle;
    }
}
