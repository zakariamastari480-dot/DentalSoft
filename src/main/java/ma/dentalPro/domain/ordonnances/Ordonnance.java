package ma.dentalPro.domain.ordonnances;

import java.time.LocalDate;
import java.util.Objects;

public class Ordonnance {
    private Long id;
    private Long consultationId;
    private Long medecinId;
    private String reference;
    private LocalDate dateEmission;
    private boolean validee;

    public Ordonnance() {
    }

    public Ordonnance(Long id, Long consultationId, Long medecinId, String reference, LocalDate dateEmission, boolean validee) {
        this.id = id;
        this.consultationId = consultationId;
        this.medecinId = medecinId;
        this.reference = reference;
        this.dateEmission = dateEmission;
        this.validee = validee;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getConsultationId() {
        return consultationId;
    }

    public void setConsultationId(Long consultationId) {
        this.consultationId = consultationId;
    }

    public Long getMedecinId() {
        return medecinId;
    }

    public void setMedecinId(Long medecinId) {
        this.medecinId = medecinId;
    }

    public String getReference() {
        return reference;
    }

    public void setReference(String reference) {
        this.reference = reference;
    }

    public LocalDate getDateEmission() {
        return dateEmission;
    }

    public void setDateEmission(LocalDate dateEmission) {
        this.dateEmission = dateEmission;
    }

    public boolean isValidee() {
        return validee;
    }

    public void setValidee(boolean validee) {
        this.validee = validee;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Ordonnance that)) return false;
        return Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    @Override
    public String toString() {
        return "Ordonnance{" +
                "id=" + id +
                ", consultationId=" + consultationId +
                ", medecinId=" + medecinId +
                ", reference='" + reference + '\'' +
                ", dateEmission=" + dateEmission +
                ", validee=" + validee +
                '}';
    }
}