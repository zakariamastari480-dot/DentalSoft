package ma.dentalPro.repository.jdbc;

import ma.dentalPro.config.ApplicationContext;
import ma.dentalPro.domain.medicaments.Medicament;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class MedicamentRepository {

    private final Connection connection;

    public MedicamentRepository(Connection connection) {
        this.connection = connection;
    }

    public MedicamentRepository() {
        this(ApplicationContext.getInstance().getBean(Connection.class));
    }

    public Optional<Medicament> findById(Long id) {
        String sql = "SELECT * FROM medicaments WHERE id = ?";
        try (PreparedStatement stmt = JdbcUtil.prepareStatement(connection, sql, false, id);
             ResultSet rs = stmt.executeQuery()) {
            if (rs.next()) {
                return Optional.of(mapRow(rs));
            }
            return Optional.empty();
        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException("Erreur lors de la recherche du medicament par id : " + id, e);
        }
    }

    public List<Medicament> findAll() {
        List<Medicament> list = new ArrayList<>();
        String sql = "SELECT * FROM medicaments";
        try (PreparedStatement stmt = JdbcUtil.prepareStatement(connection, sql, false);
             ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                list.add(mapRow(rs));
            }
            return list;
        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException("Erreur lors de la récupération des medicaments", e);
        }
    }

    public Medicament save(Medicament medicament) {
        String sql = "INSERT INTO medicaments (code, libelle, description, actif) VALUES (?, ?, ?, ?)";
        try (PreparedStatement stmt = JdbcUtil.prepareStatement(
                connection,
                sql,
                true,
                medicament.getCode(),
                medicament.getLibelle(),
                medicament.getDescription(),
                medicament.isActif()
        )) {
            int affectedRows = stmt.executeUpdate();
            JdbcUtil.logAffectedRows("INSERT Medicament", affectedRows);

            try (ResultSet keys = stmt.getGeneratedKeys()) {
                if (keys.next()) {
                    medicament.setId(keys.getLong(1));
                }
            }
            return medicament;
        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException("Erreur lors de l'enregistrement du medicament", e);
        }
    }

    public boolean deleteById(Long id) {
        String sql = "DELETE FROM medicaments WHERE id = ?";
        try (PreparedStatement stmt = JdbcUtil.prepareStatement(connection, sql, false, id)) {
            int affectedRows = stmt.executeUpdate();
            JdbcUtil.logAffectedRows("DELETE Medicament", affectedRows);
            return affectedRows > 0;
        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException("Erreur lors de la suppression du medicament : " + id, e);
        }
    }

    private Medicament mapRow(ResultSet rs) throws SQLException {
        Medicament m = new Medicament();
        m.setId(rs.getLong("id"));
        m.setCode(rs.getString("code"));
        m.setLibelle(rs.getString("libelle"));
        m.setDescription(rs.getString("description"));
        m.setActif(rs.getBoolean("actif"));
        return m;
    }
}