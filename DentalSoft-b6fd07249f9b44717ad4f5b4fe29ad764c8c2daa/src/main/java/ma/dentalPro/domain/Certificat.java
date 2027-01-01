package ma.dentalPro.domain;

import java.time.LocalDate;

public class Certificat {
    private Long id;
    private LocalDate dateEmission;
    private int dureeReposJours;
    private String motif;
    private Long dossierMedicalId;

    public Certificat() {
    }

    public Certificat(Long id, LocalDate dateEmission, int dureeReposJours, String motif, Long dossierMedicalId) {
        this.id = id;
        this.dateEmission = dateEmission;
        this.dureeReposJours = dureeReposJours;
        this.motif = motif;
        this.dossierMedicalId = dossierMedicalId;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public LocalDate getDateEmission() {
        return dateEmission;
    }

    public void setDateEmission(LocalDate dateEmission) {
        this.dateEmission = dateEmission;
    }

    public int getDureeReposJours() {
        return dureeReposJours;
    }

    public void setDureeReposJours(int dureeReposJours) {
        this.dureeReposJours = dureeReposJours;
    }

    public String getMotif() {
        return motif;
    }

    public void setMotif(String motif) {
        this.motif = motif;
    }

    public Long getDossierMedicalId() {
        return dossierMedicalId;
    }

    public void setDossierMedicalId(Long dossierMedicalId) {
        this.dossierMedicalId = dossierMedicalId;
    }
}