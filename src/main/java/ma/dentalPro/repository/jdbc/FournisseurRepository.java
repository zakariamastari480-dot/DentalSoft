package ma.dentalPro.repository.jdbc;

import ma.dentalPro.config.ApplicationContext;
import ma.dentalPro.domain.Fournisseur.Fournisseur;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class FournisseurRepository {

    private final Connection connection;

    public FournisseurRepository(Connection connection) {
        this.connection = connection;
    }

    public FournisseurRepository() {
        this(ApplicationContext.getInstance().getBean(Connection.class));
    }

    public Optional<Fournisseur> findById(Long id) {
        String sql = "SELECT * FROM fournisseurs WHERE id = ?";
        try (PreparedStatement stmt = JdbcUtil.prepareStatement(connection, sql, false, id);
             ResultSet rs = stmt.executeQuery()) {
            if (rs.next()) {
                return Optional.of(mapRow(rs));
            }
            return Optional.empty();
        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException("Erreur lors de la recherche du fournisseur par id : " + id, e);
        }
    }

    public List<Fournisseur> findAll() {
        List<Fournisseur> list = new ArrayList<>();
        String sql = "SELECT * FROM fournisseurs";
        try (PreparedStatement stmt = JdbcUtil.prepareStatement(connection, sql, false);
             ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                list.add(mapRow(rs));
            }
            return list;
        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException("Erreur lors de la récupération des fournisseurs", e);
        }
    }

    public Fournisseur save(Fournisseur fournisseur) {
        String sql = "INSERT INTO fournisseurs (nom, telephone, email, adresse) VALUES (?, ?, ?, ?)";
        try (PreparedStatement stmt = JdbcUtil.prepareStatement(
                connection,
                sql,
                true,
                fournisseur.getNom(),
                fournisseur.getTelephone(),
                fournisseur.getEmail(),
                fournisseur.getAdresse()
        )) {
            int affectedRows = stmt.executeUpdate();
            JdbcUtil.logAffectedRows("INSERT Fournisseur", affectedRows);

            try (ResultSet keys = stmt.getGeneratedKeys()) {
                if (keys.next()) {
                    fournisseur.setId(keys.getLong(1));
                }
            }
            return fournisseur;
        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException("Erreur lors de l'enregistrement du fournisseur", e);
        }
    }

    public boolean deleteById(Long id) {
        String sql = "DELETE FROM fournisseurs WHERE id = ?";
        try (PreparedStatement stmt = JdbcUtil.prepareStatement(connection, sql, false, id)) {
            int affectedRows = stmt.executeUpdate();
            JdbcUtil.logAffectedRows("DELETE Fournisseur", affectedRows);
            return affectedRows > 0;
        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException("Erreur lors de la suppression du fournisseur : " + id, e);
        }
    }

    private Fournisseur mapRow(ResultSet rs) throws SQLException {
        Fournisseur f = new Fournisseur();
        f.setId(rs.getLong("id"));
        f.setNom(rs.getString("nom"));
        f.setTelephone(rs.getString("telephone"));
        f.setEmail(rs.getString("email"));
        f.setAdresse(rs.getString("adresse"));
        return f;
    }
}