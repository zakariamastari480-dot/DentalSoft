package ma.dentalPro.domain;

import java.time.LocalDate;

public class Ordonnance {
    private Long id;
    private LocalDate dateCreation;
    private Long dossierMedicalId;
    private String remarques;

    public Ordonnance() {
    }

    public Ordonnance(Long id, LocalDate dateCreation, Long dossierMedicalId, String remarques) {
        this.id = id;
        this.dateCreation = dateCreation;
        this.dossierMedicalId = dossierMedicalId;
        this.remarques = remarques;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public LocalDate getDateCreation() {
        return dateCreation;
    }

    public void setDateCreation(LocalDate dateCreation) {
        this.dateCreation = dateCreation;
    }

    public Long getDossierMedicalId() {
        return dossierMedicalId;
    }

    public void setDossierMedicalId(Long dossierMedicalId) {
        this.dossierMedicalId = dossierMedicalId;
    }

    public String getRemarques() {
        return remarques;
    }

    public void setRemarques(String remarques) {
        this.remarques = remarques;
    }
}