package ma.dentalPro.service.patient.impl;

import lombok.AllArgsConstructor;
import ma.dentalPro.domain.enums.TypeActionPatient;
import ma.dentalPro.dto.patient.mapper.PatientDtoMapper;
import ma.dentalPro.dto.patient.request.PatientCreateRequest;
import ma.dentalPro.dto.patient.response.PatientDetailsDto;
import ma.dentalPro.repository.api.patient.PatientRepo;
import ma.dentalPro.service.patient.api.AntecedentService;
import ma.dentalPro.service.patient.api.DossierMedicalService;
import ma.dentalPro.service.patient.api.HistoriquePatientService;
import ma.dentalPro.service.patient.api.MutuelleService;
import ma.dentalPro.service.patient.api.PatientFormValidator;
import ma.dentalPro.service.patient.api.PatientRegistrationService;
import ma.dentalPro.service.shared.exception.ServiceException;
import ma.dentalPro.service.shared.transaction.JdbcTransactionManager;

/** Crée atomiquement le patient, son dossier initial et ses antécédents. */
@AllArgsConstructor
public class PatientRegistrationServiceImpl implements PatientRegistrationService {

    private final PatientRepo patientRepo;
    private final AntecedentService antecedentService;
    private final MutuelleService mutuelleService;
    private final DossierMedicalService dossierMedicalService;
    private final PatientFormValidator formValidator;
    private final JdbcTransactionManager transactionManager;
    private final HistoriquePatientService historiqueService;
    private final ma.dentalPro.service.shared.security.AccessControl accessControl;

    @Override
    public PatientDetailsDto register(PatientCreateRequest request) {
        accessControl.requirePatientAccess();
        requireValid(formValidator.validate(request));

        return transactionManager.execute(() -> {
            var antecedents = antecedentService.resolveActive(request.antecedentIds());
            var patient = PatientDtoMapper.toPatient(request, antecedents, null);
            patient.affecterMutuelle(mutuelleService.resolve(request.idMutuelle()));
            patientRepo.save(patient);
            dossierMedicalService.createInitialDossier(patient, request.medecinCreateurId());
            antecedentService.replaceForPatient(patient.getIdPatient(), antecedents);
            patient.chargerAntecedents(antecedents);
            historiqueService.enregistrer(patient.getIdPatient(), TypeActionPatient.CREATION,
                    "Fiche patient et dossier médical créés");
            var details = PatientDtoMapper.toDetails(patient);
            return accessControl.canAccessClinicalData()
                    ? details : PatientServiceImpl.sansDonneesCliniques(details);
        });
    }

    private void requireValid(java.util.Map<String, String> errors) {
        if (!errors.isEmpty()) throw new ServiceException(String.join(" | ", errors.values()));
    }
}
