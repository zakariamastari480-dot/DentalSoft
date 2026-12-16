package ma.dentalPro.repository.mySql.patient;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import ma.dentalPro.domain.enums.TypeActionPatient;
import ma.dentalPro.domain.patient.HistoriquePatient;
import ma.dentalPro.repository.api.patient.HistoriquePatientRepo;
import ma.dentalPro.repository.jdbc.JdbcUtil;
import ma.dentalPro.shared.RepositoryException;

/** Implémentation JDBC/MySQL du journal administratif (table historique_patient). */
public class HistoriquePatientRepoImpl implements HistoriquePatientRepo {

    private final Connection connection;

    public HistoriquePatientRepoImpl(Connection connection) {
        this.connection = connection;
    }

    @Override
    public HistoriquePatient save(HistoriquePatient evenement) {
        if (evenement == null || evenement.getIdPatient() == null || evenement.getAction() == null) {
            throw new IllegalArgumentException("Le patient et l'action de l'historique sont obligatoires");
        }
        var sql = """
                INSERT INTO historique_patient
                    (id_patient, id_utilisateur, action, description, date_action)
                VALUES (?, ?, ?, ?, ?)
                """;
        PreparedStatement statement = null;
        ResultSet generatedKeys = null;
        try {
            var date = evenement.getDateAction() == null ? LocalDateTime.now() : evenement.getDateAction();
            statement = JdbcUtil.prepareStatement(connection, sql, true,
                    evenement.getIdPatient(), evenement.getIdUtilisateur(),
                    evenement.getAction().name(), limiter(evenement.getDescription()),
                    Timestamp.valueOf(date));
            var affectedRows = statement.executeUpdate();
            JdbcUtil.logAffectedRows("Ajout à l'historique du patient", affectedRows);
            if (affectedRows == 0) throw new RepositoryException("Aucun événement n'a été enregistré");

            generatedKeys = statement.getGeneratedKeys();
            if (generatedKeys.next()) evenement.setIdHistorique(generatedKeys.getLong(1));
            evenement.setDateAction(date);
            return evenement;
        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException("Erreur pendant l'écriture de l'historique du patient", e);
        } finally {
            JdbcUtil.closeResource(generatedKeys);
            JdbcUtil.closeResource(statement);
        }
    }

    @Override
    public List<HistoriquePatient> findByPatientId(Long idPatient, int limite) {
        if (idPatient == null) return List.of();
        var sql = """
                SELECT h.id_historique, h.id_patient, h.id_utilisateur, h.action,
                       h.description, h.date_action,
                       TRIM(CONCAT(COALESCE(u.prenom, ''), ' ', COALESCE(u.nom, ''))) AS utilisateur_nom
                FROM historique_patient h
                LEFT JOIN utilisateurs u ON u.id_utilisateur = h.id_utilisateur
                WHERE h.id_patient = ?
                ORDER BY h.date_action DESC, h.id_historique DESC
                LIMIT ?
                """;
        var evenements = new ArrayList<HistoriquePatient>();
        PreparedStatement statement = null;
        ResultSet resultSet = null;
        try {
            statement = JdbcUtil.prepareStatement(connection, sql, false,
                    idPatient, Math.max(1, limite));
            resultSet = statement.executeQuery();
            while (resultSet.next()) {
                var evenement = new HistoriquePatient();
                evenement.setIdHistorique(resultSet.getLong("id_historique"));
                evenement.setIdPatient(resultSet.getLong("id_patient"));
                var idUtilisateur = resultSet.getLong("id_utilisateur");
                evenement.setIdUtilisateur(resultSet.wasNull() ? null : idUtilisateur);
                evenement.setAction(TypeActionPatient.fromCode(resultSet.getString("action")));
                evenement.setDescription(resultSet.getString("description"));
                var date = resultSet.getTimestamp("date_action");
                evenement.setDateAction(date == null ? null : date.toLocalDateTime());
                evenement.setUtilisateurNom(resultSet.getString("utilisateur_nom"));
                evenements.add(evenement);
            }
            return evenements;
        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException("Erreur pendant la lecture de l'historique du patient", e);
        } finally {
            JdbcUtil.closeResource(resultSet);
            JdbcUtil.closeResource(statement);
        }
    }

    private String limiter(String description) {
        if (description == null) return null;
        return description.length() <= 500 ? description : description.substring(0, 497) + "...";
    }
}
