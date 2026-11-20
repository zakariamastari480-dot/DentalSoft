package ma.dentalPro.domain;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

// Java Bean
@Data @AllArgsConstructor
@NoArgsConstructor @Builder
public class Antecedent {



        private Long idAntecedent;
        private Long idDossier;
        private TypeAntecedent type;
        private String description;
    }


