package ma.dentalPro.repository.mySql.cabinet;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Optional;
import ma.dentalPro.config.JdbcConnectionFactory;
import ma.dentalPro.domain.cabinet.Cabinet;
import ma.dentalPro.repository.api.cabinet.CabinetDao;
import ma.dentalPro.shared.RepositoryException;

public class CabinetDaoImpl implements CabinetDao {

    @Override
    public Optional<Cabinet> findCurrentCabinet() {
        String sql = "SELECT id_cabinet, nom, adresse FROM cabinet ORDER BY id_cabinet LIMIT 1";
        try (Connection conn = JdbcConnectionFactory.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            if (rs.next()) {
                return Optional.of(new Cabinet(
                        rs.getLong("id_cabinet"),
                        rs.getString("nom"),
                        rs.getString("adresse")
                ));
            }
            return Optional.empty();
        } catch (SQLException e) {
            throw new RepositoryException("Erreur lors de la lecture du cabinet", e);
        }
    }

    @Override
    public Cabinet save(Cabinet cabinet) {
        String sql = "INSERT INTO cabinet (nom, adresse) VALUES (?, ?)";
        try (Connection conn = JdbcConnectionFactory.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            ps.setString(1, cabinet.getNom());
            ps.setString(2, cabinet.getAdresse());
            ps.executeUpdate();

            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    cabinet.setIdCabinet(keys.getLong(1));
                }
            }
            return cabinet;
        } catch (SQLException e) {
            throw new RepositoryException("Erreur lors de l'enregistrement du cabinet", e);
        }
    }

    @Override
    public Cabinet update(Cabinet cabinet) {
        String sql = "UPDATE cabinet SET nom = ?, adresse = ? WHERE id_cabinet = ?";
        try (Connection conn = JdbcConnectionFactory.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, cabinet.getNom());
            ps.setString(2, cabinet.getAdresse());
            ps.setLong(3, cabinet.getIdCabinet());
            ps.executeUpdate();
            return cabinet;
        } catch (SQLException e) {
            throw new RepositoryException("Erreur lors de la mise a jour du cabinet", e);
        }
    }
}