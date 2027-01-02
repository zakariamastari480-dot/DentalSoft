package ma.dentalPro.service.patient.impl;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import ma.dentalPro.domain.enums.TypeActionPatient;
import ma.dentalPro.domain.patient.Document;
import ma.dentalPro.dto.patient.request.DocumentAddRequest;
import ma.dentalPro.dto.patient.response.DocumentDto;
import ma.dentalPro.repository.api.patient.DocumentRepo;
import ma.dentalPro.repository.api.patient.DossierMedicalRepo;
import ma.dentalPro.repository.api.patient.PatientRepo;
import ma.dentalPro.service.patient.api.DocumentService;
import ma.dentalPro.service.patient.api.HistoriquePatientService;
import ma.dentalPro.service.shared.exception.ServiceException;
import ma.dentalPro.service.shared.transaction.JdbcTransactionManager;
import ma.dentalPro.shared.storage.DocumentStorage;

public class DocumentServiceImpl implements DocumentService {

    /** Taille maximale d'un fichier : 20 Mo. */
    static final long TAILLE_MAX_OCTETS = 20L * 1024 * 1024;
    static final Set<String> EXTENSIONS_AUTORISEES = Set.of(
            "pdf", "png", "jpg", "jpeg", "bmp", "gif", "tif", "tiff", "dcm", "doc", "docx");

    private final DocumentRepo documentRepo;
    private final DossierMedicalRepo dossierRepo;
    private final PatientRepo patientRepo;
    private final DocumentStorage storage;
    private final HistoriquePatientService historiqueService;
    private final JdbcTransactionManager transactionManager;
    private final ma.dentalPro.service.shared.security.AccessControl accessControl;

    public DocumentServiceImpl(DocumentRepo documentRepo, DossierMedicalRepo dossierRepo,
                               PatientRepo patientRepo, DocumentStorage storage,
                               HistoriquePatientService historiqueService,
                               JdbcTransactionManager transactionManager,
                               ma.dentalPro.service.shared.security.AccessControl accessControl) {
        this.accessControl = accessControl;
        this.documentRepo = documentRepo;
        this.dossierRepo = dossierRepo;
        this.patientRepo = patientRepo;
        this.storage = storage;
        this.historiqueService = historiqueService;
        this.transactionManager = transactionManager;
    }

    @Override
    public List<DocumentDto> findByPatientId(Long idPatient) {
        accessControl.requireClinicalAccess("documents et radios");
        requireId(idPatient, "L'identifiant du patient est obligatoire");
        var dossier = dossierRepo.findByPatientId(idPatient);
        if (dossier == null) return List.of();
        return documentRepo.findByDossierId(dossier.getIdDossier()).stream().map(this::toDto).toList();
    }

    @Override
    public DocumentDto add(DocumentAddRequest request) {
        accessControl.requireClinicalAccess("documents et radios");
        if (request == null) throw new ServiceException("La demande d'ajout est obligatoire");
        requireId(request.idPatient(), "L'identifiant du patient est obligatoire");
        if (request.type() == null) throw new ServiceException("Le type de document est obligatoire");
        var fichier = validerFichier(request.fichierSource());
        var titre = titreEffectif(request.titre(), fichier);

        requirePatientModifiable(request.idPatient());
        var dossier = dossierRepo.findByPatientId(request.idPatient());
        if (dossier == null) throw new ServiceException("Ce patient n'a pas de dossier médical");

        String cheminRelatif;
        try {
            cheminRelatif = storage.store(dossier.getIdDossier(), fichier);
        } catch (IOException exception) {
            throw new ServiceException("Impossible d'enregistrer le fichier : " + exception.getMessage(), exception);
        }

        try {
            var document = transactionManager.execute(() -> {
                var saved = documentRepo.save(
                        new Document(dossier.getIdDossier(), titre, request.type(), cheminRelatif));
                historiqueService.enregistrer(request.idPatient(), TypeActionPatient.DOCUMENT_AJOUTE,
                        "Document « " + titre + " » (" + request.type().libelle() + ")");
                return saved;
            });
            return toDto(document);
        } catch (RuntimeException exception) {
            storage.deleteQuietly(cheminRelatif); // pas de fichier orphelin si la base refuse l'ajout
            throw exception;
        }
    }

    @Override
    public boolean delete(Long idDocument) {
        accessControl.requireClinicalAccess("documents et radios");
        requireId(idDocument, "L'identifiant du document est obligatoire");
        var document = documentRepo.findById(idDocument);
        if (document == null) throw new ServiceException("Document introuvable : " + idDocument);
        var dossier = dossierRepo.findById(document.getIdDossier());
        if (dossier == null || dossier.getPatientProprietaire() == null) {
            throw new ServiceException("Dossier médical introuvable pour ce document");
        }
        var idPatient = dossier.getPatientProprietaire().getIdPatient();
        requirePatientModifiable(idPatient);

        var supprime = transactionManager.execute(() -> {
            if (!documentRepo.deleteById(idDocument)) return false;
            historiqueService.enregistrer(idPatient, TypeActionPatient.DOCUMENT_SUPPRIME,
                    "Document « " + document.getTitre() + " » (" + document.getType().libelle() + ")");
            return true;
        });
        if (supprime) storage.deleteQuietly(document.getCheminFichier()); // après le commit
        return supprime;
    }

    @Override
    public Path resolveFile(Long idDocument) {
        accessControl.requireClinicalAccess("documents et radios");
        requireId(idDocument, "L'identifiant du document est obligatoire");
        var document = documentRepo.findById(idDocument);
        if (document == null) throw new ServiceException("Document introuvable : " + idDocument);
        var fichier = storage.resolve(document.getCheminFichier());
        if (!Files.isRegularFile(fichier)) {
            throw new ServiceException("Le fichier de ce document est introuvable sur le disque");
        }
        return fichier;
    }

    private Path validerFichier(Path source) {
        if (source == null) throw new ServiceException("Le fichier est obligatoire");
        if (!Files.isRegularFile(source)) throw new ServiceException("Fichier introuvable : " + source);
        var extension = DocumentStorage.extension(source.getFileName().toString());
        if (!EXTENSIONS_AUTORISEES.contains(extension)) {
            throw new ServiceException("Format non accepté. Formats autorisés : "
                    + String.join(", ", EXTENSIONS_AUTORISEES.stream().sorted().toList()));
        }
        try {
            var taille = Files.size(source);
            if (taille == 0) throw new ServiceException("Le fichier est vide");
            if (taille > TAILLE_MAX_OCTETS) {
                throw new ServiceException("Le fichier dépasse la taille maximale de "
                        + (TAILLE_MAX_OCTETS / (1024 * 1024)) + " Mo");
            }
        } catch (IOException exception) {
            throw new ServiceException("Lecture du fichier impossible : " + exception.getMessage(), exception);
        }
        return source;
    }

    private String titreEffectif(String titre, Path fichier) {
        var effectif = titre == null ? "" : titre.trim();
        if (effectif.isEmpty()) {
            var nom = fichier.getFileName().toString();
            var point = nom.lastIndexOf('.');
            effectif = point > 0 ? nom.substring(0, point) : nom;
        }
        if (effectif.length() > 200) throw new ServiceException("Le titre ne doit pas dépasser 200 caractères");
        return effectif;
    }

    /** Un patient archivé reste consultable mais son dossier n'est plus modifié. */
    private void requirePatientModifiable(Long idPatient) {
        var patient = patientRepo.findById(idPatient);
        if (patient == null) throw new ServiceException("Patient introuvable : " + idPatient);
        if (patient.isArchive()) {
            throw new ServiceException("Ce patient est archivé : désarchivez-le avant de modifier ses documents");
        }
    }

    private DocumentDto toDto(Document document) {
        return new DocumentDto(document.getIdDocument(), document.getIdDossier(), document.getTitre(),
                document.getType(), DocumentStorage.displayName(document.getCheminFichier()),
                document.getDateAjout(), storage.exists(document.getCheminFichier()));
    }

    private void requireId(Long id, String message) {
        if (id == null || id <= 0) throw new ServiceException(message);
    }
}
