package ma.dentalPro.repository.mySql;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;
import ma.dentalPro.domain.Patient;
import ma.dentalPro.repository.api.PatientRepo;
import ma.dentalPro.repository.jdbc.JdbcQuery;
import ma.dentalPro.repository.jdbc.JdbcUtil;
import ma.dentalPro.repository.jdbc.RowMappers;

public class PatientRepoImpl implements PatientRepo {

    private static final String SELECT_PATIENT =
            "SELECT id_patient, nom, prenom, age FROM patients ";

    private final Connection connection;

    public PatientRepoImpl(Connection connection) {
        this.connection = connection;
    }

    @Override
    public List<Patient> findAll() {
        return JdbcQuery.list(connection, SELECT_PATIENT + "ORDER BY id_patient",
                RowMappers::toPatient, "Erreur pendant la lecture des patients");
    }

    @Override
    public Patient findById(Long identity) {
        if (identity == null) {
            return null;
        }
        return JdbcQuery.one(connection, SELECT_PATIENT + "WHERE id_patient = ?",
                RowMappers::toPatient, "Erreur pendant la recherche du patient " + identity, identity);
    }

    @Override
    public Patient save(Patient newElement) {
        if (newElement == null) {
            throw new IllegalArgumentException("Le patient à enregistrer ne peut pas être null");
        }

        var sqlPatient = "INSERT INTO patients (nom, prenom, age) VALUES (?, ?, ?)";

        try {
            var autoCommitInitial = connection.getAutoCommit();
            connection.setAutoCommit(false);
            try {
                var id = JdbcQuery.insert(connection, sqlPatient, "Ajout du patient",
                        "Erreur pendant l'enregistrement du patient", valeurs(newElement));
                connection.commit();
                newElement.setIdPatient(id);
                return newElement;
            } catch (RuntimeException e) {
                connection.rollback();
                throw e;
            } finally {
                connection.setAutoCommit(autoCommitInitial);
            }
        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException("Erreur de transaction pendant l'enregistrement du patient", e);
        }
    }

    @Override
    public boolean update(Patient newValuesElement) {
        if (newValuesElement == null || newValuesElement.getIdPatient() == null) {
            return false;
        }
        var sql = "UPDATE patients SET nom = ?, prenom = ?, age = ? WHERE id_patient = ?";

        var valeurs = valeurs(newValuesElement);
        var parametres = java.util.Arrays.copyOf(valeurs, valeurs.length + 1);
        parametres[valeurs.length] = newValuesElement.getIdPatient();

        return JdbcQuery.execute(connection, sql, "Modification du patient",
                "Erreur pendant la modification du patient " + newValuesElement.getIdPatient(),
                parametres) > 0;
    }

    @Override
    public boolean delete(Patient element) {
        return element != null && deleteById(element.getIdPatient());
    }

    @Override
    public boolean deleteById(Long identity) {
        if (identity == null) {
            return false;
        }
        return JdbcQuery.execute(connection, "DELETE FROM patients WHERE id_patient = ?",
                "Suppression du patient", "Erreur pendant la suppression du patient " + identity,
                identity) > 0;
    }

    @Override
    public List<Patient> findByNomLike(String mc) {
        return JdbcQuery.list(connection,
                SELECT_PATIENT + "WHERE LOWER(nom) LIKE LOWER(?) ORDER BY nom",
                RowMappers::toPatient, "Erreur pendant la recherche des patients par nom",
                "%" + (mc == null ? "" : mc.trim()) + "%");
    }

    @Override
    public List<Patient> rechercher(String motCle) {
        var like = "%" + (motCle == null ? "" : motCle.trim()) + "%";
        return JdbcQuery.list(connection,
                SELECT_PATIENT + "WHERE LOWER(nom) LIKE LOWER(?) OR LOWER(prenom) LIKE LOWER(?) OR CAST(age AS CHAR) LIKE ? ORDER BY nom",
                RowMappers::toPatient, "Erreur pendant la recherche des patients",
                like, like, like);
    }

    @Override
    public boolean updateMutuelle(Long idPatient, Long idMutuelle) {
        return false;
    }

    private static Object[] valeurs(Patient p) {
        return new Object[]{
                p.getNom(),
                p.getPrenom(),
                p.getAge()
        };
    }
}