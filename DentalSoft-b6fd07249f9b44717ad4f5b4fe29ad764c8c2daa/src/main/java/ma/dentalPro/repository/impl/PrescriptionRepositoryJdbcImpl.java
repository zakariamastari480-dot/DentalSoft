package ma.dentalPro.repository.impl;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import ma.dentalPro.config.DatabaseConnection;
import ma.dentalPro.domain.Prescription;
import ma.dentalPro.repository.PrescriptionRepository;

public class PrescriptionRepositoryJdbcImpl implements PrescriptionRepository {

    private final Connection externalConnection;

    public PrescriptionRepositoryJdbcImpl() {
        this.externalConnection = null;
    }

    public PrescriptionRepositoryJdbcImpl(Connection connection) {
        this.externalConnection = connection;
    }

    private Connection acquireConnection() throws SQLException {
        return externalConnection != null
                ? externalConnection
                : DatabaseConnection.getInstance().getConnection();
    }

    private void closeIfManaged(Connection conn) {
        if (conn != null && conn != externalConnection) {
            try {
                conn.close();
            } catch (SQLException ignored) {
            }
        }
    }

    @Override
    public Prescription save(Prescription prescription) {
        String sql = "INSERT INTO prescriptions "
                + "(id_ordonnance, id_medicament, posologie, duree_jours, instructions) "
                + "VALUES (?, ?, ?, ?, ?)";
        Connection conn = null;
        try {
            conn = acquireConnection();
            Long ordonnanceId = prescription.getOrdonnanceId();
            if (ordonnanceId == null) {
                throw new SQLException("Aucune ordonnance sélectionnée (id_ordonnance est null)");
            }
            Long medicamentId = resolveMedicamentId(conn, prescription.getMedicamentId());
            int duree = Math.max(1, prescription.getDureeJours());
            String instructions = "Quantité : " + Math.max(1, prescription.getQuantite());

            try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                ps.setLong(1, ordonnanceId);
                ps.setLong(2, medicamentId);
                ps.setString(3, prescription.getPosologie());
                ps.setInt(4, duree);
                ps.setString(5, instructions);

                ps.executeUpdate();
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (keys.next()) {
                        prescription.setId(keys.getLong(1));
                    }
                }
                prescription.setMedicamentId(medicamentId);
                prescription.setDureeJours(duree);
                return prescription;
            }
        } catch (SQLException e) {
            throw new RuntimeException("Erreur SQL lors de l'enregistrement de la prescription : " + e.getMessage(), e);
        } finally {
            closeIfManaged(conn);
        }
    }

    @Override
    public Optional<Prescription> findById(Long id) {
        String sql = "SELECT id_prescription, id_ordonnance, id_medicament, posologie, duree_jours, instructions "
                + "FROM prescriptions WHERE id_prescription = ?";
        Connection conn = null;
        try {
            conn = acquireConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setLong(1, id);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        return Optional.of(mapRow(rs));
                    }
                }
                return Optional.empty();
            }
        } catch (SQLException e) {
            throw new RuntimeException("Erreur SQL lors de la recherche de la prescription", e);
        } finally {
            closeIfManaged(conn);
        }
    }

    @Override
    public List<Prescription> findByOrdonnanceId(Long ordonnanceId) {
        String sql = "SELECT id_prescription, id_ordonnance, id_medicament, posologie, duree_jours, instructions "
                + "FROM prescriptions WHERE id_ordonnance = ? ORDER BY id_prescription DESC";
        List<Prescription> list = new ArrayList<>();
        Connection conn = null;
        try {
            conn = acquireConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                setNullableLong(ps, 1, ordonnanceId);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        list.add(mapRow(rs));
                    }
                }
                return list;
            }
        } catch (SQLException e) {
            throw new RuntimeException("Erreur SQL lors du chargement des prescriptions : " + e.getMessage(), e);
        } finally {
            closeIfManaged(conn);
        }
    }

    @Override
    public void deleteById(Long id) {
        String sql = "DELETE FROM prescriptions WHERE id_prescription = ?";
        Connection conn = null;
        try {
            conn = acquireConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setLong(1, id);
                ps.executeUpdate();
            }
        } catch (SQLException e) {
            throw new RuntimeException("Erreur SQL lors de la suppression de la prescription", e);
        } finally {
            closeIfManaged(conn);
        }
    }

    private Long resolveMedicamentId(Connection conn, Long medicamentId) throws SQLException {
        if (medicamentId != null) {
            String checkSql = "SELECT id_medicament FROM medicaments WHERE id_medicament = ?";
            try (PreparedStatement ps = conn.prepareStatement(checkSql)) {
                ps.setLong(1, medicamentId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        return rs.getLong(1);
                    }
                }
            }
        }
        String fallbackSql = "SELECT id_medicament FROM medicaments ORDER BY id_medicament LIMIT 1";
        try (PreparedStatement ps = conn.prepareStatement(fallbackSql);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) {
                return rs.getLong(1);
            }
        }
        throw new SQLException("Aucun médicament trouvé dans la table medicaments");
    }

    private void setNullableLong(PreparedStatement ps, int index, Long value) throws SQLException {
        if (value != null) {
            ps.setLong(index, value);
        } else {
            ps.setNull(index, Types.BIGINT);
        }
    }

    private Long getNullableLong(ResultSet rs, String column) throws SQLException {
        long val = rs.getLong(column);
        return rs.wasNull() ? null : val;
    }

    private Prescription mapRow(ResultSet rs) throws SQLException {
        Prescription p = new Prescription();
        p.setId(rs.getLong("id_prescription"));
        p.setOrdonnanceId(getNullableLong(rs, "id_ordonnance"));
        p.setMedicamentId(getNullableLong(rs, "id_medicament"));
        p.setPosologie(rs.getString("posologie"));
        p.setDureeJours(rs.getInt("duree_jours"));
        p.setQuantite(1);
        return p;
    }
}