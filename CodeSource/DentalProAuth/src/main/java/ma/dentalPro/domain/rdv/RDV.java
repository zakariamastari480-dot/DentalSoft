package ma.dentalPro.domain.rdv;

import java.time.LocalDateTime;
import java.util.Objects;
import ma.dentalPro.domain.enums.StatutRDV;

public class RDV {
    private Long idRdv;
    private LocalDateTime dateHeure;
    private StatutRDV statut;
    private Long idPatient;
    private Long idMedecin;

    public RDV() {
        this.statut = StatutRDV.CONFIRME;
    }

    public RDV(Long idRdv, LocalDateTime dateHeure, StatutRDV statut, Long idPatient, Long idMedecin) {
        this.idRdv = idRdv;
        this.dateHeure = dateHeure;
        this.statut = statut != null ? statut : StatutRDV.CONFIRME;
        this.idPatient = idPatient;
        this.idMedecin = idMedecin;
    }

    public boolean estActif() {
        return statut != StatutRDV.ANNULE && statut != StatutRDV.ABSENT;
    }

    public boolean estEnFileAttente() {
        return statut == StatutRDV.ARRIVE;
    }

    public Long getIdRdv() { return idRdv; }
    public void setIdRdv(Long idRdv) { this.idRdv = idRdv; }

    public LocalDateTime getDateHeure() { return dateHeure; }
    public void setDateHeure(LocalDateTime dateHeure) { this.dateHeure = dateHeure; }

    public StatutRDV getStatut() { return statut; }
    public void setStatut(StatutRDV statut) { this.statut = statut; }

    public Long getIdPatient() { return idPatient; }
    public void setIdPatient(Long idPatient) { this.idPatient = idPatient; }

    public Long getIdMedecin() { return idMedecin; }
    public void setIdMedecin(Long idMedecin) { this.idMedecin = idMedecin; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof RDV rdv)) return false;
        return Objects.equals(idRdv, rdv.idRdv);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(idRdv);
    }
}