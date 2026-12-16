package ma.dentalPro.repository.mySql;

import ma.dentalPro.domain.Fournisseur;
import ma.dentalPro.repository.FournisseurRepository;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class FournisseurRepositoryImpl implements FournisseurRepository {

    private Connection getConnection() throws SQLException {

        return DriverManager.getConnection("jdbc:mysql://localhost:3306/dentalsoft", "root", "");
    }

    @Override
    public Fournisseur save(Fournisseur fournisseur) {
        String sql = "INSERT INTO fournisseur (nom, telephone, email, adresse) VALUES (?, ?, ?, ?)";
        try (Connection conn = getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            stmt.setString(1, fournisseur.getNom());
            stmt.setString(2, fournisseur.getTelephone());
            stmt.setString(3, fournisseur.getEmail());
            stmt.setString(4, fournisseur.getAdresse());

            int affectedRows = stmt.executeUpdate();
            if (affectedRows > 0) {
                try (ResultSet keys = stmt.getGeneratedKeys()) {
                    if (keys.next()) {
                        fournisseur.setId(keys.getLong(1));
                    }
                }
            }
            return fournisseur;
        } catch (SQLException e) {
            throw new RuntimeException("Erreur lors de l'ajout du fournisseur", e);
        }
    }

    @Override
    public void update(Fournisseur fournisseur) {
        String sql = "UPDATE fournisseur SET nom = ?, telephone = ?, email = ?, adresse = ? WHERE id = ?";
        try (Connection conn = getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, fournisseur.getNom());
            stmt.setString(2, fournisseur.getTelephone());
            stmt.setString(3, fournisseur.getEmail());
            stmt.setString(4, fournisseur.getAdresse());
            stmt.setLong(5, fournisseur.getId());

            stmt.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Erreur lors de la mise à jour du fournisseur", e);
        }
    }

    @Override
    public void deleteById(Long id) {
        String sql = "DELETE FROM fournisseur WHERE id = ?";
        try (Connection conn = getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setLong(1, id);
            stmt.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Erreur lors de la suppression du fournisseur", e);
        }
    }

    @Override
    public Optional<Fournisseur> findById(Long id) {
        String sql = "SELECT * FROM fournisseur WHERE id = ?";
        try (Connection conn = getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setLong(1, id);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRow(rs));
                }
            }
            return Optional.empty();
        } catch (SQLException e) {
            throw new RuntimeException("Erreur lors de la recherche du fournisseur", e);
        }
    }

    @Override
    public List<Fournisseur> findAll() {
        String sql = "SELECT * FROM fournisseur";
        List<Fournisseur> list = new ArrayList<>();
        try (Connection conn = getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {

            while (rs.next()) {
                list.add(mapRow(rs));
            }
            return list;
        } catch (SQLException e) {
            throw new RuntimeException("Erreur lors de la récupération des fournisseurs", e);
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