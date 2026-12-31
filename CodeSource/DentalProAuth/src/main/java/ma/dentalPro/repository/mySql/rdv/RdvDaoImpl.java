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
    private static final String BASE_SELECT = """
            SELECT r.id_rdv, r.date_heure_debut, r.date_heure_fin, r.statut,
                   r.id_patient, r.id_medecin, r.motif, r.arrivee_at,
                   TRIM(CONCAT(COALESCE(p.nom, ''), ' ', COALESCE(p.prenom, ''))) AS patient_nom,
                   TRIM(CONCAT(COALESCE(u.nom, ''), ' ', COALESCE(u.prenom, ''))) AS medecin_nom
            FROM dentalproauthdb.rdvs r
            LEFT JOIN dentalproauthdb.patients p ON p.id_patient = r.id_patient
            LEFT JOIN dentalproauthdb.utilisateurs u ON u.id_utilisateur = r.id_medecin
            """;

    private volatile Boolean patientsArchiveColumnExists;
    private volatile boolean rdvExtraColumnsEnsured;

    public RdvDaoImpl() {
    }

    public RdvDaoImpl(Connection ignoredConnection) {
    }

    private void ensureExtraColumns(Connection conn) throws SQLException {
        if (rdvExtraColumnsEnsured) {
            return;
        }
        synchronized (this) {
            if (rdvExtraColumnsEnsured) {
                return;
            }
            DatabaseMetaData meta = conn.getMetaData();
            boolean hasMotif;
            try (ResultSet cols = meta.getColumns("dentalproauthdb", null, "rdvs", "motif")) {
                hasMotif = cols.next();
            }
            if (!hasMotif) {
                try (Statement st = conn.createStatement()) {
                    st.executeUpdate("ALTER TABLE dentalproauthdb.rdvs ADD COLUMN motif VARCHAR(255) NULL");
                }
            }
            boolean hasArrivee;
            try (ResultSet cols = meta.getColumns("dentalproauthdb", null, "rdvs", "arrivee_at")) {
                hasArrivee = cols.next();
            }
            if (!hasArrivee) {
                try (Statement st = conn.createStatement()) {
                    st.executeUpdate("ALTER TABLE dentalproauthdb.rdvs ADD COLUMN arrivee_at DATETIME NULL");
                }
            }
            rdvExtraColumnsEnsured = true;
        }
    }

    @Override
    public Optional<RDV> findById(Long idRdv) {
        String sql = BASE_SELECT + " WHERE r.id_rdv = ?";
        try (Connection conn = JdbcConnectionFactory.getConnection()) {
            ensureExtraColumns(conn);
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setLong(1, idRdv);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        return Optional.of(mapRow(rs));
                    }
                }
            }
            return Optional.empty();
        } catch (SQLException e) {
            throw new RepositoryException("Erreur lors de la recherche du rendez-vous : " + e.getMessage(), e);
        }
    }

    @Override
    public List<RDV> findByMedecinAndPeriod(Long idMedecin, LocalDateTime debut, LocalDateTime fin) {
        String sql = BASE_SELECT + """
                 WHERE r.id_medecin = ?
                   AND r.date_heure_debut < ?
                   AND COALESCE(r.date_heure_fin, DATE_ADD(r.date_heure_debut, INTERVAL 30 MINUTE)) > ?
                 ORDER BY r.date_heure_debut ASC, r.id_rdv ASC
                """;
        List<RDV> list = new ArrayList<>();
        try (Connection conn = JdbcConnectionFactory.getConnection()) {
            ensureExtraColumns(conn);
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setLong(1, idMedecin);
                ps.setTimestamp(2, Timestamp.valueOf(fin));
                ps.setTimestamp(3, Timestamp.valueOf(debut));
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        list.add(mapRow(rs));
                    }
                }
            }
            return list;
        } catch (SQLException e) {
            throw new RepositoryException("Erreur lors du chargement de l'agenda du médecin : " + e.getMessage(), e);
        }
    }

    /**
     * RDV du jour attendus (pas encore arrivés : PLANIFIE ou CONFIRME).
     */
    @Override
    public List<RDV> findAttendusByDate(LocalDateTime debutJour, LocalDateTime finJour) {
        String sql = BASE_SELECT + """
                 WHERE r.date_heure_debut >= ?
                   AND r.date_heure_debut < ?
                   AND r.statut IN (?, ?)
                 ORDER BY r.date_heure_debut ASC, r.id_rdv ASC
                """;
        List<RDV> list = new ArrayList<>();
        try (Connection conn = JdbcConnectionFactory.getConnection()) {
            ensureExtraColumns(conn);
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setTimestamp(1, Timestamp.valueOf(debutJour));
                ps.setTimestamp(2, Timestamp.valueOf(finJour));
                ps.setString(3, StatutRDV.PLANIFIE.name());
                ps.setString(4, StatutRDV.CONFIRME.name());
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        list.add(mapRow(rs));
                    }
                }
            }
            return list;
        } catch (SQLException e) {
            throw new RepositoryException("Erreur lors du chargement des rendez-vous attendus : " + e.getMessage(), e);
        }
    }

    /**
     * CA-19 : Retourne uniquement les patients en salle d'attente (statut ARRIVE)
     * triés strictement par heure d'arrivée réelle (arrivee_at).
     */
    @Override
    public List<RDV> findFileAttenteByDate(LocalDateTime debutJour, LocalDateTime finJour) {
        String sql = BASE_SELECT + """
                 WHERE r.date_heure_debut >= ?
                   AND r.date_heure_debut < ?
                   AND r.statut = ?
                 ORDER BY COALESCE(r.arrivee_at, r.date_heure_debut) ASC, r.id_rdv ASC
                """;
        List<RDV> list = new ArrayList<>();
        try (Connection conn = JdbcConnectionFactory.getConnection()) {
            ensureExtraColumns(conn);
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setTimestamp(1, Timestamp.valueOf(debutJour));
                ps.setTimestamp(2, Timestamp.valueOf(finJour));
                ps.setString(3, StatutRDV.ARRIVE.name());
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        list.add(mapRow(rs));
                    }
                }
            }
            return list;
        } catch (SQLException e) {
            throw new RepositoryException("Erreur lors du chargement de la salle d'attente : " + e.getMessage(), e);
        }
    }

    /**
     * Patients actuellement en cours de consultation (statut EN_COURS).
     */
    @Override
    public List<RDV> findEnCoursByDate(LocalDateTime debutJour, LocalDateTime finJour) {
        String sql = BASE_SELECT + """
                 WHERE r.date_heure_debut >= ?
                   AND r.date_heure_debut < ?
                   AND r.statut = ?
                 ORDER BY COALESCE(r.arrivee_at, r.date_heure_debut) ASC, r.id_rdv ASC
                """;
        List<RDV> list = new ArrayList<>();
        try (Connection conn = JdbcConnectionFactory.getConnection()) {
            ensureExtraColumns(conn);
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setTimestamp(1, Timestamp.valueOf(debutJour));
                ps.setTimestamp(2, Timestamp.valueOf(finJour));
                ps.setString(3, StatutRDV.EN_COURS.name());
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        list.add(mapRow(rs));
                    }
                }
            }
            return list;
        } catch (SQLException e) {
            throw new RepositoryException("Erreur lors du chargement des consultations en cours : " + e.getMessage(), e);
        }
    }

    @Override
    public List<RDV> findSuiviJourByDate(LocalDateTime debutJour, LocalDateTime finJour) {
        String sql = BASE_SELECT + """
                 WHERE r.date_heure_debut >= ?
                   AND r.date_heure_debut < ?
                 ORDER BY r.date_heure_debut ASC, r.id_rdv ASC
                """;
        List<RDV> list = new ArrayList<>();
        try (Connection conn = JdbcConnectionFactory.getConnection()) {
            ensureExtraColumns(conn);
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setTimestamp(1, Timestamp.valueOf(debutJour));
                ps.setTimestamp(2, Timestamp.valueOf(finJour));
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        list.add(mapRow(rs));
                    }
                }
            }
            return list;
        } catch (SQLException e) {
            throw new RepositoryException("Erreur lors du chargement du suivi journalier : " + e.getMessage(), e);
        }
    }

    @Override
    public List<RDV> findByPatientId(Long idPatient) {
        String sql = BASE_SELECT + " WHERE r.id_patient = ? ORDER BY r.date_heure_debut DESC, r.id_rdv DESC";
        List<RDV> list = new ArrayList<>();
        try (Connection conn = JdbcConnectionFactory.getConnection()) {
            ensureExtraColumns(conn);
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setLong(1, idPatient);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        list.add(mapRow(rs));
                    }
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
                (date_heure_debut, date_heure_fin, statut, id_patient, id_medecin, motif, arrivee_at)
                VALUES (?, ?, ?, ?, ?, ?, ?)
                """;
        try (Connection conn = JdbcConnectionFactory.getConnection()) {
            ensureExtraColumns(conn);
            try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                ps.setTimestamp(1, Timestamp.valueOf(dateHeureDebut));
                ps.setTimestamp(2, Timestamp.valueOf(dateHeureFin));
                ps.setString(3, rdv.getStatut().name());
                ps.setLong(4, rdv.getIdPatient());
                ps.setLong(5, rdv.getIdMedecin());
                ps.setString(6, rdv.getMotif());
                if (rdv.getArriveeAt() != null) {
                    ps.setTimestamp(7, Timestamp.valueOf(rdv.getArriveeAt()));
                } else {
                    ps.setNull(7, java.sql.Types.TIMESTAMP);
                }
                ps.executeUpdate();

                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (keys.next()) {
                        rdv.setIdRdv(keys.getLong(1));
                    }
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
                SET date_heure_debut = ?, date_heure_fin = ?, statut = ?, id_patient = ?, id_medecin = ?, motif = ?
                WHERE id_rdv = ?
                """;
        try (Connection conn = JdbcConnectionFactory.getConnection()) {
            ensureExtraColumns(conn);
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setTimestamp(1, Timestamp.valueOf(dateHeureDebut));
                ps.setTimestamp(2, Timestamp.valueOf(dateHeureFin));
                ps.setString(3, rdv.getStatut().name());
                ps.setLong(4, rdv.getIdPatient());
                ps.setLong(5, rdv.getIdMedecin());
                ps.setString(6, rdv.getMotif());
                ps.setLong(7, rdv.getIdRdv());
                ps.executeUpdate();
            }
            rdv.setDateHeureFin(dateHeureFin);
            return rdv;
        } catch (SQLException e) {
            throw new RepositoryException("Erreur lors de la mise à jour du rendez-vous : " + e.getMessage(), e);
        }
    }

    @Override
    public boolean updateStatut(Long idRdv, StatutRDV statut) {
        String sql = statut == StatutRDV.ARRIVE
                ? "UPDATE dentalproauthdb.rdvs SET statut = ?, arrivee_at = CURRENT_TIMESTAMP WHERE id_rdv = ?"
                : "UPDATE dentalproauthdb.rdvs SET statut = ? WHERE id_rdv = ?";
        try (Connection conn = JdbcConnectionFactory.getConnection()) {
            ensureExtraColumns(conn);
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, statut.name());
                ps.setLong(2, idRdv);
                return ps.executeUpdate() > 0;
            }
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
        Timestamp tsArrivee = rs.getTimestamp("arrivee_at");
        LocalDateTime debut = tsDebut != null ? tsDebut.toLocalDateTime() : null;
        LocalDateTime fin = tsFin != null
                ? tsFin.toLocalDateTime()
                : (debut != null ? debut.plusMinutes(DEFAULT_DUREE_RDV_MINUTES) : null);

        String statutStr = rs.getString("statut");
        StatutRDV statut = statutStr != null ? StatutRDV.valueOf(statutStr.trim()) : null;

        RDV rdv = new RDV(
                rs.getLong("id_rdv"),
                debut,
                fin,
                statut,
                rs.getLong("id_patient"),
                rs.getLong("id_medecin")
        );
        rdv.setMotif(rs.getString("motif"));
        rdv.setArriveeAt(tsArrivee != null ? tsArrivee.toLocalDateTime() : null);
        rdv.setPatientNomComplet(rs.getString("patient_nom"));
        rdv.setMedecinNomComplet(rs.getString("medecin_nom"));
        return rdv;
    }
}
