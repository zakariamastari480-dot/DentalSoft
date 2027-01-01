package ma.dentalPro.domain.ordonnances;

import java.util.Objects;

public class Prescription {
    private Long id;
    private Long ordonnanceId;
    private Long medicamentId;
    private String posologie;
    private String duree;
    private String instructions;
    private int quantite;

    public Prescription() {
    }

    public Prescription(Long id, Long ordonnanceId, Long medicamentId, String posologie, String duree, String instructions, int quantite) {
        this.id = id;
        this.ordonnanceId = ordonnanceId;
        this.medicamentId = medicamentId;
        this.posologie = posologie;
        this.duree = duree;
        this.instructions = instructions;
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

    public String getDuree() {
        return duree;
    }

    public void setDuree(String duree) {
        this.duree = duree;
    }

    public String getInstructions() {
        return instructions;
    }

    public void setInstructions(String instructions) {
        this.instructions = instructions;
    }

    public int getQuantite() {
        return quantite;
    }

    public void setQuantite(int quantite) {
        this.quantite = quantite;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Prescription that)) return false;
        return Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    @Override
    public String toString() {
        return "Prescription{" +
                "id=" + id +
                ", ordonnanceId=" + ordonnanceId +
                ", medicamentId=" + medicamentId +
                ", posologie='" + posologie + '\'' +
                ", duree='" + duree + '\'' +
                ", instructions='" + instructions + '\'' +
                ", quantite=" + quantite +
                '}';
    }
}