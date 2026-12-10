package ma.dentalPro.model;

public class Cabinet {
    private Long idCabinet;
    private String nom;
    private String adresse;

    public Cabinet() {
    }

    public Cabinet(String nom, String adresse) {
        this.nom = nom;
        this.adresse = adresse;
    }

    public Cabinet(Long idCabinet, String nom, String adresse) {
        this.idCabinet = idCabinet;
        this.nom = nom;
        this.adresse = adresse;
    }

    public Long getIdCabinet() {
        return idCabinet;
    }

    public void setIdCabinet(Long idCabinet) {
        this.idCabinet = idCabinet;
    }

    public String getNom() {
        return nom;
    }

    public void setNom(String nom) {
        this.nom = nom;
    }

    public String getAdresse() {
        return adresse;
    }

    public void setAdresse(String adresse) {
        this.adresse = adresse;
    }

    @Override
    public String toString() {
        return nom;
    }
}