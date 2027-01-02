package ma.dentalPro.service.patient.api;

import java.util.List;
import ma.dentalPro.dto.patient.request.PatientGroupField;
import ma.dentalPro.dto.patient.request.PatientSearchRequest;
import ma.dentalPro.dto.patient.request.PatientSortField;
import ma.dentalPro.dto.patient.request.PatientStatusFilter;
import ma.dentalPro.dto.patient.request.PatientUpdateRequest;
import ma.dentalPro.dto.patient.request.SortDirection;
import ma.dentalPro.dto.patient.response.PatientDetailsDto;
import ma.dentalPro.dto.patient.response.PatientPageDto;
import ma.dentalPro.dto.patient.response.PatientSummaryDto;

/** Cas d'utilisation du module patient. */
public interface PatientService {

    List<PatientSummaryDto> findAll();

    List<PatientSummaryDto> getPatientsSortedByName();

    PatientDetailsDto findById(Long idPatient);

    PatientDetailsDto update(PatientUpdateRequest request);

    /** Attache une mutuelle au patient, ou remplace l'actuelle. */
    PatientDetailsDto attacherMutuelle(Long idPatient, Long idMutuelle, String numeroAssurance);

    /** Détache la mutuelle du patient ; elle reste dans le référentiel. */
    PatientDetailsDto detacherMutuelle(Long idPatient);

    /** BF-10 / RG-04 : archive le patient sans supprimer son dossier. */
    PatientDetailsDto archiver(Long idPatient);

    /** Réactive un patient archivé. */
    PatientDetailsDto desarchiver(Long idPatient);

    /** RG-04 : un patient archivé reste consultable mais ne peut plus recevoir de nouveau rendez-vous. */
    boolean peutPrendreRendezVous(Long idPatient);

    /**
     * RG-04 : à appeler avant toute création de rendez-vous (module RDV).
     * Lève une {@code ServiceException} si le patient est archivé ou introuvable.
     */
    void verifierPeutPrendreRendezVous(Long idPatient);

    List<PatientSummaryDto> findByNomLike(String nom);

    PatientPageDto findPage(int page, int pageSize, String recherche);

    PatientPageDto findPage(int page, int pageSize, String recherche,
                            PatientSortField sortField, SortDirection direction,
                            PatientGroupField groupField);

    PatientPageDto findPage(int page, int pageSize, String recherche,
                            PatientSortField sortField, SortDirection direction,
                            PatientGroupField groupField, PatientStatusFilter statut);

    /** BF-36 : recherche avancée paginée (filtres, tri et pagination en SQL). */
    PatientPageDto search(PatientSearchRequest request);

}