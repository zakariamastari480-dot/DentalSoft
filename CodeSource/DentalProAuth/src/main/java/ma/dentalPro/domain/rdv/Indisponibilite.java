package ma.dentalPro.domain.rdv;

import java.time.LocalDateTime;
import java.util.Objects;

public class Indisponibilite {
    private Long idIndispo;
    private Long idMedecin;
    private LocalDateTime dateDebut;
    private LocalDateTime dateFin;
    private String motif;

    public Indisponibilite() {
    }

    public Indisponibilite(Long idIndispo, Long idMedecin, LocalDateTime dateDebut, LocalDateTime dateFin, String motif) {
        this.idIndispo = idIndispo;
        this.idMedecin = idMedecin;
        this.dateDebut = dateDebut;
        this.dateFin = dateFin;
        this.motif = motif;
    }

    public boolean chevauche(LocalDateTime debut, LocalDateTime fin) {
        if (dateDebut == null || dateFin == null || debut == null || fin == null) {
            return false;
        }
        return dateDebut.isBefore(fin) && dateFin.isAfter(debut);
    }

    public Long getIdIndispo() { return idIndispo; }
    public void setIdIndispo(Long idIndispo) { this.idIndispo = idIndispo; }

    public Long getIdMedecin() { return idMedecin; }
    public void setIdMedecin(Long idMedecin) { this.idMedecin = idMedecin; }

    public LocalDateTime getDateDebut() { return dateDebut; }
    public void setDateDebut(LocalDateTime dateDebut) { this.dateDebut = dateDebut; }

    public LocalDateTime getDateFin() { return dateFin; }
    public void setDateFin(LocalDateTime dateFin) { this.dateFin = dateFin; }

    public String getMotif() { return motif; }
    public void setMotif(String motif) { this.motif = motif; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Indisponibilite that)) return false;
        return Objects.equals(idIndispo, that.idIndispo);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(idIndispo);
    }
}