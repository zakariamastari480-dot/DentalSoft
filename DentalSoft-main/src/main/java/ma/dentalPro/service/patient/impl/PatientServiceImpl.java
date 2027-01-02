package ma.dentalPro.service.patient.impl;

import java.util.Comparator;
import java.util.List;
import lombok.AllArgsConstructor;
import ma.dentalPro.domain.enums.TypeActionPatient;
import ma.dentalPro.domain.patient.Patient;
import ma.dentalPro.dto.patient.mapper.PatientDtoMapper;
import ma.dentalPro.dto.patient.request.PatientGroupField;
import ma.dentalPro.dto.patient.request.PatientSearchRequest;
import ma.dentalPro.dto.patient.request.PatientSortField;
import ma.dentalPro.dto.patient.request.PatientStatusFilter;
import ma.dentalPro.dto.patient.request.PatientUpdateRequest;
import ma.dentalPro.dto.patient.request.SortDirection;
import ma.dentalPro.dto.patient.response.PatientDetailsDto;
import ma.dentalPro.dto.patient.response.PatientPageDto;
import ma.dentalPro.dto.patient.response.PatientSummaryDto;
import ma.dentalPro.repository.api.patient.PatientRepo;
import ma.dentalPro.service.patient.api.AntecedentService;
import ma.dentalPro.service.patient.api.HistoriquePatientService;
import ma.dentalPro.service.patient.api.MutuelleService;
import ma.dentalPro.service.patient.api.PatientFormValidator;
import ma.dentalPro.service.patient.api.PatientService;
import ma.dentalPro.service.shared.exception.ServiceException;
import ma.dentalPro.service.shared.transaction.JdbcTransactionManager;

/** Cas d'utilisation propres à la consultation et la gestion du patient. */
@AllArgsConstructor
public class PatientServiceImpl implements PatientService {

    private final PatientRepo patientRepo;
    private final AntecedentService antecedentService;
    private final MutuelleService mutuelleService;
    private final PatientFormValidator formValidator;
    private final JdbcTransactionManager transactionManager;
    private final ma.dentalPro.service.shared.security.AccessControl accessControl;
    private final HistoriquePatientService historiqueService;

    @Override public List<PatientSummaryDto> findAll() {
        accessControl.requirePatientAccess();
        return patientRepo.findAll().stream().map(PatientDtoMapper::toSummary).toList();
    }

    @Override public List<PatientSummaryDto> getPatientsSortedByName() {
        accessControl.requirePatientAccess();
        return patientRepo.findAll().stream()
                .sorted(Comparator.comparing(Patient::getNomComplet, String.CASE_INSENSITIVE_ORDER))
                .map(PatientDtoMapper::toSummary).toList();
    }

    @Override public PatientDetailsDto findById(Long patientId) {
        accessControl.requirePatientAccess();
        var details = PatientDtoMapper.toDetails(requireExistingPatient(patientId));
        return visible(details);
    }

    private PatientDetailsDto visible(PatientDetailsDto details) {
        return accessControl.canAccessClinicalData() ? details : sansDonneesCliniques(details);
    }

    /** La secrétaire ne reçoit ni le dossier médical ni les antécédents. */
    static PatientDetailsDto sansDonneesCliniques(PatientDetailsDto d) {
        return new PatientDetailsDto(d.id(), d.nom(), d.prenom(), d.nomComplet(), d.age(),
                d.dateNaissance(), d.sexe(), d.cin(), d.telephone(), d.email(), d.adresse(),
                d.profession(), d.groupeSanguin(), d.mutuelle(), d.idMutuelle(), d.numeroAssurance(),
                d.contactUrgenceNom(), d.contactUrgenceTelephone(), null, java.util.List.of(), d.archive());
    }

    @Override public PatientDetailsDto update(PatientUpdateRequest request) {
        accessControl.requirePatientAccess();
        requireValid(formValidator.validate(request));

        return transactionManager.execute(() -> {
            var patient = requireExistingPatient(request.idPatient());
            if (patient.isArchive()) {
                throw new ServiceException("Ce patient est archivé : désarchivez-le avant de le modifier");
            }
            var antecedents = antecedentService.resolveActive(request.antecedentIds());
            PatientDtoMapper.apply(request, patient, antecedents);
            patient.affecterMutuelle(mutuelleService.resolve(request.idMutuelle()));
            if (!patientRepo.update(patient)) {
                throw new ServiceException("Patient introuvable : " + request.idPatient());
            }
            antecedentService.replaceForPatient(patient.getIdPatient(), antecedents);
            historiqueService.enregistrer(patient.getIdPatient(), TypeActionPatient.MODIFICATION,
                    "Fiche patient modifiée");
            return visible(PatientDtoMapper.toDetails(patient));
        });
    }

    @Override public PatientDetailsDto attacherMutuelle(Long patientId, Long idMutuelle,
                                                        String numeroAssurance) {
        accessControl.requirePatientAccess();
        if (idMutuelle == null) throw new ServiceException("Choisissez une mutuelle");
        var numero = numeroAssurance == null || numeroAssurance.isBlank() ? null : numeroAssurance.trim();
        if (numero != null && numero.length() > 100) {
            throw new ServiceException("Le numéro d'assurance ne doit pas dépasser 100 caractères");
        }
        return changerMutuelle(patientId, idMutuelle, numero);
    }

    @Override public PatientDetailsDto detacherMutuelle(Long patientId) {
        accessControl.requirePatientAccess();
        return changerMutuelle(patientId, null, null);
    }

    private PatientDetailsDto changerMutuelle(Long patientId, Long idMutuelle, String numero) {
        return transactionManager.execute(() -> {
            var patient = requireExistingPatient(patientId);
            if (patient.isArchive()) {
                throw new ServiceException("Ce patient est archivé : désarchivez-le avant de le modifier");
            }
            var mutuelle = mutuelleService.resolve(idMutuelle);
            patient.affecterMutuelle(mutuelle);
            patient.setNumeroAssurance(numero);
            if (!patientRepo.updateMutuelle(patientId, patient.getIdMutuelle(), patient.getMutuelle(), numero)) {
                throw new ServiceException("Patient introuvable : " + patientId);
            }
            historiqueService.enregistrer(patientId, TypeActionPatient.MODIFICATION,
                    mutuelle == null ? "Mutuelle détachée" : "Mutuelle attachée : " + mutuelle.getNom());
            return visible(PatientDtoMapper.toDetails(patient));
        });
    }

    @Override public PatientDetailsDto archiver(Long patientId) {
        accessControl.requirePatientAccess();
        return changerArchivage(patientId, true);
    }

    @Override public PatientDetailsDto desarchiver(Long patientId) {
        accessControl.requirePatientAccess();
        return changerArchivage(patientId, false);
    }

    @Override public boolean peutPrendreRendezVous(Long patientId) {
        accessControl.requirePatientAccess();
        return !requireExistingPatient(patientId).isArchive();
    }

    @Override public void verifierPeutPrendreRendezVous(Long patientId) {
        accessControl.requirePatientAccess();
        if (!peutPrendreRendezVous(patientId)) {
            throw new ServiceException("Ce patient est archivé : aucun nouveau rendez-vous "
                    + "ne peut lui être attribué (RG-04)");
        }
    }

    private PatientDetailsDto changerArchivage(Long patientId, boolean archive) {
        var patient = requireExistingPatient(patientId);
        if (patient.isArchive() == archive) {
            throw new ServiceException(archive
                    ? "Ce patient est déjà archivé"
                    : "Ce patient n'est pas archivé");
        }
        return transactionManager.execute(() -> {
            if (!patientRepo.updateArchive(patientId, archive)) {
                throw new ServiceException("Patient introuvable : " + patientId);
            }
            if (archive) patient.archiver(); else patient.desarchiver();
            historiqueService.enregistrer(patientId,
                    archive ? TypeActionPatient.ARCHIVAGE : TypeActionPatient.DESARCHIVAGE,
                    archive ? "Patient archivé (dossier conservé)" : "Patient réactivé");
            return visible(PatientDtoMapper.toDetails(patient));
        });
    }

    @Override public List<PatientSummaryDto> findByNomLike(String nom) {
        accessControl.requirePatientAccess();
        return patientRepo.findByNomLike(nom == null ? "" : nom.trim()).stream()
                .map(PatientDtoMapper::toSummary).toList();
    }

    @Override public PatientPageDto findPage(int page, int pageSize, String recherche) {
        accessControl.requirePatientAccess();
        return findPage(page, pageSize, recherche, PatientSortField.NOM,
                SortDirection.ASCENDANT, PatientGroupField.AUCUN);
    }

    @Override public PatientPageDto findPage(int page, int pageSize, String recherche,
                                             PatientSortField sortField, SortDirection direction,
                                             PatientGroupField groupField) {
        accessControl.requirePatientAccess();
        return findPage(page, pageSize, recherche, sortField, direction, groupField,
                PatientStatusFilter.ACTIFS);
    }

    @Override public PatientPageDto findPage(int page, int pageSize, String recherche,
                                             PatientSortField sortField, SortDirection direction,
                                             PatientGroupField groupField,
                                             PatientStatusFilter statut) {
        accessControl.requirePatientAccess();
        return search(new PatientSearchRequest(page, pageSize, recherche, sortField, direction,
                groupField, statut, null, null));
    }

    @Override public PatientPageDto search(PatientSearchRequest request) {
        accessControl.requirePatientAccess();
        if (request == null) throw new ServiceException("Les critères de recherche sont obligatoires");
        var safeSize = request.pageSize() <= 0 ? 10 : Math.min(request.pageSize(), 100);
        var total = patientRepo.count(request);
        var totalPages = total == 0 ? 1 : (int) Math.ceil((double) total / safeSize);
        var effectivePage = Math.min(Math.max(0, request.page()), totalPages - 1);
        var content = patientRepo.search(request, effectivePage * safeSize, safeSize).stream()
                .map(PatientDtoMapper::toSummary)
                .toList();
        return new PatientPageDto(content, effectivePage, safeSize, total, totalPages);
    }

    private Patient requireExistingPatient(Long patientId) {
        requireId(patientId, "L'identifiant du patient est obligatoire");
        var patient = patientRepo.findById(patientId);
        if (patient == null) throw new ServiceException("Patient introuvable : " + patientId);
        return patient;
    }

    private void requireValid(java.util.Map<String, String> errors) {
        if (!errors.isEmpty()) throw new ServiceException(String.join(" | ", errors.values()));
    }

    private void requireId(Long id, String message) {
        if (id == null || id <= 0) throw new ServiceException(message);
    }
}