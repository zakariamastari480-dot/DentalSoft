package ma.dentalPro.domain.ordonnances;

import java.time.LocalDate;
import java.util.Objects;

public class Certificat {
    private Long id;
    private Long patientId;
    private Long medecinId;
    private Long dossierMedicalId;
    private LocalDate dateDebut;
    private LocalDate dateFin;
    private int dureeJours;
    private String motif;
    private String observations;

    public Certificat() {
    }

    public Certificat(Long id, Long patientId, Long medecinId, Long dossierMedicalId,
                      LocalDate dateDebut, LocalDate dateFin, int dureeJours,
                      String motif, String observations) {
        this.id = id;
        this.patientId = patientId;
        this.medecinId = medecinId;
        this.dossierMedicalId = dossierMedicalId;
        this.dateDebut = dateDebut;
        this.dateFin = dateFin;
        this.dureeJours = dureeJours;
        this.motif = motif;
        this.observations = observations;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getPatientId() {
        return patientId;
    }

    public void setPatientId(Long patientId) {
        this.patientId = patientId;
    }

    public Long getMedecinId() {
        return medecinId;
    }

    public void setMedecinId(Long medecinId) {
        this.medecinId = medecinId;
    }

    public Long getDossierMedicalId() {
        return dossierMedicalId;
    }

    public void setDossierMedicalId(Long dossierMedicalId) {
        this.dossierMedicalId = dossierMedicalId;
    }

    public LocalDate getDateDebut() {
        return dateDebut;
    }

    public void setDateDebut(LocalDate dateDebut) {
        this.dateDebut = dateDebut;
    }

    public LocalDate getDateFin() {
        return dateFin;
    }

    public void setDateFin(LocalDate dateFin) {
        this.dateFin = dateFin;
    }

    public int getDureeJours() {
        return dureeJours;
    }

    public void setDureeJours(int dureeJours) {
        this.dureeJours = dureeJours;
    }

    public String getMotif() {
        return motif;
    }

    public void setMotif(String motif) {
        this.motif = motif;
    }

    public String getObservations() {
        return observations;
    }

    public void setObservations(String observations) {
        this.observations = observations;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Certificat that)) return false;
        return Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    @Override
    public String toString() {
        return "Certificat{" +
                "id=" + id +
                ", patientId=" + patientId +
                ", medecinId=" + medecinId +
                ", dossierMedicalId=" + dossierMedicalId +
                ", dateDebut=" + dateDebut +
                ", dateFin=" + dateFin +
                ", dureeJours=" + dureeJours +
                ", motif='" + motif + '\'' +
                ", observations='" + observations + '\'' +
                '}';
    }
}