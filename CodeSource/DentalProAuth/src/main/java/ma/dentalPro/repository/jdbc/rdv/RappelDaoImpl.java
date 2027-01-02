package ma.dentalPro.repository.jdbc.rdv;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import ma.dentalPro.domain.rdv.Rappel;
import ma.dentalPro.repository.api.rdv.RappelDao;

public class RappelDaoImpl implements RappelDao {

    private final Connection connection;

    public RappelDaoImpl(Connection connection) {
        this.connection = Objects.requireNonNull(connection, "connection est obligatoire");
        ensureTableExists();
    }

    private void ensureTableExists() {
        String ddl = """
                CREATE TABLE IF NOT EXISTS dentalproauthdb.rappels (
                    id_rappel BIGINT NOT NULL AUTO_INCREMENT,
                    id_rdv BIGINT NOT NULL,
                    canal VARCHAR(30) NOT NULL,
                    date_envoi DATETIME NOT NULL,
                    envoye BOOLEAN NOT NULL DEFAULT FALSE,
                    message VARCHAR(500) NOT NULL,
                    CONSTRAINT pk_rappels PRIMARY KEY (id_rappel)
                )
                """;
        try (Statement st = connection.createStatement()) {
            st.executeUpdate(ddl);
        } catch (SQLException ignored) {
            // La table peut déjà exister ou être gérée par schema.sql
        }
    }

    @Override
    public Rappel save(Rappel rappel) {
        Objects.requireNonNull(rappel, "rappel est obligatoire");
        String sql = """
                INSERT INTO dentalproauthdb.rappels (id_rdv, canal, date_envoi, envoye, message)
                VALUES (?, ?, ?, ?, ?)
                """;
        try (PreparedStatement ps = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, rappel.getIdRdv());
            ps.setString(2, rappel.getCanal());
            ps.setTimestamp(3, Timestamp.valueOf(rappel.getDateEnvoi()));
            ps.setBoolean(4, rappel.isEnvoye());
            ps.setString(5, rappel.getMessage());
            ps.executeUpdate();

            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    rappel.setIdRappel(keys.getLong(1));
                }
            }
            return rappel;
        } catch (SQLException e) {
            throw new IllegalStateException("Erreur enregistrement rappel", e);
        }
    }

    @Override
    public Optional<Rappel> findById(Long idRappel) {
        String sql = "SELECT id_rappel, id_rdv, canal, date_envoi, envoye, message FROM dentalproauthdb.rappels WHERE id_rappel = ?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setLong(1, idRappel);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRow(rs));
                }
                return Optional.empty();
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Erreur recherche rappel", e);
        }
    }

    @Override
    public List<Rappel> findAll() {
        String sql = """
                SELECT id_rappel, id_rdv, canal, date_envoi, envoye, message
                FROM dentalproauthdb.rappels
                ORDER BY date_envoi DESC, id_rappel DESC
                """;
        List<Rappel> list = new ArrayList<>();
        try (PreparedStatement ps = connection.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapRow(rs));
            }
            return list;
        } catch (SQLException e) {
            throw new IllegalStateException("Erreur chargement de tous les rappels", e);
        }
    }

    @Override
    public List<Rappel> findByRdvId(Long idRdv) {
        String sql = """
                SELECT id_rappel, id_rdv, canal, date_envoi, envoye, message
                FROM dentalproauthdb.rappels
                WHERE id_rdv = ?
                ORDER BY date_envoi DESC, id_rappel DESC
                """;
        List<Rappel> list = new ArrayList<>();
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setLong(1, idRdv);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
            return list;
        } catch (SQLException e) {
            throw new IllegalStateException("Erreur chargement rappels du RDV", e);
        }
    }

    @Override
    public boolean markAsSent(Long idRappel) {
        String sql = "UPDATE dentalproauthdb.rappels SET envoye = TRUE WHERE id_rappel = ?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setLong(1, idRappel);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new IllegalStateException("Erreur mise à jour statut rappel", e);
        }
    }

    @Override
    public boolean deleteById(Long idRappel) {
        String sql = "DELETE FROM dentalproauthdb.rappels WHERE id_rappel = ?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setLong(1, idRappel);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new IllegalStateException("Erreur suppression rappel", e);
        }
    }

    private Rappel mapRow(ResultSet rs) throws SQLException {
        Timestamp ts = rs.getTimestamp("date_envoi");
        return new Rappel(
                rs.getLong("id_rappel"),
                rs.getLong("id_rdv"),
                rs.getString("canal"),
                ts != null ? ts.toLocalDateTime() : null,
                rs.getBoolean("envoye"),
                rs.getString("message")
        );
    }
}