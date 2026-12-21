package ma.dentalPro.repository.jdbc;

import ma.dentalPro.config.ApplicationContext;
import ma.dentalPro.domain.ordonnances.Certificat;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class CertificatRepository {

    private final Connection connection;

    public CertificatRepository(Connection connection) {
        this.connection = connection;
    }

    public CertificatRepository() {
        this(ApplicationContext.getInstance().getBean(Connection.class));
    }

    public Optional<Certificat> findById(Long id) {
        String sql = "SELECT * FROM certificats WHERE id = ?";
        try (PreparedStatement stmt = JdbcUtil.prepareStatement(connection, sql, false, id);
             ResultSet rs = stmt.executeQuery()) {
            if (rs.next()) {
                return Optional.of(mapRow(rs));
            }
            return Optional.empty();
        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException("Erreur lors de la recherche du certificat par id : " + id, e);
        }
    }

    public List<Certificat> findAll() {
        List<Certificat> list = new ArrayList<>();
        String sql = "SELECT * FROM certificats";
        try (PreparedStatement stmt = JdbcUtil.prepareStatement(connection, sql, false);
             ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                list.add(mapRow(rs));
            }
            return list;
        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException("Erreur lors de la récupération des certificats", e);
        }
    }

    public Certificat save(Certificat certificat) {
        String sql = "INSERT INTO certificats (patient_id, medecin_id, dossier_medical_id, date_debut, date_fin, duree_jours, motif, observations) VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement stmt = JdbcUtil.prepareStatement(
                connection,
                sql,
                true,
                certificat.getPatientId(),
                certificat.getMedecinId(),
                certificat.getDossierMedicalId(),
                certificat.getDateDebut() != null ? Date.valueOf(certificat.getDateDebut()) : null,
                certificat.getDateFin() != null ? Date.valueOf(certificat.getDateFin()) : null,
                certificat.getDureeJours(),
                certificat.getMotif(),
                certificat.getObservations()
        )) {
            int affectedRows = stmt.executeUpdate();
            JdbcUtil.logAffectedRows("INSERT Certificat", affectedRows);

            try (ResultSet keys = stmt.getGeneratedKeys()) {
                if (keys.next()) {
                    certificat.setId(keys.getLong(1));
                }
            }
            return certificat;
        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException("Erreur lors de l'enregistrement du certificat", e);
        }
    }

    public boolean deleteById(Long id) {
        String sql = "DELETE FROM certificats WHERE id = ?";
        try (PreparedStatement stmt = JdbcUtil.prepareStatement(connection, sql, false, id)) {
            int affectedRows = stmt.executeUpdate();
            JdbcUtil.logAffectedRows("DELETE Certificat", affectedRows);
            return affectedRows > 0;
        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException("Erreur lors de la suppression du certificat : " + id, e);
        }
    }

    private Certificat mapRow(ResultSet rs) throws SQLException {
        Certificat c = new Certificat();
        c.setId(rs.getLong("id"));
        c.setPatientId((Long) rs.getObject("patient_id"));
        c.setMedecinId((Long) rs.getObject("medecin_id"));
        c.setDossierMedicalId((Long) rs.getObject("dossier_medical_id"));
        Date debut = rs.getDate("date_debut");
        if (debut != null) {
            c.setDateDebut(debut.toLocalDate());
        }
        Date fin = rs.getDate("date_fin");
        if (fin != null) {
            c.setDateFin(fin.toLocalDate());
        }
        c.setDureeJours(rs.getInt("duree_jours"));
        c.setMotif(rs.getString("motif"));
        c.setObservations(rs.getString("observations"));
        return c;
    }
}