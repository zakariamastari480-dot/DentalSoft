package ma.dentalPro.service.api.rdv;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import ma.dentalPro.domain.enums.StatutRDV;
import ma.dentalPro.domain.rdv.Indisponibilite;
import ma.dentalPro.domain.rdv.RDV;

public interface RdvService {
    RDV planifierRdv(Long idPatient, Long idMedecin, LocalDateTime dateHeure);
    RDV replanifierRdv(Long idRdv, LocalDateTime nouvelleDateHeure);
    List<RDV> consulterAgendaMedecinParJour(Long idMedecin, LocalDate date);
    List<RDV> consulterFileAttente(LocalDate date);
    boolean marquerArrive(Long idRdv);
    boolean changerStatut(Long idRdv, StatutRDV nouveauStatut);
    boolean annulerRdv(Long idRdv);

    Indisponibilite declarerIndisponibilite(Long idMedecin, LocalDateTime debut, LocalDateTime fin, String motif);
    List<Indisponibilite> consulterIndisponibilites(Long idMedecin, LocalDate date);
    boolean supprimerIndisponibilite(Long idIndispo);
}