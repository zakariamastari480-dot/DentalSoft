package ma.dentalPro.repository.mySql;

import java.sql.Connection;
import java.util.List;
import ma.dentalPro.domain.Mutuelle;
import ma.dentalPro.repository.api.MutuelleRepo;
import ma.dentalPro.repository.jdbc.JdbcQuery;
import ma.dentalPro.repository.jdbc.RowMappers;

/**
 * Implémentation JDBC/MySQL du repository des mutuelles.
 */
public class MutuelleRepoImpl implements MutuelleRepo {

    private static final String SELECT_COLUMNS = "id_mutuelle, nom, taux_couverture";
    private final Connection connection;

    public MutuelleRepoImpl(Connection connection) {
        this.connection = connection;
    }

    @Override
    public List<Mutuelle> findAll() {
        return JdbcQuery.list(connection, "SELECT " + SELECT_COLUMNS + " FROM mutuelles ORDER BY nom",
                RowMappers::toMutuelle, "Erreur pendant la lecture des mutuelles");
    }

    @Override
    public Mutuelle findById(Long identity) {
        if (identity == null) {
            return null;
        }
        return JdbcQuery.one(connection,
                "SELECT " + SELECT_COLUMNS + " FROM mutuelles WHERE id_mutuelle = ?",
                RowMappers::toMutuelle, "Erreur pendant la recherche de la mutuelle " + identity, identity);
    }

    @Override
    public Mutuelle save(Mutuelle newElement) {
        if (newElement == null) {
            throw new IllegalArgumentException("La mutuelle à enregistrer ne peut pas être null");
        }
        var id = JdbcQuery.insert(connection,
                "INSERT INTO mutuelles (nom, taux_couverture) VALUES (?, ?)",
                "Ajout de la mutuelle", "Erreur pendant l'enregistrement de la mutuelle",
                newElement.getNom(), newElement.getTauxCouverture());
        newElement.setIdMutuelle(id);
        return newElement;
    }

    @Override
    public boolean update(Mutuelle newValuesElement) {
        if (newValuesElement == null || newValuesElement.getIdMutuelle() == null) {
            return false;
        }
        return JdbcQuery.execute(connection,
                "UPDATE mutuelles SET nom = ?, taux_couverture = ? WHERE id_mutuelle = ?",
                "Modification de la mutuelle", "Erreur pendant la modification de la mutuelle",
                newValuesElement.getNom(), newValuesElement.getTauxCouverture(),
                newValuesElement.getIdMutuelle()) > 0;
    }

    @Override
    public boolean delete(Mutuelle element) {
        return element != null && deleteById(element.getIdMutuelle());
    }

    /** Les patients rattachés passent à « sans mutuelle » (ON DELETE SET NULL). */
    @Override
    public boolean deleteById(Long identity) {
        if (identity == null) {
            return false;
        }
        return JdbcQuery.execute(connection, "DELETE FROM mutuelles WHERE id_mutuelle = ?",
                "Suppression de la mutuelle", "Erreur pendant la suppression de la mutuelle " + identity,
                identity) > 0;
    }
}
