package ma.dentalPro.repository.mySql;

import ma.dentalPro.domain.Medicament;
import ma.dentalPro.repository.MedicamentRepository;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class MedicamentRepositoryImpl implements MedicamentRepository {

    private Connection getConnection() throws SQLException {
        // بدلي هاد السطر بالطريقة اللي كتاخدي بيها Connection فالمشروع ديالك
        return DriverManager.getConnection("jdbc:mysql://localhost:3306/dentalsoft", "root", "");
    }

    @Override
    public Medicament save(Medicament medicament) {
        String sql = "INSERT INTO medicament (nom, forme, dosage, quantite_stock, prix, date_expiration, fournisseur_id) VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            stmt.setString(1, medicament.getNom());
            stmt.setString(2, medicament.getForme());
            stmt.setString(3, medicament.getDosage());
            stmt.setInt(4, medicament.getQuantiteStock());
            stmt.setBigDecimal(5, medicament.getPrix());
            stmt.setDate(6, medicament.getDateExpiration() != null ? Date.valueOf(medicament.getDateExpiration()) : null);
            if (medicament.getFournisseurId() != null) {
                stmt.setLong(7, medicament.getFournisseurId());
            } else {
                stmt.setNull(7, Types.BIGINT);
            }

            int affectedRows = stmt.executeUpdate();
            if (affectedRows > 0) {
                try (ResultSet keys = stmt.getGeneratedKeys()) {
                    if (keys.next()) {
                        medicament.setId(keys.getLong(1));
                    }
                }
            }
            return medicament;
        } catch (SQLException e) {
            throw new RuntimeException("Erreur lors de l'ajout du médicament", e);
        }
    }

    @Override
    public void update(Medicament medicament) {
        String sql = "UPDATE medicament SET nom = ?, forme = ?, dosage = ?, quantite_stock = ?, prix = ?, date_expiration = ?, fournisseur_id = ? WHERE id = ?";
        try (Connection conn = getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, medicament.getNom());
            stmt.setString(2, medicament.getForme());
            stmt.setString(3, medicament.getDosage());
            stmt.setInt(4, medicament.getQuantiteStock());
            stmt.setBigDecimal(5, medicament.getPrix());
            stmt.setDate(6, medicament.getDateExpiration() != null ? Date.valueOf(medicament.getDateExpiration()) : null);
            if (medicament.getFournisseurId() != null) {
                stmt.setLong(7, medicament.getFournisseurId());
            } else {
                stmt.setNull(7, Types.BIGINT);
            }
            stmt.setLong(8, medicament.getId());

            stmt.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Erreur lors de la mise à jour du médicament", e);
        }
    }

    @Override
    public void deleteById(Long id) {
        String sql = "DELETE FROM medicament WHERE id = ?";
        try (Connection conn = getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setLong(1, id);
            stmt.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException("Erreur lors de la suppression du médicament", e);
        }
    }

    @Override
    public Optional<Medicament> findById(Long id) {
        String sql = "SELECT * FROM medicament WHERE id = ?";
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
            throw new RuntimeException("Erreur lors de la recherche du médicament", e);
        }
    }

    @Override
    public List<Medicament> findAll() {
        String sql = "SELECT * FROM medicament";
        List<Medicament> list = new ArrayList<>();
        try (Connection conn = getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {

            while (rs.next()) {
                list.add(mapRow(rs));
            }
            return list;
        } catch (SQLException e) {
            throw new RuntimeException("Erreur lors de la récupération des médicaments", e);
        }
    }

    @Override
    public List<Medicament> findByFournisseurId(Long fournisseurId) {
        String sql = "SELECT * FROM medicament WHERE fournisseur_id = ?";
        List<Medicament> list = new ArrayList<>();
        try (Connection conn = getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setLong(1, fournisseurId);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
            return list;
        } catch (SQLException e) {
            throw new RuntimeException("Erreur lors de la recherche des médicaments par fournisseur", e);
        }
    }

    private Medicament mapRow(ResultSet rs) throws SQLException {
        Medicament m = new Medicament();
        m.setId(rs.getLong("id"));
        m.setNom(rs.getString("nom"));
        m.setForme(rs.getString("forme"));
        m.setDosage(rs.getString("dosage"));
        m.setQuantiteStock(rs.getInt("quantite_stock"));
        m.setPrix(rs.getBigDecimal("prix"));
        Date exp = rs.getDate("date_expiration");
        if (exp != null) {
            m.setDateExpiration(exp.toLocalDate());
        }
        long fId = rs.getLong("fournisseur_id");
        if (!rs.wasNull()) {
            m.setFournisseurId(fId);
        }
        return m;
    }
}