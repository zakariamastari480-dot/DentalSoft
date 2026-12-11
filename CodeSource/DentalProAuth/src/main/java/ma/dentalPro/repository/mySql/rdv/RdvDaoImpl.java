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
import java.util.Optional;
import ma.dentalPro.config.JdbcConnectionFactory;
import ma.dentalPro.domain.enums.StatutRDV;
import ma.dentalPro.domain.rdv.RDV;
import ma.dentalPro.repository.api.rdv.RdvDao;
import ma.dentalPro.shared.RepositoryException;

public class RdvDaoImpl implements RdvDao {

    private static final int DUREE_RDV_MINUTES = 30;

    public RdvDaoImpl() {
    }

    public RdvDaoImpl(Connection ignoredConnection) {
    }

    @Override
    public Optional<RDV> findById(Long idRdv) {
        String sql = "SELECT id_rdv, date_heure_debut, statut, id_patient, id_medecin FROM dentalproauthdb.rdvs WHERE id_rdv = ?";
        try (Connection conn = JdbcConnectionFactory.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setLong(1, idRdv);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRow(rs));
                }
            }
            return Optional.empty();
        } catch (SQLException e) {
            e.printStackTrace();
            throw new RepositoryException("Erreur lors de la recherche du rendez-vous : " + e.getMessage(), e);
        }
    }

    @Override
    public List<RDV> findByMedecinAndPeriod(Long idMedecin, LocalDateTime debut, LocalDateTime fin) {
        String sql = """
                SELECT id_rdv, date_heure_debut, statut, id_patient, id_medecin
                FROM dentalproauthdb.rdvs
                WHERE id_medecin = ? AND date_heure_debut >= ? AND date_heure_debut < ?
                ORDER BY date_heure_debut
                """;
        List<RDV> list = new ArrayList<>();
        try (Connection conn = JdbcConnectionFactory.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setLong(1, idMedecin);
            ps.setTimestamp(2, Timestamp.valueOf(debut));
            ps.setTimestamp(3, Timestamp.valueOf(fin));

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
            return list;
        } catch (SQLException e) {
            e.printStackTrace();
            throw new RepositoryException("Erreur lors du chargement de l'agenda du medecin : " + e.getMessage(), e);
        }
    }

    @Override
    public List<RDV> findFileAttenteByDate(LocalDateTime debutJour, LocalDateTime finJour) {
        String sql = """
                SELECT id_rdv, date_heure_debut, statut, id_patient, id_medecin
                FROM dentalproauthdb.rdvs
                WHERE statut = ? AND date_heure_debut >= ? AND date_heure_debut < ?
                ORDER BY date_heure_debut, id_rdv
                """;
        List<RDV> list = new ArrayList<>();
        try (Connection conn = JdbcConnectionFactory.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, StatutRDV.ARRIVE.name());
            ps.setTimestamp(2, Timestamp.valueOf(debutJour));
            ps.setTimestamp(3, Timestamp.valueOf(finJour));

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
            return list;
        } catch (SQLException e) {
            e.printStackTrace();
            throw new RepositoryException("Erreur lors du chargement de la file d'attente : " + e.getMessage(), e);
        }
    }

    @Override
    public boolean existsAtSameDateHeure(Long idMedecin, LocalDateTime dateHeure, Long excludeRdvId) {
        StringBuilder sql = new StringBuilder("""
                SELECT COUNT(*)
                FROM rdvs
                WHERE id_medecin = ?
                  AND date_heure_debut = ?
                  AND statut NOT IN (?, ?)
                """);
        if (excludeRdvId != null) {
            sql.append(" AND id_rdv <> ?");
        }

        try (Connection conn = JdbcConnectionFactory.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {

            ps.setLong(1, idMedecin);
            ps.setTimestamp(2, Timestamp.valueOf(dateHeure));
            ps.setString(3, StatutRDV.ANNULE.name());
            ps.setString(4, StatutRDV.ABSENT.name());
            if (excludeRdvId != null) {
                ps.setLong(5, excludeRdvId);
            }

            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        } catch (SQLException e) {
            e.printStackTrace();
            throw new RepositoryException("Erreur lors de la verification du rendez-vous : " + e.getMessage(), e);
        }
    }

    @Override
    public RDV save(RDV rdv) {
        LocalDateTime dateHeureDebut = rdv.getDateHeure();
        LocalDateTime dateHeureFin = dateHeureDebut.plusMinutes(DUREE_RDV_MINUTES);
        String sql = """
                INSERT INTO dentalproauthdb.rdvs
                (date_heure_debut, date_heure_fin, statut, id_patient, id_medecin)
                VALUES (?, ?, ?, ?, ?)
                """;
        try (Connection conn = JdbcConnectionFactory.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            ps.setTimestamp(1, Timestamp.valueOf(dateHeureDebut));
            ps.setTimestamp(2, Timestamp.valueOf(dateHeureFin));
            ps.setString(3, rdv.getStatut().name());
            ps.setLong(4, rdv.getIdPatient());
            ps.setLong(5, rdv.getIdMedecin());
            ps.executeUpdate();

            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    rdv.setIdRdv(keys.getLong(1));
                }
            }
            return rdv;
        } catch (SQLException e) {
            e.printStackTrace();
            throw new RepositoryException("Erreur lors de l'enregistrement du rendez-vous : " + e.getMessage(), e);
        }
    }

    @Override
    public RDV update(RDV rdv) {
        LocalDateTime dateHeureDebut = rdv.getDateHeure();
        LocalDateTime dateHeureFin = dateHeureDebut.plusMinutes(DUREE_RDV_MINUTES);
        String sql = """
                UPDATE dentalproauthdb.rdvs
                SET date_heure_debut = ?, date_heure_fin = ?, statut = ?, id_patient = ?, id_medecin = ?
                WHERE id_rdv = ?
                """;
        try (Connection conn = JdbcConnectionFactory.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setTimestamp(1, Timestamp.valueOf(dateHeureDebut));
            ps.setTimestamp(2, Timestamp.valueOf(dateHeureFin));
            ps.setString(3, rdv.getStatut().name());
            ps.setLong(4, rdv.getIdPatient());
            ps.setLong(5, rdv.getIdMedecin());
            ps.setLong(6, rdv.getIdRdv());
            ps.executeUpdate();
            return rdv;
        } catch (SQLException e) {
            e.printStackTrace();
            throw new RepositoryException("Erreur lors de la mise a jour du rendez-vous : " + e.getMessage(), e);
        }
    }

    @Override
    public boolean updateStatut(Long idRdv, StatutRDV statut) {
        String sql = "UPDATE dentalproauthdb.rdvs SET statut = ? WHERE id_rdv = ?";
        try (Connection conn = JdbcConnectionFactory.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, statut.name());
            ps.setLong(2, idRdv);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            throw new RepositoryException("Erreur lors de la mise a jour du statut : " + e.getMessage(), e);
        }
    }

    @Override
    public boolean deleteById(Long idRdv) {
        String sql = "DELETE FROM dentalproauthdb.rdvs WHERE id_rdv = ?";
        try (Connection conn = JdbcConnectionFactory.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setLong(1, idRdv);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            throw new RepositoryException("Erreur lors de la suppression du rendez-vous : " + e.getMessage(), e);
        }
    }

    private RDV mapRow(ResultSet rs) throws SQLException {
        Timestamp ts = rs.getTimestamp("date_heure_debut");
        LocalDateTime dateHeure = ts != null ? ts.toLocalDateTime() : null;

        String statutStr = rs.getString("statut");
        StatutRDV statut = statutStr != null ? StatutRDV.valueOf(statutStr.trim()) : null;

        return new RDV(
                rs.getLong("id_rdv"),
                dateHeure,
                statut,
                rs.getLong("id_patient"),
                rs.getLong("id_medecin")
        );
    }
}