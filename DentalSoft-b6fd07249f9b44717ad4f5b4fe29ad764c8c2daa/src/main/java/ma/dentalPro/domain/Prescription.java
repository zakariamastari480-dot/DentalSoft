package ma.dentalPro.domain;

public class Prescription {
    private Long id;
    private Long ordonnanceId;
    private Long medicamentId;
    private String posologie;
    private int dureeJours;
    private int quantite;

    public Prescription() {
    }

    public Prescription(Long id, Long ordonnanceId, Long medicamentId, String posologie, int dureeJours, int quantite) {
        this.id = id;
        this.ordonnanceId = ordonnanceId;
        this.medicamentId = medicamentId;
        this.posologie = posologie;
        this.dureeJours = dureeJours;
        this.quantite = quantite;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getOrdonnanceId() {
        return ordonnanceId;
    }

    public void setOrdonnanceId(Long ordonnanceId) {
        this.ordonnanceId = ordonnanceId;
    }

    public Long getMedicamentId() {
        return medicamentId;
    }

    public void setMedicamentId(Long medicamentId) {
        this.medicamentId = medicamentId;
    }

    public String getPosologie() {
        return posologie;
    }

    public void setPosologie(String posologie) {
        this.posologie = posologie;
    }

    public int getDureeJours() {
        return dureeJours;
    }

    public void setDureeJours(int dureeJours) {
        this.dureeJours = dureeJours;
    }

    public int getQuantite() {
        return quantite;
    }

    public void setQuantite(int quantite) {
        this.quantite = quantite;
    }
}