package ma.dentalPro.service.patient.api;

import java.nio.file.Path;
import java.util.List;
import ma.dentalPro.dto.patient.request.DocumentAddRequest;
import ma.dentalPro.dto.patient.response.DocumentDto;

/** Cas d'utilisation des documents et radios du dossier médical. */
public interface DocumentService {

    /** Documents du dossier du patient (liste vide si aucun), du plus récent au plus ancien. */
    List<DocumentDto> findByPatientId(Long idPatient);

    /** Copie le fichier dans le stockage, enregistre le document et trace l'ajout dans l'historique. */
    DocumentDto add(DocumentAddRequest request);

    /** Supprime le document (base et fichier) et trace la suppression dans l'historique. */
    boolean delete(Long idDocument);

    /** Chemin absolu du fichier stocké, pour l'ouvrir avec l'application du système. */
    Path resolveFile(Long idDocument);
}
