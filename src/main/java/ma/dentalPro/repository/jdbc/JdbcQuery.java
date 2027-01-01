package ma.dentalPro.repository.jdbc;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * Exécute les requêtes JDBC courantes avec try-with-resources.
 * Réutilise JdbcUtil (préparation des paramètres, conversion des SQLException en RepositoryException).
 */
public final class JdbcQuery {

    /** Transforme la ligne courante d'un ResultSet en objet métier (voir RowMappers). */
    @FunctionalInterface
    public interface RowMapper<T> {
        T map(ResultSet resultSet) throws SQLException;
    }


    private JdbcQuery() {}

    public static <T> List<T> list(Connection connection, String sql, RowMapper<T> mapper,
                                   String messageErreur, Object... parametres) {
        var resultat = new ArrayList<T>();
        try (var statement = JdbcUtil.prepareStatement(connection, sql, false, parametres);
             var resultSet = statement.executeQuery()) {
            while (resultSet.next()) {
                resultat.add(mapper.map(resultSet));
            }
            return resultat;
        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException(messageErreur, e);
        }
    }

    /** Retourne le premier résultat, ou null si la requête ne retourne aucune ligne. */
    public static <T> T one(Connection connection, String sql, RowMapper<T> mapper,
                            String messageErreur, Object... parametres) {
        try (var statement = JdbcUtil.prepareStatement(connection, sql, false, parametres);
             var resultSet = statement.executeQuery()) {
            return resultSet.next() ? mapper.map(resultSet) : null;
        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException(messageErreur, e);
        }
    }

    /** INSERT / UPDATE / DELETE : retourne le nombre de lignes affectées. */
    public static int execute(Connection connection, String sql, String operation,
                              String messageErreur, Object... parametres) {
        try (var statement = JdbcUtil.prepareStatement(connection, sql, false, parametres)) {
            var lignes = statement.executeUpdate();
            JdbcUtil.logAffectedRows(operation, lignes);
            return lignes;
        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException(messageErreur, e);
        }
    }

    /** INSERT : retourne l'identifiant généré par MySQL. */
    public static long insert(Connection connection, String sql, String operation,
                              String messageErreur, Object... parametres) {
        try (var statement = JdbcUtil.prepareStatement(connection, sql, true, parametres)) {
            var lignes = statement.executeUpdate();
            JdbcUtil.logAffectedRows(operation, lignes);
            try (var cles = statement.getGeneratedKeys()) {
                if (!cles.next()) {
                    throw new ma.dentalPro.shared.RepositoryException("MySQL n'a retourné aucun identifiant");
                }
                return cles.getLong(1);
            }
        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException(messageErreur, e);
        }
    }
}
