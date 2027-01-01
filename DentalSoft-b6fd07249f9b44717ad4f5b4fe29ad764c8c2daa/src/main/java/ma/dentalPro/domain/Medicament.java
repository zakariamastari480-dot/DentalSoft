package ma.dentalPro.domain;

public class Medicament {
    private Long idMedicament;
    private String nomCommercial;
    private String molecule;
    private String dosage;
    private String forme;
    private boolean actif;

    public Medicament() {
    }

    public Medicament(Long idMedicament, String nomCommercial, String molecule, String dosage, String forme, boolean actif) {
        this.idMedicament = idMedicament;
        this.nomCommercial = nomCommercial;
        this.molecule = molecule;
        this.dosage = dosage;
        this.forme = forme;
        this.actif = actif;
    }

    public Long getIdMedicament() {
        return idMedicament;
    }

    public void setIdMedicament(Long idMedicament) {
        this.idMedicament = idMedicament;
    }

    public String getNomCommercial() {
        return nomCommercial;
    }

    public void setNomCommercial(String nomCommercial) {
        this.nomCommercial = nomCommercial;
    }

    public String getMolecule() {
        return molecule;
    }

    public void setMolecule(String molecule) {
        this.molecule = molecule;
    }

    public String getDosage() {
        return dosage;
    }

    public void setDosage(String dosage) {
        this.dosage = dosage;
    }

    public String getForme() {
        return forme;
    }

    public void setForme(String forme) {
        this.forme = forme;
    }

    public boolean isActif() {
        return actif;
    }

    public void setActif(boolean actif) {
        this.actif = actif;
    }
}