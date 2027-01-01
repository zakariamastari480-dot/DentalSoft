package ma.dentalPro.repository.mySql.Certificats;

import ma.dentalPro.domain.Certificats.Certificat;
import ma.dentalPro.repository.api.Certificats.CertificatRepository;

import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class CertificatRepositoryImpl implements CertificatRepository {

    private final Connection connection;

    public CertificatRepositoryImpl(Connection connection) {
        this.connection = connection;
    }

    @Override
    public List<Certificat> findAll() {
        String sql = "SELECT * FROM certificats ORDER BY id DESC";
        List<Certificat> list = new ArrayList<>();
        try (PreparedStatement ps = connection.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapRow(rs));
            }
            return list;
        } catch (SQLException e) {
            throw new RuntimeException("Erreur lors du chargement des certificats", e);
        }
    }

    @Override
    public Certificat findById(Long id) {
        String sql = "SELECT * FROM certificats WHERE id = ?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapRow(rs);
                }
            }
            return null;
        } catch (SQLException e) {
            throw new RuntimeException("Erreur lors de la recherche du certificat", e);
        }
    }

    @Override
    public Certificat save(Certificat entity) {
        String sql = "INSERT INTO certificats (date_debut, date_fin, duree, note_medecin, id_dossier_medical) VALUES (?, ?, ?, ?, ?)";
        try (PreparedStatement ps = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setDate(1, entity.getDateDebut() != null ? Date.valueOf(entity.getDateDebut()) : null);
            ps.setDate(2, entity.getDateFin() != null ? Date.valueOf(entity.getDateFin()) : null);
            ps.setInt(3, entity.getDuree());
            ps.setString(4, entity.getNoteMedecin());
            if (entity.getDossierMedicalId() != null) {
                ps.setLong(5, entity.getDossierMedicalId());
            } else {
                ps.setNull(5, Types.BIGINT);
            }
            ps.executeUpdate();

            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    entity.setId(keys.getLong(1));
                }
            }
            return entity;
        } catch (SQLException e) {
            throw new RuntimeException("Erreur lors de l'ajout du certificat", e);
        }
    }

    @Override
    public boolean update(Certificat entity) {
        String sql = "UPDATE certificats SET date_debut = ?, date_fin = ?, duree = ?, note_medecin = ?, id_dossier_medical = ? WHERE id = ?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setDate(1, entity.getDateDebut() != null ? Date.valueOf(entity.getDateDebut()) : null);
            ps.setDate(2, entity.getDateFin() != null ? Date.valueOf(entity.getDateFin()) : null);
            ps.setInt(3, entity.getDuree());
            ps.setString(4, entity.getNoteMedecin());
            if (entity.getDossierMedicalId() != null) {
                ps.setLong(5, entity.getDossierMedicalId());
            } else {
                ps.setNull(5, Types.BIGINT);
            }
            ps.setLong(6, entity.getId());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new RuntimeException("Erreur lors de la mise à jour du certificat", e);
        }
    }

    @Override
    public boolean delete(Certificat element) {
        if (element == null || element.getId() == null) return false;
        return deleteById(element.getId());
    }

    @Override
    public boolean deleteById(Long id) {
        String sql = "DELETE FROM certificats WHERE id = ?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setLong(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new RuntimeException("Erreur lors de la suppression du certificat", e);
        }
    }

    @Override
    public List<Certificat> findByDossierMedicalId(Long dossierMedicalId) {
        String sql = "SELECT * FROM certificats WHERE id_dossier_medical = ? ORDER BY date_debut DESC";
        List<Certificat> list = new ArrayList<>();
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setLong(1, dossierMedicalId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
            return list;
        } catch (SQLException e) {
            throw new RuntimeException("Erreur lors du filtrage des certificats", e);
        }
    }

    @Override
    public List<Certificat> findByDateDebutBetween(LocalDate start, LocalDate end) {
        String sql = "SELECT * FROM certificats WHERE date_debut BETWEEN ? AND ?";
        List<Certificat> list = new ArrayList<>();
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setDate(1, Date.valueOf(start));
            ps.setDate(2, Date.valueOf(end));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
            return list;
        } catch (SQLException e) {
            throw new RuntimeException("Erreur lors de la recherche par date", e);
        }
    }

    private Certificat mapRow(ResultSet rs) throws SQLException {
        Certificat c = new Certificat();
        c.setId(rs.getLong("id"));
        Date dDebut = rs.getDate("date_debut");
        Date dFin = rs.getDate("date_fin");
        c.setDateDebut(dDebut != null ? dDebut.toLocalDate() : null);
        c.setDateFin(dFin != null ? dFin.toLocalDate() : null);
        c.setDuree(rs.getInt("duree"));
        c.setNoteMedecin(rs.getString("note_medecin"));
        long dossierId = rs.getLong("id_dossier_medical");
        c.setDossierMedicalId(rs.wasNull() ? null : dossierId);
        return c;
    }
}