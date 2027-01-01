package ma.dentalPro.repository.api.Ordonnances;

import ma.dentalPro.domain.ordonnances.Ordonnance;
import ma.dentalPro.repository.api.CrudRepo;

import java.time.LocalDate;
import java.util.List;

public interface OrdonnanceRepository extends CrudRepo<Ordonnance, Long> {
    List<Ordonnance> findByConsultationId(Long consultationId);
    List<Ordonnance> findByMedecinId(Long medecinId);
    List<Ordonnance> findByDateEmission(LocalDate dateEmission);
}