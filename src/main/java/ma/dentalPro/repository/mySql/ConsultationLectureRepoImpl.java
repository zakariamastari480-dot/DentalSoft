package ma.dentalPro.repository.mySql;

import java.sql.Connection;
import java.sql.Timestamp;
import java.util.List;
import ma.dentalPro.domain.ConsultationHistoriqueDTO;
import ma.dentalPro.repository.api.ConsultationLectureRepo;
import ma.dentalPro.repository.jdbc.JdbcQuery;

public class ConsultationLectureRepoImpl implements ConsultationLectureRepo {

    private final Connection connection;

    public ConsultationLectureRepoImpl(Connection connection) {
        this.connection = connection;
    }

    @Override
    public List<ConsultationHistoriqueDTO> findByPatientId(Long idPatient, boolean inclureObservationsCliniques) {
        if (idPatient == null) {
            return List.of();
        }
        String sql = """
                SELECT c.id_consultation, c.id_rdv, r.date_heure, r.statut,
                       u.nom AS medecin_nom, c.diagnostic, c.notes
                FROM consultation c
                JOIN rdv r ON r.id_rdv = c.id_rdv
                LEFT JOIN utilisateur u ON u.id_utilisateur = r.id_medecin
                WHERE r.id_patient = ?
                ORDER BY r.date_heure DESC, c.id_consultation DESC
                """;
        return JdbcQuery.list(connection, sql, rs -> {
            Timestamp ts = rs.getTimestamp("date_heure");
            return ConsultationHistoriqueDTO.builder()
                    .idConsultation(rs.getLong("id_consultation"))
                    .idRdv(rs.getLong("id_rdv"))
                    .dateConsultation(ts == null ? null : ts.toLocalDateTime())
                    .statutRdv(rs.getString("statut"))
                    .medecinNom(rs.getString("medecin_nom"))
                    .diagnostic(inclureObservationsCliniques ? rs.getString("diagnostic") : null)
                    .notes(inclureObservationsCliniques ? rs.getString("notes") : null)
                    .build();
        }, "Erreur lecture historique consultations patient " + idPatient, idPatient);
    }
}