package ma.dentalPro.repository.mySql;

import java.sql.Connection;
import java.time.LocalDate;
import java.util.List;
import ma.dentalPro.domain.Document;
import ma.dentalPro.repository.api.DocumentRepo;
import ma.dentalPro.repository.jdbc.JdbcQuery;
import ma.dentalPro.repository.jdbc.RowMappers;

/**
 * Implémentation JDBC/MySQL du repository des documents et radios.
 * Seules les informations du fichier sont en base ; le fichier lui-même est dans « uploads » (FileStorage).
 */
public class DocumentRepoImpl implements DocumentRepo {

    private static final String SELECT_COLUMNS =
            "id_document, id_dossier, type, nom_fichier, chemin_fichier, date_ajout";
    private final Connection connection;

    public DocumentRepoImpl(Connection connection) {
        this.connection = connection;
    }

    @Override
    public List<Document> findAll() {
        return JdbcQuery.list(connection, "SELECT " + SELECT_COLUMNS + " FROM documents ORDER BY id_document",
                RowMappers::toDocument, "Erreur pendant la lecture des documents");
    }

    @Override
    public List<Document> findByDossierId(Long idDossier) {
        return JdbcQuery.list(connection,
                "SELECT " + SELECT_COLUMNS + " FROM documents WHERE id_dossier = ? "
                        + "ORDER BY date_ajout DESC, id_document DESC",
                RowMappers::toDocument, "Erreur pendant la lecture des documents du dossier " + idDossier,
                idDossier);
    }

    @Override
    public Document findById(Long identity) {
        if (identity == null) {
            return null;
        }
        return JdbcQuery.one(connection,
                "SELECT " + SELECT_COLUMNS + " FROM documents WHERE id_document = ?",
                RowMappers::toDocument, "Erreur pendant la recherche du document " + identity, identity);
    }

    @Override
    public Document save(Document newElement) {
        if (newElement == null) {
            throw new IllegalArgumentException("Le document à enregistrer ne peut pas être null");
        }
        if (newElement.getDateAjout() == null) {
            newElement.setDateAjout(LocalDate.now());
        }
        var id = JdbcQuery.insert(connection,
                "INSERT INTO documents (id_dossier, type, nom_fichier, chemin_fichier, date_ajout) "
                        + "VALUES (?, ?, ?, ?, ?)",
                "Ajout du document", "Erreur pendant l'enregistrement du document",
                newElement.getIdDossier(), newElement.getType().name(), newElement.getNomFichier(),
                newElement.getCheminFichier(), newElement.getDateAjout());
        newElement.setIdDocument(id);
        return newElement;
    }

    /** Seul le type du document peut être corrigé. */
    @Override
    public boolean update(Document newValuesElement) {
        if (newValuesElement == null || newValuesElement.getIdDocument() == null) {
            return false;
        }
        return JdbcQuery.execute(connection, "UPDATE documents SET type = ? WHERE id_document = ?",
                "Modification du document", "Erreur pendant la modification du document",
                newValuesElement.getType().name(), newValuesElement.getIdDocument()) > 0;
    }

    @Override
    public boolean delete(Document element) {
        return element != null && deleteById(element.getIdDocument());
    }

    @Override
    public boolean deleteById(Long identity) {
        if (identity == null) {
            return false;
        }
        return JdbcQuery.execute(connection, "DELETE FROM documents WHERE id_document = ?",
                "Suppression du document", "Erreur pendant la suppression du document " + identity,
                identity) > 0;
    }
}
