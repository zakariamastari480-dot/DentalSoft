package ma.dentalPro.repository.mySql;

import java.sql.Connection;
import java.util.List;
import ma.dentalPro.domain.Antecedent;
import ma.dentalPro.repository.api.AntecedentRepo;
import ma.dentalPro.repository.jdbc.JdbcQuery;
import ma.dentalPro.repository.jdbc.RowMappers;

/**
 * Implémentation JDBC/MySQL du repository des antécédents.
 */
public class AntecedentRepoImpl implements AntecedentRepo {

    private static final String SELECT_COLUMNS = "id_antecedent, id_dossier, type, description";
    private final Connection connection;

    public AntecedentRepoImpl(Connection connection) {
        this.connection = connection;
    }

    @Override
    public List<Antecedent> findAll() {
        return JdbcQuery.list(connection, "SELECT " + SELECT_COLUMNS + " FROM antecedents ORDER BY id_antecedent",
                RowMappers::toAntecedent, "Erreur pendant la lecture des antécédents");
    }

    @Override
    public List<Antecedent> findByDossierId(Long idDossier) {
        return JdbcQuery.list(connection,
                "SELECT " + SELECT_COLUMNS + " FROM antecedents WHERE id_dossier = ? ORDER BY id_antecedent DESC",
                RowMappers::toAntecedent, "Erreur pendant la lecture des antécédents du dossier " + idDossier,
                idDossier);
    }

    @Override
    public Antecedent findById(Long identity) {
        if (identity == null) {
            return null;
        }
        return JdbcQuery.one(connection,
                "SELECT " + SELECT_COLUMNS + " FROM antecedents WHERE id_antecedent = ?",
                RowMappers::toAntecedent, "Erreur pendant la recherche de l'antécédent " + identity, identity);
    }

    @Override
    public Antecedent save(Antecedent newElement) {
        if (newElement == null) {
            throw new IllegalArgumentException("L'antécédent à enregistrer ne peut pas être null");
        }
        var id = JdbcQuery.insert(connection,
                "INSERT INTO antecedents (id_dossier, type, description) VALUES (?, ?, ?)",
                "Ajout de l'antécédent", "Erreur pendant l'enregistrement de l'antécédent",
                newElement.getIdDossier(), newElement.getType().name(), newElement.getDescription());
        newElement.setIdAntecedent(id);
        return newElement;
    }

    @Override
    public boolean update(Antecedent newValuesElement) {
        if (newValuesElement == null || newValuesElement.getIdAntecedent() == null) {
            return false;
        }
        return JdbcQuery.execute(connection,
                "UPDATE antecedents SET type = ?, description = ? WHERE id_antecedent = ?",
                "Modification de l'antécédent", "Erreur pendant la modification de l'antécédent",
                newValuesElement.getType().name(), newValuesElement.getDescription(),
                newValuesElement.getIdAntecedent()) > 0;
    }

    @Override
    public boolean delete(Antecedent element) {
        return element != null && deleteById(element.getIdAntecedent());
    }

    @Override
    public boolean deleteById(Long identity) {
        if (identity == null) {
            return false;
        }
        return JdbcQuery.execute(connection, "DELETE FROM antecedents WHERE id_antecedent = ?",
                "Suppression de l'antécédent", "Erreur pendant la suppression de l'antécédent " + identity,
                identity) > 0;
    }
}
