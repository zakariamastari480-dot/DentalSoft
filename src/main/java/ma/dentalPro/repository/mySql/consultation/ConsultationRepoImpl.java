package ma.dentalPro.repository.mySql.consultation;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import ma.dentalPro.domain.consultation.Consultation;
import ma.dentalPro.domain.enums.StatutConsultation;
import ma.dentalPro.repository.api.consultation.ConsultationRepo;
import ma.dentalPro.repository.jdbc.JdbcUtil;
import ma.dentalPro.shared.RepositoryException;

public class ConsultationRepoImpl implements ConsultationRepo {

    private static final String SELECT_COLUMNS = """
            id_consultation, id_dossier, id_medecin, id_rdv, date_consultation,
            motif, observation_clinique, diagnostic, statut, date_cloture
            """;

    private final Connection connection;

    public ConsultationRepoImpl(Connection connection) {
        this.connection = connection;
    }

    @Override
    public List<Consultation> findAll() {
        return findConsultations(
                "SELECT " + SELECT_COLUMNS + " FROM consultations ORDER BY date_consultation DESC, id_consultation DESC"
        );
    }

    @Override
    public Consultation findById(Long id) {
        if (id == null) return null;
        var list = findConsultations(
                "SELECT " + SELECT_COLUMNS + " FROM consultations WHERE id_consultation = ?", id
        );
        return list.isEmpty() ? null : list.getFirst();
    }

    @Override
    public List<Consultation> findByDossierId(Long idDossier) {
        if (idDossier == null) return List.of();
        return findConsultations(
                "SELECT " + SELECT_COLUMNS + " FROM consultations WHERE id_dossier = ? ORDER BY date_consultation DESC",
                idDossier
        );
    }

    @Override
    public List<Consultation> findByMedecinId(Long idMedecin) {
        if (idMedecin == null) return List.of();
        return findConsultations(
                "SELECT " + SELECT_COLUMNS + " FROM consultations WHERE id_medecin = ? ORDER BY date_consultation DESC",
                idMedecin
        );
    }

    @Override
    public Consultation findByRdvId(Long idRdv) {
        if (idRdv == null) return null;
        var list = findConsultations(
                "SELECT " + SELECT_COLUMNS + " FROM consultations WHERE id_rdv = ?", idRdv
        );
        return list.isEmpty() ? null : list.getFirst();
    }

    @Override
    public List<Consultation> findByStatut(StatutConsultation statut) {
        if (statut == null) return List.of();
        return findConsultations(
                "SELECT " + SELECT_COLUMNS + " FROM consultations WHERE statut = ? ORDER BY date_consultation DESC",
                statut.name()
        );
    }

    @Override
    public Consultation save(Consultation consultation) {
        requireConsultation(consultation);
        String sql = """
                INSERT INTO consultations (
                    id_dossier, id_medecin, id_rdv, date_consultation,
                    motif, observation_clinique, diagnostic, statut, date_cloture
                ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
                """;
        PreparedStatement statement = null;
        ResultSet generatedKeys = null;
        try {
            statement = JdbcUtil.prepareStatement(connection, sql, true, consultationParameters(consultation));
            int affectedRows = statement.executeUpdate();
            JdbcUtil.logAffectedRows("Ajout de la consultation", affectedRows);
            if (affectedRows == 0) {
                throw new RepositoryException("Aucune consultation n'a été ajoutée");
            }
            generatedKeys = statement.getGeneratedKeys();
            if (!generatedKeys.next()) {
                throw new RepositoryException("MySQL n'a retourné aucun identifiant de consultation");
            }
            consultation.setIdConsultation(generatedKeys.getLong(1));
            return consultation;
        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException("Erreur pendant l'enregistrement de la consultation", e);
        } finally {
            JdbcUtil.closeResource(generatedKeys);
            JdbcUtil.closeResource(statement);
        }
    }

    @Override
    public boolean update(Consultation consultation) {
        if (consultation == null || consultation.getIdConsultation() == null) return false;
        requireConsultation(consultation);
        String sql = """
                UPDATE consultations
                SET id_dossier = ?, id_medecin = ?, id_rdv = ?, date_consultation = ?,
                    motif = ?, observation_clinique = ?, diagnostic = ?, statut = ?, date_cloture = ?
                WHERE id_consultation = ?
                """;
        PreparedStatement statement = null;
        try {
            Object[] base = consultationParameters(consultation);
            Object[] params = new Object[base.length + 1];
            System.arraycopy(base, 0, params, 0, base.length);
            params[base.length] = consultation.getIdConsultation();

            statement = JdbcUtil.prepareStatement(connection, sql, false, params);
            int affectedRows = statement.executeUpdate();
            JdbcUtil.logAffectedRows("Modification de la consultation", affectedRows);
            return affectedRows > 0;
        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException(
                    "Erreur pendant la modification de la consultation " + consultation.getIdConsultation(), e
            );
        } finally {
            JdbcUtil.closeResource(statement);
        }
    }

    @Override
    public boolean delete(Consultation consultation) {
        return consultation != null && deleteById(consultation.getIdConsultation());
    }

    @Override
    public boolean deleteById(Long id) {
        if (id == null) return false;
        PreparedStatement statement = null;
        try {
            statement = JdbcUtil.prepareStatement(
                    connection, "DELETE FROM consultations WHERE id_consultation = ?", false, id
            );
            int affectedRows = statement.executeUpdate();
            JdbcUtil.logAffectedRows("Suppression de la consultation", affectedRows);
            return affectedRows > 0;
        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException("Erreur pendant la suppression de la consultation " + id, e);
        } finally {
            JdbcUtil.closeResource(statement);
        }
    }

    private List<Consultation> findConsultations(String sql, Object... parameters) {
        List<Consultation> consultations = new ArrayList<>();
        PreparedStatement statement = null;
        ResultSet rs = null;
        try {
            statement = JdbcUtil.prepareStatement(connection, sql, false, parameters);
            rs = statement.executeQuery();
            while (rs.next()) {
                consultations.add(mapConsultation(rs));
            }
            return consultations;
        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException("Erreur pendant la lecture des consultations", e);
        } finally {
            JdbcUtil.closeResource(rs);
            JdbcUtil.closeResource(statement);
        }
    }

    private Consultation mapConsultation(ResultSet rs) throws SQLException {
        long rdvVal = rs.getLong("id_rdv");
        Long idRdv = rs.wasNull() ? null : rdvVal;

        Timestamp tsConsult = rs.getTimestamp("date_consultation");
        LocalDateTime dateConsult = tsConsult != null ? tsConsult.toLocalDateTime() : null;

        Timestamp tsCloture = rs.getTimestamp("date_cloture");
        LocalDateTime dateCloture = tsCloture != null ? tsCloture.toLocalDateTime() : null;

        String statutStr = rs.getString("statut");
        StatutConsultation statut = statutStr != null ? StatutConsultation.valueOf(statutStr) : StatutConsultation.EN_COURS;

        return Consultation.builder()
                .idConsultation(rs.getLong("id_consultation"))
                .idDossier(rs.getLong("id_dossier"))
                .idMedecin(rs.getLong("id_medecin"))
                .idRdv(idRdv)
                .dateConsultation(dateConsult)
                .motif(rs.getString("motif"))
                .observationClinique(rs.getString("observation_clinique"))
                .diagnostic(rs.getString("diagnostic"))
                .statut(statut)
                .dateCloture(dateCloture)
                .build();
    }

    private Object[] consultationParameters(Consultation c) {
        LocalDateTime dateConsult = c.getDateConsultation() != null ? c.getDateConsultation() : LocalDateTime.now();
        StatutConsultation statut = c.getStatut() != null ? c.getStatut() : StatutConsultation.EN_COURS;
        return new Object[] {
                c.getIdDossier(),
                c.getIdMedecin(),
                c.getIdRdv() == null ? Types.BIGINT : c.getIdRdv(),
                Timestamp.valueOf(dateConsult),
                c.getMotif(),
                c.getObservationClinique(),
                c.getDiagnostic(),
                statut.name(),
                c.getDateCloture() == null ? Types.TIMESTAMP : Timestamp.valueOf(c.getDateCloture())
        };
    }

    private void requireConsultation(Consultation c) {
        if (c == null) {
            throw new IllegalArgumentException("La consultation est obligatoire");
        }
        if (c.getIdDossier() == null) {
            throw new IllegalArgumentException("L'identifiant du dossier médical est obligatoire");
        }
        if (c.getIdMedecin() == null) {
            throw new IllegalArgumentException("L'identifiant du médecin est obligatoire");
        }
    }
}