package ma.dentalPro.repository.consultation;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;
import ma.dentalPro.domain.consultation.Intervention;

public class InterventionRepository {

    private final Connection connection;

    public InterventionRepository(Connection connection) {
        this.connection = connection;
    }

    public List<Intervention> findByConsultationId(Long idConsultation) throws SQLException {
        String sql = """
                SELECT id_intervention, id_consultation, id_acte, numero_dent, zone_dentaire,
                       quantite, prix_applique, remise, total_ligne, note
                FROM interventions
                WHERE id_consultation = ?
                ORDER BY id_intervention ASC
                """;
        List<Intervention> list = new ArrayList<>();
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setLong(1, idConsultation);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
        }
        return list;
    }

    public Intervention insert(Intervention intervention) throws SQLException {
        String sql = """
                INSERT INTO interventions (
                    id_consultation, id_acte, numero_dent, zone_dentaire,
                    quantite, prix_applique, remise, total_ligne, note
                ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
                """;
        try (PreparedStatement ps = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, intervention.getIdConsultation());
            ps.setLong(2, intervention.getIdActe());
            if (intervention.getNumeroDent() != null) {
                ps.setInt(3, intervention.getNumeroDent());
            } else {
                ps.setNull(3, Types.INTEGER);
            }
            ps.setString(4, intervention.getZoneDentaire());
            ps.setInt(5, intervention.getQuantite());
            ps.setBigDecimal(6, intervention.getPrixApplique());
            ps.setBigDecimal(7, intervention.getRemise());
            ps.setBigDecimal(8, intervention.getTotalLigne());
            ps.setString(9, intervention.getNote());
            ps.executeUpdate();

            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    intervention.setIdIntervention(keys.getLong(1));
                }
            }
        }
        return intervention;
    }

    public void deleteById(Long idIntervention) throws SQLException {
        String sql = "DELETE FROM interventions WHERE id_intervention = ?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setLong(1, idIntervention);
            ps.executeUpdate();
        }
    }

    private Intervention mapRow(ResultSet rs) throws SQLException {
        int dent = rs.getInt("numero_dent");
        Integer numeroDent = rs.wasNull() ? null : dent;
        return Intervention.builder()
                .idIntervention(rs.getLong("id_intervention"))
                .idConsultation(rs.getLong("id_consultation"))
                .idActe(rs.getLong("id_acte"))
                .numeroDent(numeroDent)
                .zoneDentaire(rs.getString("zone_dentaire"))
                .quantite(rs.getInt("quantite"))
                .prixApplique(rs.getBigDecimal("prix_applique") != null ? rs.getBigDecimal("prix_applique") : BigDecimal.ZERO)
                .remise(rs.getBigDecimal("remise") != null ? rs.getBigDecimal("remise") : BigDecimal.ZERO)
                .totalLigne(rs.getBigDecimal("total_ligne") != null ? rs.getBigDecimal("total_ligne") : BigDecimal.ZERO)
                .note(rs.getString("note"))
                .build();
    }
}