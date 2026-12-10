package ma.dentalPro.domain.cabinet;

import java.util.Objects;

public class Cabinet {
    private Long idCabinet;
    private String nom;
    private String adresse;

    public Cabinet() {
    }

    public Cabinet(Long idCabinet, String nom, String adresse) {
        this.idCabinet = idCabinet;
        this.nom = nom;
        this.adresse = adresse;
    }

    public Long getIdCabinet() { return idCabinet; }
    public void setIdCabinet(Long idCabinet) { this.idCabinet = idCabinet; }

    public String getNom() { return nom; }
    public void setNom(String nom) { this.nom = nom; }

    public String getAdresse() { return adresse; }
    public void setAdresse(String adresse) { this.adresse = adresse; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Cabinet cabinet)) return false;
        return Objects.equals(idCabinet, cabinet.idCabinet);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(idCabinet);
    }
}