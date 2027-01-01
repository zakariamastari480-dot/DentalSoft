package ma.dentalPro.repository.impl;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import ma.dentalPro.config.DatabaseConnection;
import ma.dentalPro.domain.Ordonnance;
import ma.dentalPro.repository.OrdonnanceRepository;

@SuppressWarnings({"SqlResolve", "SqlDialectInspection", "unused", "SpellCheckingInspection"})
public class OrdonnanceRepositoryJdbcImpl implements OrdonnanceRepository {

    private static final String SELECT_BASE =
            "SELECT o.id_ordonnance, o.id_consultation, o.id_dossier, o.reference, o.date_emission, o.validee, "
                    + "COALESCE(o.id_dossier, c.id_dossier) AS dm_id "
                    + "FROM ordonnances o "
                    + "LEFT JOIN consultations c ON c.id_consultation = o.id_consultation "
                    + "LEFT JOIN dossiers_medicaux d ON d.id_dossier = COALESCE(o.id_dossier, c.id_dossier) ";

    private final Connection externalConnection;

    public OrdonnanceRepositoryJdbcImpl() {
        this.externalConnection = null;
    }

    public OrdonnanceRepositoryJdbcImpl(Connection connection) {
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
    public Ordonnance save(Ordonnance ordonnance) {
        String sql = "INSERT INTO ordonnances "
                + "(id_consultation, id_dossier, id_medecin, reference, date_emission, validee) "
                + "VALUES (?, ?, ?, ?, ?, ?)";
        Connection conn = null;
        try {
            conn = acquireConnection();
            Long requestedId = ordonnance.getDossierMedicalId();
            Long dossierId = resolveDossierId(conn, requestedId);
            Long consultationId = resolveConsultationId(conn, dossierId, requestedId);
            Long medecinId = resolveMedecinId(conn, consultationId);

            LocalDate dateEmission = ordonnance.getDateCreation() != null
                    ? ordonnance.getDateCreation()
                    : LocalDate.now();
            String reference = "ORD-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();

            try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                setNullableLong(ps, 1, consultationId);
                setNullableLong(ps, 2, dossierId != null ? dossierId : requestedId);
                setNullableLong(ps, 3, medecinId);
                ps.setString(4, reference);
                ps.setDate(5, Date.valueOf(dateEmission));
                ps.setBoolean(6, false);

                ps.executeUpdate();
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (keys.next()) {
                        ordonnance.setId(keys.getLong(1));
                    }
                }
                ordonnance.setDateCreation(dateEmission);
                ordonnance.setDossierMedicalId(dossierId != null ? dossierId : requestedId);
                return ordonnance;
            }
        } catch (SQLException e) {
            throw new RuntimeException("Erreur SQL ordonnance : " + e.getMessage(), e);
        } finally {
            closeIfManaged(conn);
        }
    }

    @Override
    public Optional<Ordonnance> findById(Long id) {
        String sql = SELECT_BASE + "WHERE o.id_ordonnance = ?";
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
            throw new RuntimeException("Erreur SQL ordonnance", e);
        } finally {
            closeIfManaged(conn);
        }
    }

    @Override
    public List<Ordonnance> findByPatientId(Long patientId) {
        String sql = SELECT_BASE + "WHERE d.id_patient = ? OR o.id_dossier = ? ORDER BY o.id_ordonnance DESC";
        List<Ordonnance> list = new ArrayList<>();
        Connection conn = null;
        try {
            conn = acquireConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setLong(1, patientId);
                ps.setLong(2, patientId);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        list.add(mapRow(rs));
                    }
                }
                return list;
            }
        } catch (SQLException e) {
            return List.of();
        } finally {
            closeIfManaged(conn);
        }
    }

    @Override
    public List<Ordonnance> findByConsultationId(Long consultationId) {
        String sql = SELECT_BASE + "WHERE o.id_consultation = ? ORDER BY o.id_ordonnance DESC";
        List<Ordonnance> list = new ArrayList<>();
        Connection conn = null;
        try {
            conn = acquireConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setLong(1, consultationId);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        list.add(mapRow(rs));
                    }
                }
                return list;
            }
        } catch (SQLException e) {
            return List.of();
        } finally {
            closeIfManaged(conn);
        }
    }

    @Override
    public List<Ordonnance> findAll() {
        String sql = SELECT_BASE + "ORDER BY o.id_ordonnance DESC";
        List<Ordonnance> list = new ArrayList<>();
        Connection conn = null;
        try {
            conn = acquireConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql);
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
                return list;
            }
        } catch (SQLException e) {
            throw new RuntimeException("Erreur SQL chargement ordonnances", e);
        } finally {
            closeIfManaged(conn);
        }
    }

    @Override
    public void deleteById(Long id) {
        String sql = "DELETE FROM ordonnances WHERE id_ordonnance = ?";
        Connection conn = null;
        try {
            conn = acquireConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setLong(1, id);
                ps.executeUpdate();
            }
        } catch (SQLException e) {
            throw new RuntimeException("Erreur SQL suppression ordonnance", e);
        } finally {
            closeIfManaged(conn);
        }
    }

    private Long resolveDossierId(Connection conn, Long id) throws SQLException {
        if (id == null) {
            return null;
        }
        Long found = querySingleLong(conn, "SELECT id_dossier FROM dossiers_medicaux WHERE id_dossier = ? LIMIT 1", id);
        if (found != null) {
            return found;
        }
        found = querySingleLong(conn, "SELECT id_dossier FROM dossiers_medicaux WHERE id_patient = ? ORDER BY id_dossier DESC LIMIT 1", id);
        return found != null ? found : id;
    }

    private Long resolveConsultationId(Connection conn, Long dossierId, Long rawId) throws SQLException {
        if (dossierId != null) {
            Long found = querySingleLong(conn, "SELECT id_consultation FROM consultations WHERE id_dossier = ? ORDER BY id_consultation DESC LIMIT 1", dossierId);
            if (found != null) {
                return found;
            }
        }
        if (rawId != null) {
            return querySingleLong(
                    conn,
                    "SELECT c.id_consultation FROM consultations c JOIN dossiers_medicaux d ON d.id_dossier = c.id_dossier "
                            + "WHERE d.id_patient = ? ORDER BY c.id_consultation DESC LIMIT 1",
                    rawId
            );
        }
        return null;
    }

    private Long resolveMedecinId(Connection conn, Long consultationId) throws SQLException {
        if (consultationId != null) {
            Long found = querySingleLong(conn, "SELECT id_medecin FROM consultations WHERE id_consultation = ?", consultationId);
            if (found != null) {
                return found;
            }
        }
        try (PreparedStatement ps = conn.prepareStatement("SELECT id_utilisateur FROM medecins ORDER BY id_utilisateur ASC LIMIT 1");
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) {
                return rs.getLong(1);
            }
        }
        throw new SQLException("Aucun médecin trouvé");
    }

    private Long querySingleLong(Connection conn, String sql, Long param) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, param);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getLong(1) : null;
            }
        }
    }

    private void setNullableLong(PreparedStatement ps, int index, Long value) throws SQLException {
        if (value != null) {
            ps.setLong(index, value);
        } else {
            ps.setNull(index, Types.BIGINT);
        }
    }

    private Ordonnance mapRow(ResultSet rs) throws SQLException {
        Ordonnance o = new Ordonnance();
        o.setId(rs.getLong("id_ordonnance"));
        Date d = rs.getDate("date_emission");
        if (d != null) {
            o.setDateCreation(d.toLocalDate());
        }
        long dossierId = rs.getLong("dm_id");
        o.setDossierMedicalId(rs.wasNull() ? null : dossierId);
        o.setRemarques("Réf: " + rs.getString("reference") + (rs.getBoolean("validee") ? " (Validée)" : ""));
        return o;
    }
}