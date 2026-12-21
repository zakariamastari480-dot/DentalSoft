package ma.dentalPro.repository.mySql.rdv;

import java.sql.Connection;
import java.sql.DatabaseMetaData;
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

    private static final int DEFAULT_DUREE_RDV_MINUTES = 30;
    private volatile Boolean patientsArchiveColumnExists;

    public RdvDaoImpl() {
    }

    public RdvDaoImpl(Connection ignoredConnection) {
    }

    @Override
    public Optional<RDV> findById(Long idRdv) {
        String sql = """
                SELECT id_rdv, date_heure_debut, date_heure_fin, statut, id_patient, id_medecin
                FROM dentalproauthdb.rdvs
                WHERE id_rdv = ?
                """;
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
            throw new RepositoryException("Erreur lors de la recherche du rendez-vous : " + e.getMessage(), e);
        }
    }

    @Override
    public List<RDV> findByMedecinAndPeriod(Long idMedecin, LocalDateTime debut, LocalDateTime fin) {
        String sql = """
                SELECT id_rdv, date_heure_debut, date_heure_fin, statut, id_patient, id_medecin
                FROM dentalproauthdb.rdvs
                WHERE id_medecin = ?
                  AND date_heure_debut < ?
                  AND COALESCE(date_heure_fin, DATE_ADD(date_heure_debut, INTERVAL 30 MINUTE)) > ?
                ORDER BY date_heure_debut ASC, id_rdv ASC
                """;
        List<RDV> list = new ArrayList<>();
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
            throw new RepositoryException("Erreur lors du chargement de l'agenda du médecin : " + e.getMessage(), e);
        }
    }

    /**
     * CA-19 : Retourne uniquement les patients en statut ARRIVE triés par heure d'arrivée/RDV.
     * Le passage à EN_COURS, TERMINE ou ABSENT les retire immédiatement de la file d'attente.
     */
    @Override
    public List<RDV> findFileAttenteByDate(LocalDateTime debutJour, LocalDateTime finJour) {
        String sql = """
                SELECT id_rdv, date_heure_debut, date_heure_fin, statut, id_patient, id_medecin
                FROM dentalproauthdb.rdvs
                WHERE date_heure_debut >= ?
                  AND date_heure_debut < ?
                  AND statut = ?
                ORDER BY date_heure_debut ASC, id_rdv ASC
                """;
        List<RDV> list = new ArrayList<>();
        try (Connection conn = JdbcConnectionFactory.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setTimestamp(1, Timestamp.valueOf(debutJour));
            ps.setTimestamp(2, Timestamp.valueOf(finJour));
            ps.setString(3, StatutRDV.ARRIVE.name());

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
            return list;
        } catch (SQLException e) {
            throw new RepositoryException("Erreur lors du chargement de la file d'attente : " + e.getMessage(), e);
        }
    }

    @Override
    public List<RDV> findSuiviJourByDate(LocalDateTime debutJour, LocalDateTime finJour) {
        String sql = """
                SELECT id_rdv, date_heure_debut, date_heure_fin, statut, id_patient, id_medecin
                FROM dentalproauthdb.rdvs
                WHERE date_heure_debut >= ?
                  AND date_heure_debut < ?
                  AND statut IN (?, ?, ?, ?)
                ORDER BY date_heure_debut ASC, id_rdv ASC
                """;
        List<RDV> list = new ArrayList<>();
        try (Connection conn = JdbcConnectionFactory.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setTimestamp(1, Timestamp.valueOf(debutJour));
            ps.setTimestamp(2, Timestamp.valueOf(finJour));
            ps.setString(3, StatutRDV.ARRIVE.name());
            ps.setString(4, StatutRDV.EN_COURS.name());
            ps.setString(5, StatutRDV.TERMINE.name());
            ps.setString(6, StatutRDV.ABSENT.name());

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
            return list;
        } catch (SQLException e) {
            throw new RepositoryException("Erreur lors du chargement du suivi journalier : " + e.getMessage(), e);
        }
    }

    @Override
    public List<RDV> findByPatientId(Long idPatient) {
        String sql = """
                SELECT id_rdv, date_heure_debut, date_heure_fin, statut, id_patient, id_medecin
                FROM dentalproauthdb.rdvs
                WHERE id_patient = ?
                ORDER BY date_heure_debut DESC, id_rdv DESC
                """;
        List<RDV> list = new ArrayList<>();
        try (Connection conn = JdbcConnectionFactory.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setLong(1, idPatient);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
            return list;
        } catch (SQLException e) {
            throw new RepositoryException("Erreur lors du chargement des rendez-vous du patient : " + e.getMessage(), e);
        }
    }

    @Override
    public boolean existsAtSameDateHeure(Long idMedecin, LocalDateTime dateHeure, Long excludeRdvId) {
        return existsOverlapping(idMedecin, dateHeure, dateHeure.plusMinutes(DEFAULT_DUREE_RDV_MINUTES), excludeRdvId);
    }

    /**
     * BF-18 / RG-05 : Vérifie tout chevauchement d'intervalle [debut, fin[ pour un même médecin
     * parmi les rendez-vous actifs (non annulés / non absents).
     */
    @Override
    public boolean existsOverlapping(Long idMedecin, LocalDateTime debut, LocalDateTime fin, Long excludeRdvId) {
        StringBuilder sql = new StringBuilder("""
                SELECT COUNT(*)
                FROM dentalproauthdb.rdvs
                WHERE id_medecin = ?
                  AND date_heure_debut < ?
                  AND COALESCE(date_heure_fin, DATE_ADD(date_heure_debut, INTERVAL 30 MINUTE)) > ?
                  AND statut NOT IN (?, ?)
                """);
        if (excludeRdvId != null) {
            sql.append(" AND id_rdv <> ?");
        }

        try (Connection conn = JdbcConnectionFactory.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {

            ps.setLong(1, idMedecin);
            ps.setTimestamp(2, Timestamp.valueOf(fin));
            ps.setTimestamp(3, Timestamp.valueOf(debut));
            ps.setString(4, StatutRDV.ANNULE.name());
            ps.setString(5, StatutRDV.ABSENT.name());
            if (excludeRdvId != null) {
                ps.setLong(6, excludeRdvId);
            }

            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        } catch (SQLException e) {
            throw new RepositoryException("Erreur lors de la vérification du chevauchement RDV : " + e.getMessage(), e);
        }
    }

    @Override
    public boolean patientExists(Long idPatient) {
        String sql = "SELECT 1 FROM dentalproauthdb.patients WHERE id_patient = ? LIMIT 1";
        try (Connection conn = JdbcConnectionFactory.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, idPatient);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            throw new RepositoryException("Erreur lors de la vérification du patient : " + e.getMessage(), e);
        }
    }

    /**
     * BF-10 / CA-10 : Vérifie si le patient est archivé (si la colonne archive existe dans patients).
     */
    @Override
    public boolean isPatientArchived(Long idPatient) {
        try (Connection conn = JdbcConnectionFactory.getConnection()) {
            if (!hasArchiveColumn(conn)) {
                return false;
            }
            String sql = "SELECT archive FROM dentalproauthdb.patients WHERE id_patient = ?";
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setLong(1, idPatient);
                try (ResultSet rs = ps.executeQuery()) {
                    return rs.next() && rs.getBoolean("archive");
                }
            }
        } catch (SQLException e) {
            throw new RepositoryException("Erreur lors de la vérification d'archivage du patient : " + e.getMessage(), e);
        }
    }

    private boolean hasArchiveColumn(Connection conn) throws SQLException {
        if (patientsArchiveColumnExists != null) {
            return patientsArchiveColumnExists;
        }
        DatabaseMetaData meta = conn.getMetaData();
        try (ResultSet cols = meta.getColumns(conn.getCatalog(), null, "patients", "archive")) {
            patientsArchiveColumnExists = cols.next();
        }
        return patientsArchiveColumnExists;
    }

    @Override
    public RDV save(RDV rdv) {
        LocalDateTime dateHeureDebut = rdv.getDateHeure();
        LocalDateTime dateHeureFin = rdv.getDateHeureFin() != null
                ? rdv.getDateHeureFin()
                : dateHeureDebut.plusMinutes(DEFAULT_DUREE_RDV_MINUTES);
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
            rdv.setDateHeureFin(dateHeureFin);
            return rdv;
        } catch (SQLException e) {
            throw new RepositoryException("Erreur lors de l'enregistrement du rendez-vous : " + e.getMessage(), e);
        }
    }

    @Override
    public RDV update(RDV rdv) {
        LocalDateTime dateHeureDebut = rdv.getDateHeure();
        LocalDateTime dateHeureFin = rdv.getDateHeureFin() != null
                ? rdv.getDateHeureFin()
                : dateHeureDebut.plusMinutes(DEFAULT_DUREE_RDV_MINUTES);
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
            rdv.setDateHeureFin(dateHeureFin);
            return rdv;
        } catch (SQLException e) {
            throw new RepositoryException("Erreur lors de la mise à jour du rendez-vous : " + e.getMessage(), e);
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
            throw new RepositoryException("Erreur lors de la mise à jour du statut : " + e.getMessage(), e);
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
            throw new RepositoryException("Erreur lors de la suppression du rendez-vous : " + e.getMessage(), e);
        }
    }

    private RDV mapRow(ResultSet rs) throws SQLException {
        Timestamp tsDebut = rs.getTimestamp("date_heure_debut");
        Timestamp tsFin = rs.getTimestamp("date_heure_fin");
        LocalDateTime debut = tsDebut != null ? tsDebut.toLocalDateTime() : null;
        LocalDateTime fin = tsFin != null
                ? tsFin.toLocalDateTime()
                : (debut != null ? debut.plusMinutes(DEFAULT_DUREE_RDV_MINUTES) : null);

        String statutStr = rs.getString("statut");
        StatutRDV statut = statutStr != null ? StatutRDV.valueOf(statutStr.trim()) : null;

        return new RDV(
                rs.getLong("id_rdv"),
                debut,
                fin,
                statut,
                rs.getLong("id_patient"),
                rs.getLong("id_medecin")
        );
    }
}
