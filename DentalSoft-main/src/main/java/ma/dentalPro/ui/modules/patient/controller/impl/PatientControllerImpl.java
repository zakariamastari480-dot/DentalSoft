package ma.dentalPro.ui.modules.patient.controller.impl;

import java.util.List;
import lombok.AllArgsConstructor;
import ma.dentalPro.dto.patient.request.DocumentAddRequest;
import ma.dentalPro.dto.patient.request.DossierAntecedentAddRequest;
import ma.dentalPro.dto.patient.request.DossierMedicalUpdateRequest;
import ma.dentalPro.dto.patient.request.PatientCreateRequest;
import ma.dentalPro.dto.patient.request.PatientUpdateRequest;
import ma.dentalPro.dto.patient.response.*;
import ma.dentalPro.dto.security.authentication.UserPrincipal;
import ma.dentalPro.service.patient.api.AntecedentService;
import ma.dentalPro.service.patient.api.DocumentService;
import ma.dentalPro.service.patient.api.DossierMedicalService;
import ma.dentalPro.service.patient.api.HistoriquePatientService;
import ma.dentalPro.service.patient.api.MutuelleService;
import ma.dentalPro.service.patient.api.PatientRegistrationService;
import ma.dentalPro.service.patient.api.PatientService;
import ma.dentalPro.ui.modules.patient.controller.api.PatientController;
import ma.dentalPro.ui.modules.patient.view.PatientWorkspaceFrame;

@AllArgsConstructor
public class PatientControllerImpl implements PatientController {

    private final PatientService service;
    private final PatientRegistrationService registrationService;
    private final AntecedentService antecedentService;
    private final DossierMedicalService dossierMedicalService;
    private final MutuelleService mutuelleService;
    private final DocumentService documentService;
    private final HistoriquePatientService historiqueService;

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
                                   ma.dentalPro.dto.patient.request.PatientSortField sortField,
                                   ma.dentalPro.dto.patient.request.SortDirection direction,
                                   ma.dentalPro.dto.patient.request.PatientGroupField groupField) {
        return service.findPage(page, 10, recherche, sortField, direction, groupField);
    }

    @Override
    public PatientPageDto loadPage(int page, String recherche,
                                   ma.dentalPro.dto.patient.request.PatientSortField sortField,
                                   ma.dentalPro.dto.patient.request.SortDirection direction,
                                   ma.dentalPro.dto.patient.request.PatientGroupField groupField,
                                   ma.dentalPro.dto.patient.request.PatientStatusFilter statut) {
        return service.findPage(page, 10, recherche, sortField, direction, groupField, statut);
    }

    @Override
    public PatientDetailsDto archive(Long idPatient) {
        return service.archiver(idPatient);
    }

    @Override
    public PatientDetailsDto unarchive(Long idPatient) {
        return service.desarchiver(idPatient);
    }

    @Override
    public PatientPageDto search(ma.dentalPro.dto.patient.request.PatientSearchRequest request) {
        return service.search(request);
    }

    @Override public List<DossierAntecedentDto> getDossierAntecedents(Long idPatient) {
        return antecedentService.findDossierAntecedents(idPatient);
    }

    @Override public boolean updateDossierAntecedent(
            ma.dentalPro.dto.patient.request.DossierAntecedentUpdateRequest request) {
        return antecedentService.updateDossierAntecedent(request);
    }

    @Override public boolean addDossierAntecedent(DossierAntecedentAddRequest request) {
        return antecedentService.addDossierAntecedent(request);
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
    public List<PatientSummaryDto> findByNomLike(String nom) {
        return service.findByNomLike(nom);
    }

    @Override
    public List<AntecedentDto> getAntecedentsDisponibles() {
        return antecedentService.findAvailable();
    }

    @Override public List<AntecedentDto> getAllAntecedents() {
        return antecedentService.findAll();
    }

    @Override public AntecedentDto saveAntecedent(AntecedentDto antecedent) {
        return antecedentService.save(antecedent);
    }

    @Override public boolean updateAntecedent(AntecedentDto antecedent) {
        return antecedentService.update(antecedent);
    }

    @Override public boolean deleteAntecedent(Long idAntecedent) {
        return antecedentService.deleteById(idAntecedent);
    }

    @Override public List<MutuelleDto> getMutuelles() {
        return mutuelleService.findAll();
    }

    @Override public MutuelleDto saveMutuelle(MutuelleDto mutuelle) {
        return mutuelleService.save(mutuelle);
    }

    @Override public boolean updateMutuelle(MutuelleDto mutuelle) {
        return mutuelleService.update(mutuelle);
    }

    @Override public boolean deleteMutuelle(Long idMutuelle) {
        return mutuelleService.deleteById(idMutuelle);
    }

    @Override public PatientDetailsDto attachMutuelle(Long idPatient, Long idMutuelle, String numeroAssurance) {
        return service.attacherMutuelle(idPatient, idMutuelle, numeroAssurance);
    }

    @Override public PatientDetailsDto detachMutuelle(Long idPatient) {
        return service.detacherMutuelle(idPatient);
    }

    @Override
    public DossierMedicalDto getDossierMedical(Long idPatient) {
        return dossierMedicalService.findByPatientId(idPatient);
    }

    @Override public boolean updateDossierMedical(DossierMedicalUpdateRequest request) {
        return dossierMedicalService.update(request);
    }

    @Override public List<DocumentDto> getDocuments(Long idPatient) {
        return documentService.findByPatientId(idPatient);
    }

    @Override public DocumentDto addDocument(DocumentAddRequest request) {
        return documentService.add(request);
    }

    @Override public boolean deleteDocument(Long idDocument) {
        return documentService.delete(idDocument);
    }

    @Override public java.nio.file.Path getDocumentFile(Long idDocument) {
        return documentService.resolveFile(idDocument);
    }

    @Override public List<HistoriquePatientDto> getHistorique(Long idPatient) {
        return historiqueService.findByPatientId(idPatient);
    }
}