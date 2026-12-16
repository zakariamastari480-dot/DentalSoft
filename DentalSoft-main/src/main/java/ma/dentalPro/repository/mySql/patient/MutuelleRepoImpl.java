package ma.dentalPro.repository.mySql.patient;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import ma.dentalPro.domain.patient.Mutuelle;
import ma.dentalPro.repository.api.patient.MutuelleRepo;
import ma.dentalPro.repository.jdbc.JdbcUtil;
import ma.dentalPro.repository.jdbc.RowMappers;
import ma.dentalPro.shared.RepositoryException;

/** Implémentation JDBC/MySQL du repository des mutuelles. */
public class MutuelleRepoImpl implements MutuelleRepo {

    private static final String SELECT_COLUMNS = "id_mutuelle, nom, code, taux_couverture";

    private final Connection connection;

    public MutuelleRepoImpl(Connection connection) {
        this.connection = connection;
    }

    @Override
    public List<Mutuelle> findAll() {
        return find("SELECT " + SELECT_COLUMNS + " FROM mutuelles ORDER BY nom, id_mutuelle");
    }

    @Override
    public Mutuelle findById(Long identity) {
        if (identity == null) return null;
        var rows = find("SELECT " + SELECT_COLUMNS + " FROM mutuelles WHERE id_mutuelle = ?", identity);
        return rows.isEmpty() ? null : rows.getFirst();
    }

    @Override
    public Mutuelle findByCode(String code) {
        if (code == null || code.isBlank()) return null;
        var rows = find("SELECT " + SELECT_COLUMNS + " FROM mutuelles WHERE LOWER(code) = LOWER(?)",
                code.trim());
        return rows.isEmpty() ? null : rows.getFirst();
    }

    @Override
    public Mutuelle save(Mutuelle mutuelle) {
        requireMutuelle(mutuelle);
        var sql = "INSERT INTO mutuelles (nom, code, taux_couverture) VALUES (?, ?, ?)";
        PreparedStatement statement = null;
        ResultSet generatedKeys = null;
        try {
            statement = JdbcUtil.prepareStatement(connection, sql, true,
                    mutuelle.getNom(), mutuelle.getCode(), mutuelle.getTauxCouverture());
            var affectedRows = statement.executeUpdate();
            JdbcUtil.logAffectedRows("Ajout de la mutuelle", affectedRows);
            if (affectedRows == 0) throw new RepositoryException("Aucune mutuelle n'a été ajoutée");
            generatedKeys = statement.getGeneratedKeys();
            if (!generatedKeys.next()) {
                throw new RepositoryException("MySQL n'a retourné aucun identifiant de mutuelle");
            }
            mutuelle.setIdMutuelle(generatedKeys.getLong(1));
            return mutuelle;
        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException("Erreur pendant l'enregistrement de la mutuelle", e);
        } finally {
            JdbcUtil.closeResource(generatedKeys);
            JdbcUtil.closeResource(statement);
        }
    }

    /**
     * Met à jour la mutuelle puis recopie son nom dans la colonne dénormalisée
     * patients.mutuelle. À appeler dans une transaction (le service s'en charge).
     */
    @Override
    public boolean update(Mutuelle mutuelle) {
        if (mutuelle == null || mutuelle.getIdMutuelle() == null) return false;
        requireMutuelle(mutuelle);
        PreparedStatement statement = null;
        PreparedStatement sync = null;
        try {
            statement = JdbcUtil.prepareStatement(connection,
                    "UPDATE mutuelles SET nom = ?, code = ?, taux_couverture = ? WHERE id_mutuelle = ?",
                    false, mutuelle.getNom(), mutuelle.getCode(), mutuelle.getTauxCouverture(),
                    mutuelle.getIdMutuelle());
            var affectedRows = statement.executeUpdate();
            JdbcUtil.logAffectedRows("Modification de la mutuelle", affectedRows);
            if (affectedRows == 0 && findById(mutuelle.getIdMutuelle()) == null) return false;

            sync = JdbcUtil.prepareStatement(connection,
                    "UPDATE patients SET mutuelle = ? WHERE id_mutuelle = ?",
                    false, mutuelle.getNom(), mutuelle.getIdMutuelle());
            JdbcUtil.logAffectedRows("Synchronisation du nom de mutuelle des patients", sync.executeUpdate());
            return true;
        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException(
                    "Erreur pendant la modification de la mutuelle " + mutuelle.getIdMutuelle(), e);
        } finally {
            JdbcUtil.closeResource(sync);
            JdbcUtil.closeResource(statement);
        }
    }

    @Override
    public boolean delete(Mutuelle mutuelle) {
        return mutuelle != null && deleteById(mutuelle.getIdMutuelle());
    }

    @Override
    public boolean deleteById(Long identity) {
        if (identity == null) return false;
        PreparedStatement statement = null;
        try {
            statement = JdbcUtil.prepareStatement(connection,
                    "DELETE FROM mutuelles WHERE id_mutuelle = ?", false, identity);
            var affectedRows = statement.executeUpdate();
            JdbcUtil.logAffectedRows("Suppression de la mutuelle", affectedRows);
            return affectedRows > 0;
        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException(
                    "Erreur pendant la suppression de la mutuelle " + identity, e);
        } finally {
            JdbcUtil.closeResource(statement);
        }
    }

    @Override
    public long countPatients(Long idMutuelle) {
        if (idMutuelle == null) return 0;
        PreparedStatement statement = null;
        ResultSet resultSet = null;
        try {
            statement = JdbcUtil.prepareStatement(connection,
                    "SELECT COUNT(*) FROM patients WHERE id_mutuelle = ?", false, idMutuelle);
            resultSet = statement.executeQuery();
            return resultSet.next() ? resultSet.getLong(1) : 0;
        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException(
                    "Erreur pendant le comptage des patients de la mutuelle " + idMutuelle, e);
        } finally {
            JdbcUtil.closeResource(resultSet);
            JdbcUtil.closeResource(statement);
        }
    }

    private List<Mutuelle> find(String sql, Object... parameters) {
        var rows = new ArrayList<Mutuelle>();
        PreparedStatement statement = null;
        ResultSet resultSet = null;
        try {
            statement = JdbcUtil.prepareStatement(connection, sql, false, parameters);
            resultSet = statement.executeQuery();
            while (resultSet.next()) rows.add(RowMappers.toMutuelle(resultSet));
            return rows;
        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException("Erreur pendant la lecture des mutuelles", e);
        } finally {
            JdbcUtil.closeResource(resultSet);
            JdbcUtil.closeResource(statement);
        }
    }

    private void requireMutuelle(Mutuelle mutuelle) {
        if (mutuelle == null) throw new IllegalArgumentException("La mutuelle est obligatoire");
        if (mutuelle.getNom() == null || mutuelle.getNom().isBlank()) {
            throw new IllegalArgumentException("Le nom de la mutuelle est obligatoire");
        }
        if (mutuelle.getCode() == null || mutuelle.getCode().isBlank()) {
            throw new IllegalArgumentException("Le code de la mutuelle est obligatoire");
        }
    }
}
