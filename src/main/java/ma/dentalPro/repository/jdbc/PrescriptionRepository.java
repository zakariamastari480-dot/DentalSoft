package ma.dentalPro.repository.jdbc;

import ma.dentalPro.config.ApplicationContext;
import ma.dentalPro.domain.ordonnances.Prescription;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class PrescriptionRepository {

    private final Connection connection;

    public PrescriptionRepository(Connection connection) {
        this.connection = connection;
    }

    public PrescriptionRepository() {
        this(ApplicationContext.getInstance().getBean(Connection.class));
    }

    public Optional<Prescription> findById(Long id) {
        String sql = "SELECT * FROM prescriptions WHERE id = ?";
        try (PreparedStatement stmt = JdbcUtil.prepareStatement(connection, sql, false, id);
             ResultSet rs = stmt.executeQuery()) {
            if (rs.next()) {
                return Optional.of(mapRow(rs));
            }
            return Optional.empty();
        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException("Erreur lors de la recherche de la prescription par id : " + id, e);
        }
    }

    public List<Prescription> findAll() {
        List<Prescription> list = new ArrayList<>();
        String sql = "SELECT * FROM prescriptions";
        try (PreparedStatement stmt = JdbcUtil.prepareStatement(connection, sql, false);
             ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                list.add(mapRow(rs));
            }
            return list;
        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException("Erreur lors de la récupération des prescriptions", e);
        }
    }

    public Prescription save(Prescription prescription) {
        boolean isUpdate = prescription.getId() != null && prescription.getId() > 0;
        String sql = isUpdate
                ? "UPDATE prescriptions SET ordonnance_id = ?, medicament_id = ?, posologie = ?, duree = ?, instructions = ?, quantite = ? WHERE id = ?"
                : "INSERT INTO prescriptions (ordonnance_id, medicament_id, posologie, duree, instructions, quantite) VALUES (?, ?, ?, ?, ?, ?)";

        try (PreparedStatement stmt = isUpdate
                ? JdbcUtil.prepareStatement(
                connection,
                sql,
                false,
                prescription.getOrdonnanceId(),
                prescription.getMedicamentId(),
                prescription.getPosologie(),
                prescription.getDuree(),
                prescription.getInstructions(),
                prescription.getQuantite(),
                prescription.getId()
        )
                : JdbcUtil.prepareStatement(
                connection,
                sql,
                true,
                prescription.getOrdonnanceId(),
                prescription.getMedicamentId(),
                prescription.getPosologie(),
                prescription.getDuree(),
                prescription.getInstructions(),
                prescription.getQuantite()
        )) {
            int affectedRows = stmt.executeUpdate();
            JdbcUtil.logAffectedRows(isUpdate ? "UPDATE Prescription" : "INSERT Prescription", affectedRows);

            if (!isUpdate) {
                try (ResultSet keys = stmt.getGeneratedKeys()) {
                    if (keys.next()) {
                        prescription.setId(keys.getLong(1));
                    }
                }
            }
            return prescription;
        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException("Erreur lors de l'enregistrement de la prescription", e);
        }
    }

    public boolean deleteById(Long id) {
        String sql = "DELETE FROM prescriptions WHERE id = ?";
        try (PreparedStatement stmt = JdbcUtil.prepareStatement(connection, sql, false, id)) {
            int affectedRows = stmt.executeUpdate();
            JdbcUtil.logAffectedRows("DELETE Prescription", affectedRows);
            return affectedRows > 0;
        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException("Erreur lors de la suppression de la prescription : " + id, e);
        }
    }

    private Prescription mapRow(ResultSet rs) throws SQLException {
        Prescription p = new Prescription();
        p.setId(rs.getLong("id"));
        p.setOrdonnanceId((Long) rs.getObject("ordonnance_id"));
        p.setMedicamentId((Long) rs.getObject("medicament_id"));
        p.setPosologie(rs.getString("posologie"));
        p.setDuree(rs.getString("duree"));
        p.setInstructions(rs.getString("instructions"));
        p.setQuantite(rs.getInt("quantite"));
        return p;
    }
}