package ma.dentalPro.repository.api.rdv;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import ma.dentalPro.domain.enums.StatutRDV;
import ma.dentalPro.domain.rdv.RDV;

public interface RdvDao {
    Optional<RDV> findById(Long idRdv);
    List<RDV> findByPatientId(Long idPatient);
    List<RDV> findByMedecinAndPeriod(Long idMedecin, LocalDateTime debut, LocalDateTime fin);
    List<RDV> findFileAttenteByDate(LocalDateTime debutJour, LocalDateTime finJour);
    default List<RDV> findAttendusByDate(LocalDateTime debutJour, LocalDateTime finJour) {
        return List.of();
    }
    default List<RDV> findEnCoursByDate(LocalDateTime debutJour, LocalDateTime finJour) {
        return List.of();
    }
    default List<RDV> findSuiviJourByDate(LocalDateTime debutJour, LocalDateTime finJour) {
        return findFileAttenteByDate(debutJour, finJour);
    }
    boolean existsAtSameDateHeure(Long idMedecin, LocalDateTime dateHeure, Long excludeRdvId);
    default boolean existsOverlapping(Long idMedecin, LocalDateTime debut, LocalDateTime fin, Long excludeRdvId) {
        return existsAtSameDateHeure(idMedecin, debut, excludeRdvId);
    }
    default boolean isPatientArchived(Long idPatient) {
        return false;
    }
    default boolean patientExists(Long idPatient) {
        return true;
    }
    RDV save(RDV rdv);
    RDV update(RDV rdv);
    boolean updateStatut(Long idRdv, StatutRDV statut);
    boolean deleteById(Long idRdv);
}
