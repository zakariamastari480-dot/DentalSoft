package ma.dentalPro.repository.mySql.patient;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import ma.dentalPro.domain.enums.TypeDocument;
import ma.dentalPro.domain.patient.Document;
import ma.dentalPro.repository.api.patient.DocumentRepo;
import ma.dentalPro.repository.jdbc.JdbcUtil;
import ma.dentalPro.shared.RepositoryException;

/** Implémentation JDBC/MySQL du repository des documents (table documents). */
public class DocumentRepoImpl implements DocumentRepo {

    private static final String COLUMNS =
            "id_document, id_dossier, titre, type_document, chemin_fichier, date_ajout";
    private final Connection connection;

    public DocumentRepoImpl(Connection connection) {
        this.connection = connection;
    }

    @Override
    public List<Document> findAll() {
        return find("SELECT " + COLUMNS + " FROM documents ORDER BY id_document");
    }

    @Override
    public Document findById(Long identity) {
        if (identity == null) return null;
        var documents = find("SELECT " + COLUMNS + " FROM documents WHERE id_document = ?", identity);
        return documents.isEmpty() ? null : documents.getFirst();
    }

    @Override
    public List<Document> findByDossierId(Long idDossier) {
        if (idDossier == null) return List.of();
        return find("SELECT " + COLUMNS + " FROM documents WHERE id_dossier = ? "
                + "ORDER BY date_ajout DESC, id_document DESC", idDossier);
    }

    @Override
    public Document save(Document document) {
        requireDocument(document);
        var sql = """
                INSERT INTO documents (id_dossier, titre, type_document, chemin_fichier, date_ajout)
                VALUES (?, ?, ?, ?, ?)
                """;
        PreparedStatement statement = null;
        ResultSet generatedKeys = null;
        try {
            var dateAjout = document.getDateAjout() == null ? LocalDateTime.now() : document.getDateAjout();
            statement = JdbcUtil.prepareStatement(connection, sql, true,
                    document.getIdDossier(), document.getTitre(), document.getType().name(),
                    document.getCheminFichier(), Timestamp.valueOf(dateAjout));
            var affectedRows = statement.executeUpdate();
            JdbcUtil.logAffectedRows("Ajout du document", affectedRows);
            if (affectedRows == 0) throw new RepositoryException("Aucun document n'a été ajouté");

            generatedKeys = statement.getGeneratedKeys();
            if (!generatedKeys.next()) {
                throw new RepositoryException("MySQL n'a retourné aucun identifiant de document");
            }
            document.setIdDocument(generatedKeys.getLong(1));
            document.setDateAjout(dateAjout);
            return document;
        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException("Erreur pendant l'ajout du document", e);
        } finally {
            JdbcUtil.closeResource(generatedKeys);
            JdbcUtil.closeResource(statement);
        }
    }

    @Override
    public boolean update(Document document) {
        if (document == null || document.getIdDocument() == null) return false;
        requireDocument(document);
        return executeUpdate("""
                UPDATE documents SET titre = ?, type_document = ?
                WHERE id_document = ?
                """, "Modification du document",
                document.getTitre(), document.getType().name(), document.getIdDocument()) > 0;
    }

    @Override
    public boolean delete(Document document) {
        return document != null && deleteById(document.getIdDocument());
    }

    @Override
    public boolean deleteById(Long identity) {
        return identity != null && executeUpdate(
                "DELETE FROM documents WHERE id_document = ?", "Suppression du document", identity) > 0;
    }

    private List<Document> find(String sql, Object... parameters) {
        var documents = new ArrayList<Document>();
        PreparedStatement statement = null;
        ResultSet resultSet = null;
        try {
            statement = JdbcUtil.prepareStatement(connection, sql, false, parameters);
            resultSet = statement.executeQuery();
            while (resultSet.next()) {
                var document = new Document();
                document.setIdDocument(resultSet.getLong("id_document"));
                document.setIdDossier(resultSet.getLong("id_dossier"));
                document.setTitre(resultSet.getString("titre"));
                document.setType(TypeDocument.fromCode(resultSet.getString("type_document")));
                document.setCheminFichier(resultSet.getString("chemin_fichier"));
                var dateAjout = resultSet.getTimestamp("date_ajout");
                document.setDateAjout(dateAjout == null ? null : dateAjout.toLocalDateTime());
                documents.add(document);
            }
            return documents;
        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException("Erreur pendant la lecture des documents", e);
        } finally {
            JdbcUtil.closeResource(resultSet);
            JdbcUtil.closeResource(statement);
        }
    }

    private int executeUpdate(String sql, String operation, Object... parameters) {
        PreparedStatement statement = null;
        try {
            statement = JdbcUtil.prepareStatement(connection, sql, false, parameters);
            var affectedRows = statement.executeUpdate();
            JdbcUtil.logAffectedRows(operation, affectedRows);
            return affectedRows;
        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException("Erreur JDBC : " + operation, e);
        } finally {
            JdbcUtil.closeResource(statement);
        }
    }

    private void requireDocument(Document document) {
        if (document == null || document.getIdDossier() == null
                || document.getTitre() == null || document.getTitre().isBlank()
                || document.getType() == null
                || document.getCheminFichier() == null || document.getCheminFichier().isBlank()) {
            throw new IllegalArgumentException(
                    "Le dossier, le titre, le type et le chemin du fichier sont obligatoires");
        }
    }
}
