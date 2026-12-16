package ma.dentalPro.domain; // بدليها على حساب الباكيج الحقيقي ديالك

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Objects;

public class Medicament {
    private Long id;
    private String nom;
    private String forme;
    private String dosage;
    private int quantiteStock;
    private BigDecimal prix;
    private LocalDate dateExpiration;
    private Long fournisseurId;
    private Fournisseur fournisseur;

    public Medicament() {
    }

    public Medicament(Long id, String nom, String forme, String dosage, int quantiteStock,
                      BigDecimal prix, LocalDate dateExpiration, Long fournisseurId) {
        this.id = id;
        this.nom = nom;
        this.forme = forme;
        this.dosage = dosage;
        this.quantiteStock = quantiteStock;
        this.prix = prix;
        this.dateExpiration = dateExpiration;
        this.fournisseurId = fournisseurId;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getNom() {
        return nom;
    }

    public void setNom(String nom) {
        this.nom = nom;
    }

    public String getForme() {
        return forme;
    }

    public void setForme(String forme) {
        this.forme = forme;
    }

    public String getDosage() {
        return dosage;
    }

    public void setDosage(String dosage) {
        this.dosage = dosage;
    }

    public int getQuantiteStock() {
        return quantiteStock;
    }

    public void setQuantiteStock(int quantiteStock) {
        this.quantiteStock = quantiteStock;
    }

    public BigDecimal getPrix() {
        return prix;
    }

    public void setPrix(BigDecimal prix) {
        this.prix = prix;
    }

    public LocalDate getDateExpiration() {
        return dateExpiration;
    }

    public void setDateExpiration(LocalDate dateExpiration) {
        this.dateExpiration = dateExpiration;
    }

    public Long getFournisseurId() {
        return fournisseurId;
    }

    public void setFournisseurId(Long fournisseurId) {
        this.fournisseurId = fournisseurId;
    }

    public Fournisseur getFournisseur() {
        return fournisseur;
    }

    public void setFournisseur(Fournisseur fournisseur) {
        this.fournisseur = fournisseur;
        if (fournisseur != null) {
            this.fournisseurId = fournisseur.getId();
        }
    }

    @Override
    public String toString() {
        return dosage != null && !dosage.isBlank() ? nom + " (" + dosage + ")" : nom;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Medicament that)) return false;
        return Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}