package ma.dentalPro.domain.patient;

import java.time.LocalDateTime;
import ma.dentalPro.domain.enums.TypeDocument;

/**
 * Document ou radio archivé dans un dossier médical (table documents).
 * Le fichier est stocké sur disque ; {@code cheminFichier} est son chemin
 * relatif au dossier de stockage configuré.
 */
public class Document {

    private Long idDocument;
    private Long idDossier;
    private String titre;
    private TypeDocument type;
    private String cheminFichier;
    private LocalDateTime dateAjout;

    public Document() { }

    public Document(Long idDossier, String titre, TypeDocument type, String cheminFichier) {
        this.idDossier = idDossier;
        this.titre = titre;
        this.type = type;
        this.cheminFichier = cheminFichier;
        this.dateAjout = LocalDateTime.now();
    }

    public Long getIdDocument() { return idDocument; }
    public void setIdDocument(Long idDocument) { this.idDocument = idDocument; }
    public Long getIdDossier() { return idDossier; }
    public void setIdDossier(Long idDossier) { this.idDossier = idDossier; }
    public String getTitre() { return titre; }
    public void setTitre(String titre) { this.titre = titre; }
    public TypeDocument getType() { return type; }
    public void setType(TypeDocument type) { this.type = type; }
    public String getCheminFichier() { return cheminFichier; }
    public void setCheminFichier(String cheminFichier) { this.cheminFichier = cheminFichier; }
    public LocalDateTime getDateAjout() { return dateAjout; }
    public void setDateAjout(LocalDateTime dateAjout) { this.dateAjout = dateAjout; }
}
