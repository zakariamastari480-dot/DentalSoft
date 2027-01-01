package ma.dentalPro.ui.modules.patient.controller.impl;

import java.util.List;
import java.util.Objects;
import ma.dentalPro.domain.Certificat;
import ma.dentalPro.domain.Medicament;
import ma.dentalPro.domain.Ordonnance;
import ma.dentalPro.domain.Prescription;
import ma.dentalPro.dto.patient.request.DossierMedicalUpdateRequest;
import ma.dentalPro.dto.patient.request.PatientCreateRequest;
import ma.dentalPro.dto.patient.request.PatientGroupField;
import ma.dentalPro.dto.patient.request.PatientSortField;
import ma.dentalPro.dto.patient.request.PatientUpdateRequest;
import ma.dentalPro.dto.patient.request.SortDirection;
import ma.dentalPro.dto.patient.response.AntecedentDto;
import ma.dentalPro.dto.patient.response.DossierMedicalDto;
import ma.dentalPro.dto.patient.response.PatientDetailsDto;
import ma.dentalPro.dto.patient.response.PatientPageDto;
import ma.dentalPro.dto.patient.response.PatientSummaryDto;
import ma.dentalPro.dto.security.authentication.UserPrincipal;
import ma.dentalPro.service.impl.CertificatServiceImpl;
import ma.dentalPro.service.impl.MedicamentServiceImpl;
import ma.dentalPro.service.impl.OrdonnanceServiceImpl;
import ma.dentalPro.service.patient.api.AntecedentService;
import ma.dentalPro.service.patient.api.DossierMedicalService;
import ma.dentalPro.service.patient.api.PatientRegistrationService;
import ma.dentalPro.service.patient.api.PatientService;
import ma.dentalPro.ui.modules.patient.controller.api.PatientController;
import ma.dentalPro.ui.modules.patient.view.PatientWorkspaceFrame;

public class PatientControllerImpl implements PatientController {

    private final PatientService service;
    private final PatientRegistrationService registrationService;
    private final AntecedentService antecedentService;
    private final DossierMedicalService dossierMedicalService;

    private final OrdonnanceServiceImpl ordonnanceService;
    private final CertificatServiceImpl certificatService;
    private final MedicamentServiceImpl medicamentService;

    public PatientControllerImpl(
            PatientService service,
            PatientRegistrationService registrationService,
            AntecedentService antecedentService,
            DossierMedicalService dossierMedicalService
    ) {
        this(service, registrationService, antecedentService, dossierMedicalService,
                null, null, null);
    }

    public PatientControllerImpl(
            PatientService service,
            PatientRegistrationService registrationService,
            AntecedentService antecedentService,
            DossierMedicalService dossierMedicalService,
            OrdonnanceServiceImpl ordonnanceService,
            CertificatServiceImpl certificatService,
            MedicamentServiceImpl medicamentService
    ) {
        this.service = Objects.requireNonNull(service);
        this.registrationService = Objects.requireNonNull(registrationService);
        this.antecedentService = Objects.requireNonNull(antecedentService);
        this.dossierMedicalService = Objects.requireNonNull(dossierMedicalService);
        this.ordonnanceService = ordonnanceService;
        this.certificatService = certificatService;
        this.medicamentService = medicamentService;
    }

    @Override
    public void getAllPatients() {
        System.out.println("Call for Patient Controller to show result in console");
        var result = service.getPatientsSortedByName();
        result.forEach(patient ->
                System.out.println("- Patient : " + patient.nomComplet()
                        + " agé de " + patient.age() + " ans"
                        + " | dossier : " + patient.numeroDossier()));
    }

    @Override
    public void showPatients(UserPrincipal principal) {
        if (principal == null) throw new IllegalArgumentException("La session utilisateur est obligatoire");
        javax.swing.SwingUtilities.invokeLater(() ->
                new PatientWorkspaceFrame(this, principal).setVisible(true));
    }

    @Override
    public PatientPageDto loadPage(int page, String recherche) {
        return service.findPage(page, 10, recherche);
    }

    @Override
    public PatientPageDto loadPage(int page, String recherche,
                                   PatientSortField sortField,
                                   SortDirection direction,
                                   PatientGroupField groupField) {
        return service.findPage(page, 10, recherche, sortField, direction, groupField);
    }

    @Override
    public PatientDetailsDto findById(Long idPatient) {
        return service.findById(idPatient);
    }

    @Override
    public PatientDetailsDto save(PatientCreateRequest request) {
        return registrationService.register(request);
    }

    @Override
    public PatientDetailsDto update(PatientUpdateRequest request) {
        return service.update(request);
    }

    @Override
    public boolean delete(Long idPatient) {
        return service.deleteById(idPatient);
    }

    @Override
    public List<PatientSummaryDto> findByNomLike(String nom) {
        return service.findByNomLike(nom);
    }

    @Override
    public List<AntecedentDto> getAntecedentsDisponibles() {
        return antecedentService.findAvailable();
    }

    @Override
    public List<AntecedentDto> getAllAntecedents() {
        return antecedentService.findAll();
    }

    @Override
    public AntecedentDto saveAntecedent(AntecedentDto antecedent) {
        return antecedentService.save(antecedent);
    }

    @Override
    public boolean updateAntecedent(AntecedentDto antecedent) {
        return antecedentService.update(antecedent);
    }

    @Override
    public boolean deleteAntecedent(Long idAntecedent) {
        return antecedentService.deleteById(idAntecedent);
    }

    @Override
    public DossierMedicalDto getDossierMedical(Long idPatient) {
        return dossierMedicalService.findByPatientId(idPatient);
    }

    @Override
    public boolean updateDossierMedical(DossierMedicalUpdateRequest request) {
        return dossierMedicalService.update(request);
    }

    public List<Ordonnance> getOrdonnancesByDossier(Long dossierId) {
        if (ordonnanceService == null || dossierId == null) return List.of();
        List<Ordonnance> byPatient = invokeOrdonnanceByPatient(dossierId);
        if (!byPatient.isEmpty()) {
            return byPatient;
        }
        return invokeListMethod(
                ordonnanceService,
                "findAll", "listerTous", "getAll", "findAllOrdonnances", "listerOrdonnances"
        ).stream()
                .map(Ordonnance.class::cast)
                .toList();
    }

    public Ordonnance createOrdonnance(Ordonnance ordonnance) {
        if (ordonnanceService == null) {
            throw new IllegalStateException("OrdonnanceService non initialisé");
        }
        return (Ordonnance) invokeSingleArgMethod(
                ordonnanceService,
                ordonnance,
                "createOrdonnance", "save", "saveOrdonnance", "create", "ajouterOrdonnance"
        );
    }

    public List<Certificat> getCertificatsByDossier(Long dossierId) {
        if (certificatService == null || dossierId == null) return List.of();
        List<Certificat> byPatient = invokeCertificatByPatient(dossierId);
        if (!byPatient.isEmpty()) {
            return byPatient;
        }
        return invokeListMethod(
                certificatService,
                "findAll", "listerTous", "getAll", "findAllCertificats", "listerCertificats"
        ).stream()
                .map(Certificat.class::cast)
                .toList();
    }

    public Certificat createCertificat(Certificat certificat) {
        if (certificatService == null) {
            throw new IllegalStateException("CertificatService non initialisé");
        }
        return (Certificat) invokeSingleArgMethod(
                certificatService,
                certificat,
                "createCertificat", "save", "saveCertificat", "create", "ajouterCertificat"
        );
    }

    @SuppressWarnings("unchecked")
    public List<Prescription> getPrescriptionsByOrdonnance(Long ordonnanceId) {
        if (ordonnanceService == null || ordonnanceId == null) return List.of();
        Object res = tryInvokeSingleArgMethod(
                ordonnanceService,
                ordonnanceId,
                "getPrescriptionsByOrdonnance", "findPrescriptionsByOrdonnance", "listerPrescriptions"
        );
        return res instanceof List<?> list ? (List<Prescription>) list : List.of();
    }

    public Prescription addPrescription(Prescription prescription) {
        if (ordonnanceService == null) {
            throw new IllegalStateException("OrdonnanceService non initialisé");
        }
        return (Prescription) invokeSingleArgMethod(
                ordonnanceService,
                prescription,
                "addPrescription", "savePrescription", "ajouterPrescription", "createPrescription"
        );
    }

    public List<Medicament> getAllMedicaments() {
        if (medicamentService == null) return List.of();
        return invokeListMethod(
                medicamentService,
                "findAll", "listerTous", "getAll", "findAllMedicaments", "listerMedicaments"
        ).stream()
                .map(Medicament.class::cast)
                .toList();
    }

    @SuppressWarnings("unchecked")
    private List<Ordonnance> invokeOrdonnanceByPatient(Long id) {
        Object res = tryInvokeSingleArgMethod(
                ordonnanceService,
                id,
                "getOrdonnancesByPatient", "findByPatientId", "findByDossierId"
        );
        return res instanceof List<?> list ? (List<Ordonnance>) list : List.of();
    }

    @SuppressWarnings("unchecked")
    private List<Certificat> invokeCertificatByPatient(Long id) {
        Object res = tryInvokeSingleArgMethod(
                certificatService,
                id,
                "getCertificatsByPatient", "findByPatientId", "findByDossierId"
        );
        return res instanceof List<?> list ? (List<Certificat>) list : List.of();
    }

    private Object invokeSingleArgMethod(Object target, Object arg, String... names) {
        Object res = tryInvokeSingleArgMethod(target, arg, names);
        if (res != null) {
            return res;
        }
        throw new UnsupportedOperationException(
                "Aucune méthode compatible trouvée sur " + target.getClass().getSimpleName());
    }

    private Object tryInvokeSingleArgMethod(Object target, Object arg, String... names) {
        for (String name : names) {
            for (var m : target.getClass().getMethods()) {
                if (m.getName().equals(name) && m.getParameterCount() == 1) {
                    try {
                        return m.invoke(target, arg);
                    } catch (ReflectiveOperationException e) {
                        Throwable cause = e.getCause() != null ? e.getCause() : e;
                        if (cause instanceof RuntimeException re) {
                            throw re;
                        }
                        throw new RuntimeException(cause);
                    }
                }
            }
        }
        return null;
    }

    @SuppressWarnings("unchecked")
    private List<Object> invokeListMethod(Object target, String... names) {
        for (String name : names) {
            try {
                var m = target.getClass().getMethod(name);
                Object res = m.invoke(target);
                if (res instanceof List<?> list) {
                    return (List<Object>) list;
                }
            } catch (ReflectiveOperationException ignored) {
            }
        }
        return List.of();
    }
}