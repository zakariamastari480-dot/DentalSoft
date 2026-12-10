package ma.dentalPro.repository.mySql.rdv;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import ma.dentalPro.config.JdbcConnectionFactory;
import ma.dentalPro.domain.rdv.Indisponibilite;
import ma.dentalPro.repository.api.rdv.IndisponibiliteDao;
import ma.dentalPro.shared.RepositoryException;

public class IndisponibiliteDaoImpl implements IndisponibiliteDao {

    public IndisponibiliteDaoImpl() {
    }

    public IndisponibiliteDaoImpl(Connection ignoredConnection) {
    }

    @Override
    public List<Indisponibilite> findByMedecinAndPeriod(Long idMedecin, LocalDateTime debut, LocalDateTime fin) {
        String sql = """
                SELECT id_indisponibilite, id_medecin, date_heure_debut, date_heure_fin, motif
                FROM dentalproauthdb.indisponibilites
                WHERE id_medecin = ? AND date_heure_debut < ? AND date_heure_fin > ?
                ORDER BY date_heure_debut
                """;
        List<Indisponibilite> list = new ArrayList<>();
        try (Connection conn = JdbcConnectionFactory.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setLong(1, idMedecin);
            ps.setTimestamp(2, Timestamp.valueOf(fin));
            ps.setTimestamp(3, Timestamp.valueOf(debut));

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
            return list;
        } catch (SQLException e) {
            e.printStackTrace();
            throw new RepositoryException("Erreur lors de la lecture des indisponibilites : " + e.getMessage(), e);
        }
    }

    @Override
    public boolean existsOverlapping(Long idMedecin, LocalDateTime debut, LocalDateTime fin) {
        String sql = """
                SELECT COUNT(*)
                FROM dentalproauthdb.indisponibilites
                WHERE id_medecin = ? AND date_heure_debut < ? AND date_heure_fin > ?
                """;
        try (Connection conn = JdbcConnectionFactory.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setLong(1, idMedecin);
            ps.setTimestamp(2, Timestamp.valueOf(fin));
            ps.setTimestamp(3, Timestamp.valueOf(debut));

            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        } catch (SQLException e) {
            e.printStackTrace();
            throw new RepositoryException("Erreur lors de la verification des indisponibilites : " + e.getMessage(), e);
        }
    }

    @Override
    public Indisponibilite save(Indisponibilite indisponibilite) {
        String sql = "INSERT INTO dentalproauthdb.indisponibilites (id_medecin, date_heure_debut, date_heure_fin, motif) VALUES (?, ?, ?, ?)";
        try (Connection conn = JdbcConnectionFactory.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            ps.setLong(1, indisponibilite.getIdMedecin());
            ps.setTimestamp(2, Timestamp.valueOf(indisponibilite.getDateDebut()));
            ps.setTimestamp(3, Timestamp.valueOf(indisponibilite.getDateFin()));
            ps.setString(4, indisponibilite.getMotif());
            ps.executeUpdate();

            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    indisponibilite.setIdIndispo(keys.getLong(1));
                }
            }
            return indisponibilite;
        } catch (SQLException e) {
            e.printStackTrace();
            throw new RepositoryException("Erreur lors de l'enregistrement de l'indisponibilite : " + e.getMessage(), e);
        }
    }

    @Override
    public boolean deleteById(Long idIndispo) {
        String sql = "DELETE FROM dentalproauthdb.indisponibilites WHERE id_indisponibilite = ?";
        try (Connection conn = JdbcConnectionFactory.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setLong(1, idIndispo);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            throw new RepositoryException("Erreur lors de la suppression de l'indisponibilite : " + e.getMessage(), e);
        }
    }

    private Indisponibilite mapRow(ResultSet rs) throws SQLException {
        Timestamp tsDebut = rs.getTimestamp("date_heure_debut");
        Timestamp tsFin = rs.getTimestamp("date_heure_fin");

        return new Indisponibilite(
                rs.getLong("id_indisponibilite"),
                rs.getLong("id_medecin"),
                tsDebut != null ? tsDebut.toLocalDateTime() : null,
                tsFin != null ? tsFin.toLocalDateTime() : null,
                rs.getString("motif")
        );
    }
}