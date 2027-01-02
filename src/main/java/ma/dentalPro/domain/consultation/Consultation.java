package ma.dentalPro.domain.consultation;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.ToString;
import ma.dentalPro.domain.enums.StatutConsultation;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Consultation {

    private Long idConsultation;
    private Long idDossier;
    private Long idMedecin;
    private Long idRdv;

    @Builder.Default
    private LocalDateTime dateConsultation = LocalDateTime.now();

    private String motif;
    private String observationClinique;
    private String diagnostic;

    @Builder.Default
    private StatutConsultation statut = StatutConsultation.EN_COURS;

    private LocalDateTime dateCloture;

    @Builder.Default
    @ToString.Exclude
    private final List<Intervention> interventions = new ArrayList<>();

    public boolean estCloturee() {
        return statut == StatutConsultation.CLOTUREE;
    }

    public boolean estEnCours() {
        return statut == StatutConsultation.EN_COURS;
    }

    public List<Intervention> getInterventions() {
        return Collections.unmodifiableList(interventions);
    }

    public void ajouterIntervention(Intervention intervention) {
        if (intervention == null) {
            throw new IllegalArgumentException("L'intervention ne peut pas être nulle");
        }
        intervention.setIdConsultation(this.idConsultation);
        interventions.add(intervention);
    }

    public BigDecimal calculerTotalInterventions() {
        return interventions.stream()
                .map(Intervention::getTotalLigne)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Consultation that)) return false;
        return idConsultation != null && Objects.equals(idConsultation, that.idConsultation);
    }

    @Override
    public int hashCode() {
        return Objects.hash(idConsultation);
    }
}