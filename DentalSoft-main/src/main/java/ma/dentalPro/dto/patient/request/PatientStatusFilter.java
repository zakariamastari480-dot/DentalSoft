package ma.dentalPro.dto.patient.request;

/** Filtre de statut utilisé par la recherche et la liste des patients (RG-04). */
public enum PatientStatusFilter {
    ACTIFS("Patients actifs"),
    ARCHIVES("Patients archivés"),
    TOUS("Tous les patients");

    private final String libelle;

    PatientStatusFilter(String libelle) { this.libelle = libelle; }

    public String libelle() { return libelle; }

    /** Indique si un patient archivé ou actif passe ce filtre. */
    public boolean accepte(boolean archive) {
        return switch (this) {
            case ACTIFS -> !archive;
            case ARCHIVES -> archive;
            case TOUS -> true;
        };
    }
}