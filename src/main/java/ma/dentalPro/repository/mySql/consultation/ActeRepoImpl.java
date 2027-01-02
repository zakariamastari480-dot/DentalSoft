package ma.dentalPro.repository.mySql.consultation;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import ma.dentalPro.domain.consultation.Acte;
import ma.dentalPro.repository.api.consultation.ActeRepo;
import ma.dentalPro.repository.jdbc.JdbcUtil;
import ma.dentalPro.shared.RepositoryException;

public class ActeRepoImpl implements ActeRepo {

    private static final String SELECT_COLUMNS = """
            id_acte, code, libelle, categorie, tarif_base, acte_global, actif
            """;

    private final Connection connection;

    public ActeRepoImpl(Connection connection) {
        this.connection = connection;
    }

    @Override
    public List<Acte> findAll() {
        return findActes("SELECT " + SELECT_COLUMNS + " FROM actes ORDER BY id_acte");
    }

    @Override
    public Acte findById(Long id) {
        if (id == null) return null;
        var list = findActes("SELECT " + SELECT_COLUMNS + " FROM actes WHERE id_acte = ?", id);
        return list.isEmpty() ? null : list.getFirst();
    }

    @Override
    public Acte findByCode(String code) {
        if (code == null || code.isBlank()) return null;
        var list = findActes("SELECT " + SELECT_COLUMNS + " FROM actes WHERE code = ?", code.trim());
        return list.isEmpty() ? null : list.getFirst();
    }

    @Override
    public List<Acte> findActifs() {
        return findActes("SELECT " + SELECT_COLUMNS + " FROM actes WHERE actif = TRUE ORDER BY libelle");
    }

    @Override
    public List<Acte> searchByLibelleOrCategorie(String motCle) {
        String motif = "%" + (motCle == null ? "" : motCle.trim()) + "%";
        return findActes(
                "SELECT " + SELECT_COLUMNS + """
                 FROM actes
                 WHERE LOWER(libelle) LIKE LOWER(?) OR LOWER(categorie) LIKE LOWER(?) OR LOWER(code) LIKE LOWER(?)
                 ORDER BY libelle
                """,
                motif, motif, motif
        );
    }

    @Override
    public Acte save(Acte acte) {
        requireActe(acte);
        String sql = """
                INSERT INTO actes (code, libelle, categorie, tarif_base, acte_global, actif)
                VALUES (?, ?, ?, ?, ?, ?)
                """;
        PreparedStatement statement = null;
        ResultSet generatedKeys = null;
        try {
            statement = JdbcUtil.prepareStatement(connection, sql, true, acteParameters(acte));
            int affectedRows = statement.executeUpdate();
            JdbcUtil.logAffectedRows("Ajout de l'acte", affectedRows);
            if (affectedRows == 0) {
                throw new RepositoryException("Aucun acte n'a été ajouté");
            }
            generatedKeys = statement.getGeneratedKeys();
            if (!generatedKeys.next()) {
                throw new RepositoryException("MySQL n'a retourné aucun identifiant d'acte");
            }
            acte.setIdActe(generatedKeys.getLong(1));
            return acte;
        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException("Erreur pendant l'enregistrement de l'acte", e);
        } finally {
            JdbcUtil.closeResource(generatedKeys);
            JdbcUtil.closeResource(statement);
        }
    }

    @Override
    public boolean update(Acte acte) {
        if (acte == null || acte.getIdActe() == null) return false;
        requireActe(acte);
        String sql = """
                UPDATE actes
                SET code = ?, libelle = ?, categorie = ?, tarif_base = ?, acte_global = ?, actif = ?
                WHERE id_acte = ?
                """;
        PreparedStatement statement = null;
        try {
            Object[] base = acteParameters(acte);
            Object[] params = new Object[base.length + 1];
            System.arraycopy(base, 0, params, 0, base.length);
            params[base.length] = acte.getIdActe();

            statement = JdbcUtil.prepareStatement(connection, sql, false, params);
            int affectedRows = statement.executeUpdate();
            JdbcUtil.logAffectedRows("Modification de l'acte", affectedRows);
            return affectedRows > 0;
        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException("Erreur pendant la modification de l'acte " + acte.getIdActe(), e);
        } finally {
            JdbcUtil.closeResource(statement);
        }
    }

    @Override
    public boolean delete(Acte acte) {
        return acte != null && deleteById(acte.getIdActe());
    }

    @Override
    public boolean deleteById(Long id) {
        if (id == null) return false;
        PreparedStatement statement = null;
        try {
            statement = JdbcUtil.prepareStatement(connection, "DELETE FROM actes WHERE id_acte = ?", false, id);
            int affectedRows = statement.executeUpdate();
            JdbcUtil.logAffectedRows("Suppression de l'acte", affectedRows);
            return affectedRows > 0;
        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException("Erreur pendant la suppression de l'acte " + id, e);
        } finally {
            JdbcUtil.closeResource(statement);
        }
    }

    private List<Acte> findActes(String sql, Object... parameters) {
        List<Acte> actes = new ArrayList<>();
        PreparedStatement statement = null;
        ResultSet rs = null;
        try {
            statement = JdbcUtil.prepareStatement(connection, sql, false, parameters);
            rs = statement.executeQuery();
            while (rs.next()) {
                actes.add(mapActe(rs));
            }
            return actes;
        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException("Erreur pendant la lecture des actes", e);
        } finally {
            JdbcUtil.closeResource(rs);
            JdbcUtil.closeResource(statement);
        }
    }

    private Acte mapActe(ResultSet rs) throws SQLException {
        BigDecimal tarif = rs.getBigDecimal("tarif_base");
        return Acte.builder()
                .idActe(rs.getLong("id_acte"))
                .code(rs.getString("code"))
                .libelle(rs.getString("libelle"))
                .categorie(rs.getString("categorie"))
                .tarifBase(tarif != null ? tarif : BigDecimal.ZERO)
                .acteGlobal(rs.getBoolean("acte_global"))
                .actif(rs.getBoolean("actif"))
                .build();
    }

    private Object[] acteParameters(Acte acte) {
        BigDecimal tarif = acte.getTarifBase() != null ? acte.getTarifBase() : BigDecimal.ZERO;
        return new Object[] {
                acte.getCode(),
                acte.getLibelle(),
                acte.getCategorie(),
                tarif,
                acte.isActeGlobal(),
                acte.isActif()
        };
    }

    private void requireActe(Acte acte) {
        if (acte == null) {
            throw new IllegalArgumentException("L'acte est obligatoire");
        }
        if (acte.getLibelle() == null || acte.getLibelle().isBlank()) {
            throw new IllegalArgumentException("Le libellé de l'acte est obligatoire");
        }
        if (acte.getTarifBase() == null || acte.getTarifBase().compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Le tarif de base doit être positif ou nul");
        }
    }
}