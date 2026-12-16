package ma.dentalPro.service.patient.impl;

import java.util.List;
import ma.dentalPro.domain.enums.RoleType;
import ma.dentalPro.domain.enums.TypeActionPatient;
import ma.dentalPro.domain.patient.HistoriquePatient;
import ma.dentalPro.dto.patient.response.HistoriquePatientDto;
import ma.dentalPro.repository.api.patient.HistoriquePatientRepo;
import ma.dentalPro.service.patient.api.HistoriquePatientService;
import ma.dentalPro.service.security.authentication.api.AuthService;
import ma.dentalPro.service.shared.exception.ServiceException;

public class HistoriquePatientServiceImpl implements HistoriquePatientService {

    private static final int LIMITE = 500;

    private final HistoriquePatientRepo historiqueRepo;
    private final AuthService authService;

    public HistoriquePatientServiceImpl(HistoriquePatientRepo historiqueRepo, AuthService authService) {
        this.historiqueRepo = historiqueRepo;
        this.authService = authService;
    }

    @Override
    public void enregistrer(Long idPatient, TypeActionPatient action, String description) {
        if (idPatient == null || idPatient <= 0) {
            throw new ServiceException("L'identifiant du patient est obligatoire");
        }
        if (action == null) throw new ServiceException("L'action de l'historique est obligatoire");
        var principal = authService.getCurrentPrincipal();
        var idUtilisateur = principal == null ? null : principal.id();
        historiqueRepo.save(new HistoriquePatient(idPatient, idUtilisateur, action, description));
    }

    @Override
    public List<HistoriquePatientDto> findByPatientId(Long idPatient) {
        if (idPatient == null || idPatient <= 0) {
            throw new ServiceException("L'identifiant du patient est obligatoire");
        }
        var principal = authService.getCurrentPrincipal();
        if (principal == null) throw new ServiceException("Session expirée : reconnectez-vous");
        if (principal.role() != RoleType.MEDECIN && principal.role() != RoleType.SECRETAIRE) {
            throw new ServiceException("L'historique du patient est réservé au médecin et à la secrétaire");
        }
        return historiqueRepo.findByPatientId(idPatient, LIMITE).stream()
                .map(evenement -> new HistoriquePatientDto(
                        evenement.getIdHistorique(), evenement.getIdPatient(), evenement.getAction(),
                        evenement.getDescription(),
                        evenement.getUtilisateurNom() == null || evenement.getUtilisateurNom().isBlank()
                                ? "Système" : evenement.getUtilisateurNom(),
                        evenement.getDateAction()))
                .toList();
    }
}
