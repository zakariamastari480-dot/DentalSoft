package ma.dentalPro.ui.modules.patient.controller.api;

import java.util.List;
import ma.dentalPro.dto.patient.request.*;
import ma.dentalPro.dto.patient.response.*;
import ma.dentalPro.dto.security.authentication.UserPrincipal;

/**
 * Contrat des opérations exposées par un contrôleur de patients.
 */
public interface PatientController {

    void getAllPatients();

    void showPatients(UserPrincipal principal);

    PatientPageDto loadPage(int page, String recherche);

    PatientPageDto loadPage(int page, String recherche, PatientSortField sortField,
                            SortDirection direction, PatientGroupField groupField);

    PatientPageDto loadPage(int page, String recherche, PatientSortField sortField,
                            SortDirection direction, PatientGroupField groupField,
                            PatientStatusFilter statut);

    PatientPageDto search(PatientSearchRequest request);

    PatientDetailsDto findById(Long idPatient);

    PatientDetailsDto save(PatientCreateRequest request);

    PatientDetailsDto update(PatientUpdateRequest request);

    PatientDetailsDto archive(Long idPatient);

    PatientDetailsDto unarchive(Long idPatient);

    List<PatientSummaryDto> findByNomLike(String nom);

    List<AntecedentDto> getAntecedentsDisponibles();

    List<AntecedentDto> getAllAntecedents();

    AntecedentDto saveAntecedent(AntecedentDto antecedent);

    boolean updateAntecedent(AntecedentDto antecedent);

    boolean deleteAntecedent(Long idAntecedent);

    List<DossierAntecedentDto> getDossierAntecedents(Long idPatient);

    boolean updateDossierAntecedent(DossierAntecedentUpdateRequest request);

    boolean addDossierAntecedent(DossierAntecedentAddRequest request);

    List<MutuelleDto> getMutuelles();

    MutuelleDto saveMutuelle(MutuelleDto mutuelle);

    boolean updateMutuelle(MutuelleDto mutuelle);

    boolean deleteMutuelle(Long idMutuelle);

    PatientDetailsDto attachMutuelle(Long idPatient, Long idMutuelle, String numeroAssurance);

    PatientDetailsDto detachMutuelle(Long idPatient);

    DossierMedicalDto getDossierMedical(Long idPatient);

    boolean updateDossierMedical(DossierMedicalUpdateRequest request);

    // --- Documents et radios du dossier médical ---

    List<DocumentDto> getDocuments(Long idPatient);

    DocumentDto addDocument(DocumentAddRequest request);

    boolean deleteDocument(Long idDocument);

    /** Chemin du fichier stocké, pour l'ouvrir avec l'application du système. */
    java.nio.file.Path getDocumentFile(Long idDocument);

    // --- Historique administratif du patient ---

    List<HistoriquePatientDto> getHistorique(Long idPatient);
}