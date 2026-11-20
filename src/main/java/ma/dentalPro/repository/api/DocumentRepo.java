package ma.dentalPro.repository.api;

import java.util.List;
import ma.dentalPro.domain.Document;

public interface DocumentRepo extends CrudRepo<Document, Long>
{
    List<Document> findByDossierId(Long idDossier);
}
