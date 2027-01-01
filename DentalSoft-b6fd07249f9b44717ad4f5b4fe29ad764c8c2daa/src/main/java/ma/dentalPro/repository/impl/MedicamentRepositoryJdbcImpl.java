package ma.dentalPro.repository.impl;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import ma.dentalPro.config.DatabaseConnection;
import ma.dentalPro.domain.Medicament;
import ma.dentalPro.repository.MedicamentRepository;

public class MedicamentRepositoryJdbcImpl implements MedicamentRepository {

    private final Connection externalConnection;

    public MedicamentRepositoryJdbcImpl() {
        this.externalConnection = null;
    }

    public MedicamentRepositoryJdbcImpl(Connection connection) {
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
    public Medicament save(Medicament m) {
        String sql = "INSERT INTO medicaments (nom_commercial, molecule, dosage, forme, actif) VALUES (?, ?, ?, ?, ?)";
        Connection conn = null;
        try {
            conn = acquireConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                ps.setString(1, m.getNomCommercial());
                ps.setString(2, m.getMolecule());
                ps.setString(3, m.getDosage());
                ps.setString(4, m.getForme());
                ps.setBoolean(5, m.isActif());

                ps.executeUpdate();
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (keys.next()) {
                        m.setIdMedicament(keys.getLong(1));
                    }
                }
                return m;
            }
        } catch (SQLException e) {
            throw new RuntimeException("Erreur SQL lors de l'enregistrement du médicament", e);
        } finally {
            closeIfManaged(conn);
        }
    }

    @Override
    public Optional<Medicament> findById(Long id) {
        String sql = "SELECT * FROM medicaments WHERE id_medicament = ?";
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
            throw new RuntimeException("Erreur SQL lors de la recherche du médicament", e);
        } finally {
            closeIfManaged(conn);
        }
    }

    @Override
    public List<Medicament> findAll() {
        String sql = "SELECT * FROM medicaments WHERE actif = TRUE ORDER BY id_medicament DESC";
        List<Medicament> list = new ArrayList<>();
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
            throw new RuntimeException("Erreur SQL lors du chargement des médicaments", e);
        } finally {
            closeIfManaged(conn);
        }
    }

    @Override
    public Medicament update(Medicament m) {
        if (m == null || m.getIdMedicament() == null) {
            throw new IllegalArgumentException("L'identifiant du médicament est obligatoire pour la mise à jour");
        }
        String sql = "UPDATE medicaments SET nom_commercial = ?, molecule = ?, dosage = ?, forme = ?, actif = ? WHERE id_medicament = ?";
        Connection conn = null;
        try {
            conn = acquireConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, m.getNomCommercial());
                ps.setString(2, m.getMolecule());
                ps.setString(3, m.getDosage());
                ps.setString(4, m.getForme());
                ps.setBoolean(5, m.isActif());
                ps.setLong(6, m.getIdMedicament());

                int updated = ps.executeUpdate();
                if (updated == 0) {
                    throw new IllegalArgumentException("Médicament introuvable pour mise à jour : " + m.getIdMedicament());
                }
                return m;
            }
        } catch (SQLException e) {
            throw new RuntimeException("Erreur SQL lors de la mise à jour du médicament", e);
        } finally {
            closeIfManaged(conn);
        }
    }

    @Override
    public boolean deleteById(Long id) {
        if (id == null) {
            return false;
        }
        String sql = "DELETE FROM medicaments WHERE id_medicament = ?";
        Connection conn = null;
        try {
            conn = acquireConnection();
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setLong(1, id);
                return ps.executeUpdate() > 0;
            }
        } catch (SQLException e) {
            throw new RuntimeException("Erreur SQL lors de la suppression du médicament", e);
        } finally {
            closeIfManaged(conn);
        }
    }

    private Medicament mapRow(ResultSet rs) throws SQLException {
        Medicament m = new Medicament();
        m.setIdMedicament(rs.getLong("id_medicament"));
        m.setNomCommercial(rs.getString("nom_commercial"));
        m.setMolecule(rs.getString("molecule"));
        m.setDosage(rs.getString("dosage"));
        m.setForme(rs.getString("forme"));
        m.setActif(rs.getBoolean("actif"));
        return m;
    }
}