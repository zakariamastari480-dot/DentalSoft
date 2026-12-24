package ma.dentalPro.domain.consultation;

import java.util.Objects;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import ma.dentalPro.domain.enums.EtatDent;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Dent {

    private Long idDent;
    private Long idDossier;
    private Integer codeFdi;
    private String nom;

    @Builder.Default
    private EtatDent etat = EtatDent.SAINE;

    private String remarque;

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Dent dent)) return false;
        return idDent != null && Objects.equals(idDent, dent.idDent);
    }

    @Override
    public int hashCode() {
        return Objects.hash(idDent);
    }
}