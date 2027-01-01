package ma.dentalPro.repository.mySql.consultation;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;
import ma.dentalPro.domain.consultation.Intervention;
import ma.dentalPro.repository.api.consultation.InterventionRepo;
import ma.dentalPro.repository.jdbc.JdbcUtil;
import ma.dentalPro.shared.RepositoryException;

public class InterventionRepoImpl implements InterventionRepo {

    private static final String SELECT_COLUMNS = """
            id_intervention, id_consultation, id_acte, numero_dent, zone_dentaire,
            quantite, prix_applique, remise, total_ligne, note
            """;

    private final Connection connection;

    public InterventionRepoImpl(Connection connection) {
        this.connection = connection;
    }

    @Override
    public List<Intervention> findAll() {
        return findInterventions("SELECT " + SELECT_COLUMNS + " FROM interventions ORDER BY id_intervention");
    }

    @Override
    public Intervention findById(Long id) {
        if (id == null) return null;
        var list = findInterventions(
                "SELECT " + SELECT_COLUMNS + " FROM interventions WHERE id_intervention = ?", id
        );
        return list.isEmpty() ? null : list.getFirst();
    }

    @Override
    public List<Intervention> findByConsultationId(Long idConsultation) {
        if (idConsultation == null) return List.of();
        return findInterventions(
                "SELECT " + SELECT_COLUMNS + " FROM interventions WHERE id_consultation = ? ORDER BY id_intervention",
                idConsultation
        );
    }

    @Override
    public List<Intervention> findByActeId(Long idActe) {
        if (idActe == null) return List.of();
        return findInterventions(
                "SELECT " + SELECT_COLUMNS + " FROM interventions WHERE id_acte = ? ORDER BY id_intervention",
                idActe
        );
    }

    @Override
    public Intervention save(Intervention intervention) {
        requireIntervention(intervention);
        intervention.calculerEtVerifierTotal();
        String sql = """
                INSERT INTO interventions (
                    id_consultation, id_acte, numero_dent, zone_dentaire,
                    quantite, prix_applique, remise, total_ligne, note
                ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
                """;
        PreparedStatement statement = null;
        ResultSet generatedKeys = null;
        try {
            statement = JdbcUtil.prepareStatement(connection, sql, true, interventionParameters(intervention));
            int affectedRows = statement.executeUpdate();
            JdbcUtil.logAffectedRows("Ajout de l'intervention", affectedRows);
            if (affectedRows == 0) {
                throw new RepositoryException("Aucune intervention n'a été ajoutée");
            }
            generatedKeys = statement.getGeneratedKeys();
            if (!generatedKeys.next()) {
                throw new RepositoryException("MySQL n'a retourné aucun identifiant d'intervention");
            }
            intervention.setIdIntervention(generatedKeys.getLong(1));
            return intervention;
        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException("Erreur pendant l'enregistrement de l'intervention", e);
        } finally {
            JdbcUtil.closeResource(generatedKeys);
            JdbcUtil.closeResource(statement);
        }
    }

    @Override
    public boolean update(Intervention intervention) {
        if (intervention == null || intervention.getIdIntervention() == null) return false;
        requireIntervention(intervention);
        intervention.calculerEtVerifierTotal();
        String sql = """
                UPDATE interventions
                SET id_consultation = ?, id_acte = ?, numero_dent = ?, zone_dentaire = ?,
                    quantite = ?, prix_applique = ?, remise = ?, total_ligne = ?, note = ?
                WHERE id_intervention = ?
                """;
        PreparedStatement statement = null;
        try {
            Object[] base = interventionParameters(intervention);
            Object[] params = new Object[base.length + 1];
            System.arraycopy(base, 0, params, 0, base.length);
            params[base.length] = intervention.getIdIntervention();

            statement = JdbcUtil.prepareStatement(connection, sql, false, params);
            int affectedRows = statement.executeUpdate();
            JdbcUtil.logAffectedRows("Modification de l'intervention", affectedRows);
            return affectedRows > 0;
        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException(
                    "Erreur pendant la modification de l'intervention " + intervention.getIdIntervention(), e
            );
        } finally {
            JdbcUtil.closeResource(statement);
        }
    }

    @Override
    public boolean delete(Intervention intervention) {
        return intervention != null && deleteById(intervention.getIdIntervention());
    }

    @Override
    public boolean deleteById(Long id) {
        if (id == null) return false;
        PreparedStatement statement = null;
        try {
            statement = JdbcUtil.prepareStatement(
                    connection, "DELETE FROM interventions WHERE id_intervention = ?", false, id
            );
            int affectedRows = statement.executeUpdate();
            JdbcUtil.logAffectedRows("Suppression de l'intervention", affectedRows);
            return affectedRows > 0;
        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException("Erreur pendant la suppression de l'intervention " + id, e);
        } finally {
            JdbcUtil.closeResource(statement);
        }
    }

    private List<Intervention> findInterventions(String sql, Object... parameters) {
        List<Intervention> list = new ArrayList<>();
        PreparedStatement statement = null;
        ResultSet rs = null;
        try {
            statement = JdbcUtil.prepareStatement(connection, sql, false, parameters);
            rs = statement.executeQuery();
            while (rs.next()) {
                list.add(mapIntervention(rs));
            }
            return list;
        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException("Erreur pendant la lecture des interventions", e);
        } finally {
            JdbcUtil.closeResource(rs);
            JdbcUtil.closeResource(statement);
        }
    }

    private Intervention mapIntervention(ResultSet rs) throws SQLException {
        int dentVal = rs.getInt("numero_dent");
        Integer numeroDent = rs.wasNull() ? null : dentVal;

        return Intervention.builder()
                .idIntervention(rs.getLong("id_intervention"))
                .idConsultation(rs.getLong("id_consultation"))
                .idActe(rs.getLong("id_acte"))
                .numeroDent(numeroDent)
                .zoneDentaire(rs.getString("zone_dentaire"))
                .quantite(rs.getInt("quantite"))
                .prixApplique(rs.getBigDecimal("prix_applique") != null ? rs.getBigDecimal("prix_applique") : BigDecimal.ZERO)
                .remise(rs.getBigDecimal("remise") != null ? rs.getBigDecimal("remise") : BigDecimal.ZERO)
                .totalLigne(rs.getBigDecimal("total_ligne") != null ? rs.getBigDecimal("total_ligne") : BigDecimal.ZERO)
                .note(rs.getString("note"))
                .build();
    }

    private Object[] interventionParameters(Intervention i) {
        return new Object[] {
                i.getIdConsultation(),
                i.getIdActe(),
                i.getNumeroDent() == null ? Types.INTEGER : i.getNumeroDent(),
                i.getZoneDentaire(),
                i.getQuantite(),
                i.getPrixApplique() != null ? i.getPrixApplique() : BigDecimal.ZERO,
                i.getRemise() != null ? i.getRemise() : BigDecimal.ZERO,
                i.getTotalLigne() != null ? i.getTotalLigne() : BigDecimal.ZERO,
                i.getNote()
        };
    }

    private void requireIntervention(Intervention i) {
        if (i == null) {
            throw new IllegalArgumentException("L'intervention est obligatoire");
        }
        if (i.getIdConsultation() == null) {
            throw new IllegalArgumentException("L'identifiant de la consultation est obligatoire");
        }
        if (i.getIdActe() == null) {
            throw new IllegalArgumentException("L'identifiant de l'acte est obligatoire");
        }
        if (i.getQuantite() == null || i.getQuantite() <= 0) {
            throw new IllegalArgumentException("La quantité doit être strictement positive");
        }
    }
}