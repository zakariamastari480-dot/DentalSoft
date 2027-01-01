package ma.dentalPro.domain;

import java.util.UUID;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Antecedent {

    private Long idAntecedent;
    private Long idDossier;

    @Builder.Default
    private String code = genererCodeAutomatique();

    private TypeAntecedent type;
    private String libelle;
    private String description;

    @Builder.Default
    private String priorite = "MOYENNE";

    @Builder.Default
    private boolean actif = true;

    public Antecedent(Long idAntecedent, Long idDossier, TypeAntecedent type, String description) {
        this.idAntecedent = idAntecedent;
        this.idDossier = idDossier;
        this.code = genererCodeAutomatique();
        this.type = type;
        this.libelle = description;
        this.description = description;
        this.priorite = "MOYENNE";
        this.actif = true;
    }

    public String getLibelleAffichage() {
        if (libelle != null && !libelle.isBlank()) {
            return libelle;
        }
        return description == null ? "" : description;
    }

    public static String genererCodeAutomatique() {
        return "ANT-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase();
    }
}