package ma.dentalPro.service.api.rdv;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import ma.dentalPro.domain.enums.StatutRDV;
import ma.dentalPro.domain.rdv.Indisponibilite;
import ma.dentalPro.domain.rdv.RDV;

public interface RdvService {
    RDV planifierRdv(Long idPatient, Long idMedecin, LocalDateTime dateHeure);
    default RDV planifierRdv(Long idPatient, Long idMedecin, LocalDateTime dateHeureDebut, LocalDateTime dateHeureFin) {
        return planifierRdv(idPatient, idMedecin, dateHeureDebut);
    }
    default RDV planifierRdv(Long idPatient, Long idMedecin, LocalDateTime dateHeureDebut, LocalDateTime dateHeureFin, String motif) {
        return planifierRdv(idPatient, idMedecin, dateHeureDebut, dateHeureFin);
    }
    RDV replanifierRdv(Long idRdv, LocalDateTime nouvelleDateHeure);
    default RDV replanifierRdv(Long idRdv, LocalDateTime nouvelleDateDebut, LocalDateTime nouvelleDateFin) {
        return replanifierRdv(idRdv, nouvelleDateDebut);
    }
    List<RDV> consulterAgendaMedecinParJour(Long idMedecin, LocalDate date);
    List<RDV> consulterFileAttente(LocalDate date);
    default List<RDV> consulterRdvAttendusJour(LocalDate date) {
        return List.of();
    }
    default List<RDV> consulterEnCoursJour(LocalDate date) {
        return List.of();
    }
    default List<RDV> consulterSuiviFileJour(LocalDate date) {
        return consulterFileAttente(date);
    }
    List<RDV> consulterRdvParPatient(Long idPatient);
    boolean marquerArrive(Long idRdv);
    boolean changerStatut(Long idRdv, StatutRDV nouveauStatut);
    boolean annulerRdv(Long idRdv);

    Indisponibilite declarerIndisponibilite(Long idMedecin, LocalDateTime debut, LocalDateTime fin, String motif);
    List<Indisponibilite> consulterIndisponibilites(Long idMedecin, LocalDate date);
    boolean supprimerIndisponibilite(Long idIndispo);
}
