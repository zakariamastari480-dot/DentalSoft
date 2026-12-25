package ma.dentalPro.domain;
import java.time.LocalDate;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
@Data @AllArgsConstructor
@NoArgsConstructor @Builder
public class Document {
    private Long idDocument;
    private Long idDossier;
    private TypeDocument type;
    private String nomFichier;
    private String cheminFichier;
    private LocalDate dateAjout;
}
