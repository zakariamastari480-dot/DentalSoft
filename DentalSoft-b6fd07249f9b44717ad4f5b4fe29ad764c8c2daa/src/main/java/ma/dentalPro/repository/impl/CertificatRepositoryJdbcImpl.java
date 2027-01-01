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
import ma.dentalPro.domain.Certificat;
import ma.dentalPro.repository.CertificatRepository;

public class CertificatRepositoryJdbcImpl implements CertificatRepository {

    private static final String SELECT_BASE =
            "SELECT c.id_certificat, c.id_consultation, c.date_debut, c.nombre_jours, c.motif, "
                    + "COALESCE(c.id_dossier, dm.id_dossier) AS dm_id "
                    + "FROM certificats c "
                    + "LEFT JOIN consultations cons ON cons.id_consultation = c.id_consultation "
                    + "LEFT JOIN dossiers_medicaux dm ON dm.id_dossier = COALESCE(c.id_dossier, cons.id_dossier) ";

    private final Connection externalConnection;

    public CertificatRepositoryJdbcImpl() {
        this.externalConnection = null;
    }

    public CertificatRepositoryJdbcImpl(Connection connection) {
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
    public Certificat save(Certificat c) {
        String sql = "INSERT INTO certificats "
                + "(id_consultation, id_dossier, id_medecin, reference, type_certificat, date_debut, date_fin, nombre_jours, motif, valide) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        Connection conn = null;
        try {
            conn = acquireConnection();
            Long requestedId = c.getDossierMedicalId();
            Long dossierId = resolveDossierId(conn, requestedId);
            Long consultationId = resolveConsultationIdForDossier(conn, dossierId, requestedId);
            Long medecinId = resolveMedecinId(conn, consultationId);

            int jours = Math.max(1, c.getDureeReposJours());
            LocalDate dateDebut = c.getDateEmission() != null ? c.getDateEmission() : LocalDate.now();
            LocalDate dateFin = dateDebut.plusDays(jours - 1L);
            String reference = "CERT-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
            String typeCertificat = (c.getMotif() != null && !c.getMotif().isBlank())
                    ? "Repos médical"
                    : "Certificat médical";

            try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                setNullableLong(ps, 1, consultationId);
                setNullableLong(ps, 2, dossierId != null ? dossierId : requestedId);
                setNullableLong(ps, 3, medecinId);
                ps.setString(4, reference);
                ps.setString(5, typeCertificat);
                ps.setDate(6, Date.valueOf(dateDebut));
                ps.setDate(7, Date.valueOf(dateFin));
                ps.setInt(8, jours);
                ps.setString(9, c.getMotif());
                ps.setBoolean(10, false);

                ps.executeUpdate();
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (keys.next()) {
                        c.setId(keys.getLong(1));
                    }
                }
                c.setDossierMedicalId(dossierId != null ? dossierId : requestedId);
                c.setDateEmission(dateDebut);
                c.setDureeReposJours(jours);
                return c;
            }
        } catch (SQLException e) {
            throw new RuntimeException("Erreur SQL certificat : " + e.getMessage(), e);
        } finally {
            closeIfManaged(conn);
        }
    }

    @Override
    public Optional<Certificat> findById(Long id) {
        String sql = SELECT_BASE + "WHERE c.id_certificat = ?";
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
            throw new RuntimeException("Erreur SQL certificat", e);
        } finally {
            closeIfManaged(conn);
        }
    }

    @Override
    public List<Certificat> findByPatientId(Long patientId) {
        String sql = SELECT_BASE + "WHERE dm.id_patient = ? OR c.id_dossier = ? ORDER BY c.id_certificat DESC";
        List<Certificat> list = new ArrayList<>();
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
            throw new RuntimeException("Erreur SQL certificats patient", e);
        } finally {
            closeIfManaged(conn);
        }
    }

    @Override
    public List<Certificat> findAll() {
        String sql = SELECT_BASE + "ORDER BY c.id_certificat DESC";
        List<Certificat> list = new ArrayList<>();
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
            throw new RuntimeException("Erreur SQL chargement certificats", e);
        } finally {
            closeIfManaged(conn);
        }
    }

    @Override
    public Certificat update(Certificat c) {
        String sql = "UPDATE certificats SET date_debut = ?, date_fin = ?, nombre_jours = ?, motif = ? WHERE id_certificat = ?";
        Connection conn = null;
        try {
            conn = acquireConnection();
            int jours = Math.max(1, c.getDureeReposJours());
            LocalDate dateDebut = c.getDateEmission() != null ? c.getDateEmission() : LocalDate.now();
            LocalDate dateFin = dateDebut.plusDays(jours - 1L);

            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setDate(1, Date.valueOf(dateDebut));
                ps.setDate(2, Date.valueOf(dateFin));
                ps.setInt(3, jours);
                ps.setString(4, c.getMotif());
                ps.setLong(5, c.getId());
                ps.executeUpdate();
                return c;
            }
        } catch (SQLException e) {
            throw new RuntimeException("Erreur SQL mise à jour certificat", e);
        } finally {
            closeIfManaged(conn);
        }
    }

    @Override
    public void deleteById(Long id) {
        String sql = "DELETE FROM certificats WHERE id_certificat = ?";
        Connection conn = null;
        try {
            conn = acquireConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setLong(1, id);
                ps.executeUpdate();
            }
        } catch (SQLException e) {
            throw new RuntimeException("Erreur SQL suppression certificat", e);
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

    private Long resolveConsultationIdForDossier(Connection conn, Long dossierId, Long rawId) throws SQLException {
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

    private Certificat mapRow(ResultSet rs) throws SQLException {
        Certificat c = new Certificat();
        c.setId(rs.getLong("id_certificat"));
        Date d = rs.getDate("date_debut");
        if (d != null) {
            c.setDateEmission(d.toLocalDate());
        }
        c.setDureeReposJours(rs.getInt("nombre_jours"));
        c.setMotif(rs.getString("motif"));
        long dossierId = rs.getLong("dm_id");
        c.setDossierMedicalId(rs.wasNull() ? null : dossierId);
        return c;
    }
}