package ma.dentalPro.repository.mySql;

import java.sql.Connection;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.List;
import ma.dentalPro.domain.HistoriqueAdministratif;
import ma.dentalPro.repository.api.HistoriqueAdministratifRepo;
import ma.dentalPro.repository.jdbc.JdbcQuery;

public class HistoriqueAdministratifRepoImpl implements HistoriqueAdministratifRepo {

    private final Connection connection;

    public HistoriqueAdministratifRepoImpl(Connection connection) {
        this.connection = connection;
    }

    @Override
    public List<HistoriqueAdministratif> findByPatientId(Long idPatient) {
        if (idPatient == null) {
            return List.of();
        }
        String sql = """
                SELECT id_historique, id_patient, action, details, auteur_role, date_action
                FROM historique_administratif
                WHERE id_patient = ?
                ORDER BY date_action DESC, id_historique DESC
                """;
        return JdbcQuery.list(connection, sql, rs -> {
            Timestamp ts = rs.getTimestamp("date_action");
            return HistoriqueAdministratif.builder()
                    .idHistorique(rs.getLong("id_historique"))
                    .idPatient(rs.getLong("id_patient"))
                    .action(rs.getString("action"))
                    .details(rs.getString("details"))
                    .auteurRole(rs.getString("auteur_role"))
                    .dateAction(ts == null ? null : ts.toLocalDateTime())
                    .build();
        }, "Erreur lecture historique administratif patient " + idPatient, idPatient);
    }

    @Override
    public HistoriqueAdministratif save(HistoriqueAdministratif entry) {
        LocalDateTime now = entry.getDateAction() == null ? LocalDateTime.now() : entry.getDateAction();
        String sql = """
                INSERT INTO historique_administratif (id_patient, action, details, auteur_role, date_action)
                VALUES (?, ?, ?, ?, ?)
                """;
        long id = JdbcQuery.insert(connection, sql, "Ajout historique administratif",
                "Erreur ajout historique administratif",
                entry.getIdPatient(), entry.getAction(), entry.getDetails(), entry.getAuteurRole(), now);
        entry.setIdHistorique(id);
        entry.setDateAction(now);
        return entry;
    }
}