package ma.dentalPro.domain.enums;

/** Nature d'un événement de l'historique administratif d'un patient. */
public enum TypeActionPatient {
    CREATION("Création du patient"),
    MODIFICATION("Modification de la fiche"),
    ARCHIVAGE("Archivage"),
    DESARCHIVAGE("Désarchivage"),
    DOCUMENT_AJOUTE("Document ajouté"),
    DOCUMENT_SUPPRIME("Document supprimé"),
    ANTECEDENT_AJOUTE("Antécédent ajouté"),
    ANTECEDENT_MODIFIE("Antécédent modifié");

    private final String libelle;

    TypeActionPatient(String libelle) {
        this.libelle = libelle;
    }

    public String libelle() {
        return libelle;
    }

    /** Relit la valeur stockée en base ; une valeur inconnue est affichée telle quelle via MODIFICATION. */
    public static TypeActionPatient fromCode(String code) {
        if (code == null) return MODIFICATION;
        try {
            return valueOf(code.trim().toUpperCase());
        } catch (IllegalArgumentException exception) {
            return MODIFICATION;
        }
    }

    @Override
    public String toString() {
        return libelle;
    }
}
