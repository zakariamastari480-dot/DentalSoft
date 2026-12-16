package ma.dentalPro.repository.api.patient;

import java.util.List;
import ma.dentalPro.domain.patient.Document;
import ma.dentalPro.repository.api.CrudRepo;

/** Accès aux documents et radios archivés dans les dossiers médicaux. */
public interface DocumentRepo extends CrudRepo<Document, Long> {

    /** Documents d'un dossier, du plus récent au plus ancien. */
    List<Document> findByDossierId(Long idDossier);
}
