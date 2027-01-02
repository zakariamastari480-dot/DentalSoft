package ma.dentalPro.repository.mySql.Ordonnances;

import ma.dentalPro.domain.ordonnances.Ordonnance;
import ma.dentalPro.repository.api.Ordonnances.OrdonnanceRepository;

import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class OrdonnanceRepositoryImpl implements OrdonnanceRepository {

    private final Connection connection;

    public OrdonnanceRepositoryImpl(Connection connection) {
        this.connection = connection;
    }

    @Override
    public List<Ordonnance> findAll() {
        String sql = "SELECT * FROM ordonnances ORDER BY id_ordonnance DESC";
        List<Ordonnance> list = new ArrayList<>();
        try (PreparedStatement ps = connection.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapRow(rs));
            }
            return list;
        } catch (SQLException e) {
            throw new RuntimeException("Erreur lors du chargement des ordonnances", e);
        }
    }

    @Override
    public Ordonnance findById(Long id) {
        String sql = "SELECT * FROM ordonnances WHERE id_ordonnance = ?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapRow(rs);
                }
            }
            return null;
        } catch (SQLException e) {
            throw new RuntimeException("Erreur lors de la recherche de l'ordonnance", e);
        }
    }

    @Override
    public Ordonnance save(Ordonnance entity) {
        String sql = "INSERT INTO ordonnances (id_consultation, id_medecin, reference, date_emission, validee) VALUES (?, ?, ?, ?, ?)";
        try (PreparedStatement ps = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            if (entity.getConsultationId() != null) {
                ps.setLong(1, entity.getConsultationId());
            } else {
                ps.setNull(1, Types.BIGINT);
            }
            if (entity.getMedecinId() != null) {
                ps.setLong(2, entity.getMedecinId());
            } else {
                ps.setNull(2, Types.BIGINT);
            }
            ps.setString(3, entity.getReference());
            ps.setDate(4, entity.getDateEmission() != null ? Date.valueOf(entity.getDateEmission()) : Date.valueOf(LocalDate.now()));
            ps.setBoolean(5, entity.isValidee());

            ps.executeUpdate();

            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    entity.setId(keys.getLong(1));
                }
            }
            return entity;
        } catch (SQLException e) {
            throw new RuntimeException("Erreur lors de l'ajout de l'ordonnance", e);
        }
    }

    @Override
    public boolean update(Ordonnance entity) {
        String sql = "UPDATE ordonnances SET id_consultation = ?, id_medecin = ?, reference = ?, date_emission = ?, validee = ? WHERE id_ordonnance = ?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            if (entity.getConsultationId() != null) {
                ps.setLong(1, entity.getConsultationId());
            } else {
                ps.setNull(1, Types.BIGINT);
            }
            if (entity.getMedecinId() != null) {
                ps.setLong(2, entity.getMedecinId());
            } else {
                ps.setNull(2, Types.BIGINT);
            }
            ps.setString(3, entity.getReference());
            ps.setDate(4, entity.getDateEmission() != null ? Date.valueOf(entity.getDateEmission()) : null);
            ps.setBoolean(5, entity.isValidee());
            ps.setLong(6, entity.getId());

            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new RuntimeException("Erreur lors de la mise à jour de l'ordonnance", e);
        }
    }

    @Override
    public boolean delete(Ordonnance element) {
        if (element == null || element.getId() == null) return false;
        return deleteById(element.getId());
    }

    @Override
    public boolean deleteById(Long id) {
        String sql = "DELETE FROM ordonnances WHERE id_ordonnance = ?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setLong(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new RuntimeException("Erreur lors de la suppression de l'ordonnance", e);
        }
    }

    @Override
    public List<Ordonnance> findByConsultationId(Long consultationId) {
        String sql = "SELECT * FROM ordonnances WHERE id_consultation = ? ORDER BY date_emission DESC";
        List<Ordonnance> list = new ArrayList<>();
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setLong(1, consultationId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
            return list;
        } catch (SQLException e) {
            throw new RuntimeException("Erreur lors du filtrage des ordonnances par consultation", e);
        }
    }

    @Override
    public List<Ordonnance> findByMedecinId(Long medecinId) {
        String sql = "SELECT * FROM ordonnances WHERE id_medecin = ? ORDER BY date_emission DESC";
        List<Ordonnance> list = new ArrayList<>();
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setLong(1, medecinId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
            return list;
        } catch (SQLException e) {
            throw new RuntimeException("Erreur lors du filtrage des ordonnances par médecin", e);
        }
    }

    @Override
    public List<Ordonnance> findByDateEmission(LocalDate dateEmission) {
        String sql = "SELECT * FROM ordonnances WHERE date_emission = ?";
        List<Ordonnance> list = new ArrayList<>();
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setDate(1, Date.valueOf(dateEmission));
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

    private Ordonnance mapRow(ResultSet rs) throws SQLException {
        Ordonnance o = new Ordonnance();
        o.setId(rs.getLong("id_ordonnance"));

        long consultationId = rs.getLong("id_consultation");
        o.setConsultationId(rs.wasNull() ? null : consultationId);

        long medecinId = rs.getLong("id_medecin");
        o.setMedecinId(rs.wasNull() ? null : medecinId);

        o.setReference(rs.getString("reference"));

        Date d = rs.getDate("date_emission");
        o.setDateEmission(d != null ? d.toLocalDate() : null);

        o.setValidee(rs.getBoolean("validee"));
        return o;
    }
}