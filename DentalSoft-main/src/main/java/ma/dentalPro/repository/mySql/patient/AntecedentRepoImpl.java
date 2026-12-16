package ma.dentalPro.repository.mySql.patient;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import ma.dentalPro.domain.enums.NiveauRisque;
import ma.dentalPro.domain.enums.TypeAntecedent;
import ma.dentalPro.domain.patient.Antecedent;
import ma.dentalPro.domain.patient.DossierAntecedent;
import ma.dentalPro.repository.api.patient.AntecedentRepo;
import ma.dentalPro.repository.jdbc.JdbcUtil;
import ma.dentalPro.repository.jdbc.RowMappers;
import ma.dentalPro.shared.RepositoryException;

/** Implémentation JDBC/MySQL du repository des antécédents. */
public class AntecedentRepoImpl implements AntecedentRepo {

    private static final String COLUMNS =
            "id_antecedent, code, type, libelle, description, priorite, actif";
    private final Connection connection;

    public AntecedentRepoImpl(Connection connection) {
        this.connection = connection;
    }

    @Override
    public List<Antecedent> findAll() {
        return find("SELECT " + COLUMNS + " FROM antecedents ORDER BY priorite, libelle");
    }

    @Override
    public List<Antecedent> findActifs() {
        return find("SELECT " + COLUMNS
                + " FROM antecedents WHERE actif = TRUE ORDER BY priorite, libelle");
    }

    @Override
    public List<Antecedent> findByType(TypeAntecedent type) {
        if (type == null) return List.of();
        return find("SELECT " + COLUMNS
                + " FROM antecedents WHERE type = ? ORDER BY priorite, libelle", type.name());
    }

    @Override
    public List<Antecedent> findByPatientId(Long patientId) {
        if (patientId == null) return List.of();
        return find("""
                SELECT a.id_antecedent, a.code, a.type, a.libelle,
                       a.description, a.priorite, a.actif
                FROM antecedents a
                JOIN patient_antecedents pa ON pa.id_antecedent = a.id_antecedent
                WHERE pa.id_patient = ?
                ORDER BY a.priorite, a.libelle
                """, patientId);
    }

    @Override
    public Antecedent findById(Long identity) {
        if (identity == null) return null;
        var result = find("SELECT " + COLUMNS + " FROM antecedents WHERE id_antecedent = ?", identity);
        return result.isEmpty() ? null : result.getFirst();
    }

    @Override
    public Antecedent save(Antecedent antecedent) {
        requireAntecedent(antecedent);
        var sql = """
                INSERT INTO antecedents (code, type, libelle, description, priorite, actif)
                VALUES (?, ?, ?, ?, ?, ?)
                """;
        PreparedStatement statement = null;
        ResultSet generatedKeys = null;
        try {
            statement = JdbcUtil.prepareStatement(connection, sql, true,
                    antecedent.getCode(), antecedent.getType().name(), antecedent.getLibelle(),
                    antecedent.getDescription(), antecedent.getPriorite().name(), antecedent.isActif());
            var affectedRows = statement.executeUpdate();
            JdbcUtil.logAffectedRows("Ajout de l'antécédent", affectedRows);
            if (affectedRows == 0) throw new RepositoryException("Aucun antécédent n'a été ajouté");

            generatedKeys = statement.getGeneratedKeys();
            if (!generatedKeys.next()) {
                throw new RepositoryException("MySQL n'a retourné aucun identifiant d'antécédent");
            }
            antecedent.setIdAntecedent(generatedKeys.getLong(1));
            return antecedent;
        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException("Erreur pendant l'ajout de l'antécédent", e);
        } finally {
            JdbcUtil.closeResource(generatedKeys);
            JdbcUtil.closeResource(statement);
        }
    }

    @Override
    public boolean update(Antecedent antecedent) {
        if (antecedent == null || antecedent.getIdAntecedent() == null) return false;
        requireAntecedent(antecedent);
        return executeUpdate("""
                UPDATE antecedents
                SET code = ?, type = ?, libelle = ?, description = ?, priorite = ?, actif = ?
                WHERE id_antecedent = ?
                """, "Modification de l'antécédent",
                antecedent.getCode(), antecedent.getType().name(), antecedent.getLibelle(),
                antecedent.getDescription(), antecedent.getPriorite().name(), antecedent.isActif(),
                antecedent.getIdAntecedent()) > 0;
    }

    @Override
    public boolean delete(Antecedent antecedent) {
        return antecedent != null && deleteById(antecedent.getIdAntecedent());
    }

    @Override
    public boolean deleteById(Long identity) {
        return identity != null && executeUpdate(
                "DELETE FROM antecedents WHERE id_antecedent = ?",
                "Suppression de l'antécédent", identity) > 0;
    }

    @Override
    public void replaceForPatient(Long patientId, Collection<Antecedent> antecedents) {
        if (patientId == null) {
            throw new IllegalArgumentException("L'identifiant du patient est obligatoire");
        }

        var transactionLocale = beginTransaction();
        try {
            executeUpdate("DELETE FROM patient_antecedents WHERE id_patient = ?",
                    "Réinitialisation des antécédents du patient", patientId);
            if (antecedents != null) {
                for (var antecedent : antecedents) {
                    if (antecedent != null && antecedent.getIdAntecedent() != null) {
                        executeUpdate("""
                                INSERT IGNORE INTO patient_antecedents (id_patient, id_antecedent)
                                VALUES (?, ?)
                                """, "Association de l'antécédent au patient",
                                patientId, antecedent.getIdAntecedent());
                    }
                }
            }
            synchroniserDossier(patientId);
            if (transactionLocale) connection.commit();
        } catch (SQLException e) {
            rollback(transactionLocale);
            throw JdbcUtil.dataAccessException(
                    "Erreur pendant la validation des antécédents du patient", e);
        } catch (RuntimeException e) {
            rollback(transactionLocale);
            throw e;
        } finally {
            restoreAutoCommit(transactionLocale);
        }
    }

    @Override
    public void syncDossierWithPatient(Long patientId) {
        if (patientId == null) return;
        var transactionLocale = beginTransaction();
        try {
            synchroniserDossier(patientId);
            if (transactionLocale) connection.commit();
        } catch (SQLException e) {
            rollback(transactionLocale);
            throw JdbcUtil.dataAccessException(
                    "Erreur pendant la synchronisation des antécédents du dossier", e);
        } catch (RuntimeException e) {
            rollback(transactionLocale);
            throw e;
        } finally {
            restoreAutoCommit(transactionLocale);
        }
    }

    /** Deux requêtes : suppression des lignes décochées, puis ajout des lignes manquantes. */
    private void synchroniserDossier(Long patientId) throws SQLException {
        executeUpdate("""
                DELETE da FROM dossier_antecedents da
                JOIN dossiers_medicaux d ON d.id_dossier = da.id_dossier
                WHERE d.id_patient = ?
                  AND da.id_antecedent NOT IN (
                      SELECT pa.id_antecedent FROM patient_antecedents pa WHERE pa.id_patient = ?)
                """, "Retrait des antécédents décochés du dossier", patientId, patientId);
        executeUpdate("""
                INSERT IGNORE INTO dossier_antecedents (id_dossier, id_antecedent, niveau_risque)
                SELECT d.id_dossier, pa.id_antecedent,
                       CASE a.priorite
                           WHEN 'CRITIQUE' THEN 'CRITIQUE'
                           WHEN 'ELEVEE'   THEN 'ELEVE'
                           WHEN 'MOYENNE'  THEN 'MODERE'
                           ELSE 'FAIBLE'
                       END
                FROM patient_antecedents pa
                JOIN antecedents a ON a.id_antecedent = pa.id_antecedent
                JOIN dossiers_medicaux d ON d.id_patient = pa.id_patient
                WHERE pa.id_patient = ?
                """, "Ajout des antécédents cochés au dossier", patientId);
    }

    @Override
    public List<DossierAntecedent> findDossierAntecedentsByPatientId(Long patientId) {
        if (patientId == null) return List.of();
        var rows = new ArrayList<DossierAntecedent>();
        PreparedStatement statement = null;
        ResultSet resultSet = null;
        try {
            statement = JdbcUtil.prepareStatement(connection, """
                    SELECT da.id_dossier_antecedent, da.id_dossier, da.niveau_risque,
                           da.commentaire_patient, da.date_ajout,
                           a.id_antecedent, a.code, a.type, a.libelle,
                           a.description, a.priorite, a.actif
                    FROM dossier_antecedents da
                    JOIN dossiers_medicaux d ON d.id_dossier = da.id_dossier
                    JOIN antecedents a ON a.id_antecedent = da.id_antecedent
                    WHERE d.id_patient = ?
                    ORDER BY da.niveau_risque IS NULL,
                             FIELD(da.niveau_risque, 'CRITIQUE', 'ELEVE', 'MODERE', 'FAIBLE'),
                             a.libelle
                    """, false, patientId);
            resultSet = statement.executeQuery();
            while (resultSet.next()) rows.add(RowMappers.toDossierAntecedent(resultSet));
            return rows;
        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException(
                    "Erreur pendant la lecture des antécédents du dossier", e);
        } finally {
            JdbcUtil.closeResource(resultSet);
            JdbcUtil.closeResource(statement);
        }
    }

    @Override
    public boolean addToDossier(Long patientId, Long antecedentId, NiveauRisque niveauRisque,
                                String commentairePatient) {
        if (patientId == null || antecedentId == null || niveauRisque == null) {
            throw new IllegalArgumentException(
                    "Patient, antécédent et niveau de risque sont obligatoires");
        }
        var transactionLocale = beginTransaction();
        try {
            executeUpdate("""
                    INSERT IGNORE INTO patient_antecedents (id_patient, id_antecedent)
                    VALUES (?, ?)
                    """, "Ajout de l'antécédent au patient", patientId, antecedentId);
            // crée la ligne dossier_antecedents (niveau initial déduit de la priorité)
            synchroniserDossier(patientId);
            var affected = executeUpdate("""
                    UPDATE dossier_antecedents da
                    JOIN dossiers_medicaux d ON d.id_dossier = da.id_dossier
                    SET da.niveau_risque = ?, da.commentaire_patient = ?
                    WHERE d.id_patient = ? AND da.id_antecedent = ?
                    """, "Niveau et commentaire de l'antécédent ajouté au dossier",
                    niveauRisque.name(), commentairePatient, patientId, antecedentId);
            if (affected == 0) {
                // pas de dossier médical pour ce patient : on annule tout
                rollback(transactionLocale);
                return false;
            }
            executeUpdate("""
                    UPDATE dossiers_medicaux SET date_derniere_mise_a_jour = CURRENT_TIMESTAMP
                    WHERE id_patient = ?
                    """, "Mise à jour de la date du dossier", patientId);
            if (transactionLocale) connection.commit();
            return true;
        } catch (SQLException e) {
            rollback(transactionLocale);
            throw JdbcUtil.dataAccessException(
                    "Erreur pendant l'ajout de l'antécédent au dossier", e);
        } catch (RuntimeException e) {
            rollback(transactionLocale);
            throw e;
        } finally {
            restoreAutoCommit(transactionLocale);
        }
    }

    @Override
    public boolean updateDossierAntecedent(Long idDossierAntecedent, NiveauRisque niveauRisque,
                                           String commentairePatient) {
        if (idDossierAntecedent == null) return false;
        var affected = executeUpdate(
                "UPDATE dossier_antecedents SET niveau_risque = ?, commentaire_patient = ? "
                        + "WHERE id_dossier_antecedent = ?",
                "Modification de l'antécédent du dossier",
                niveauRisque == null ? null : niveauRisque.name(), commentairePatient,
                idDossierAntecedent);
        if (affected == 0) return false;
        executeUpdate("""
                UPDATE dossiers_medicaux SET date_derniere_mise_a_jour = CURRENT_TIMESTAMP
                WHERE id_dossier = (SELECT id_dossier FROM dossier_antecedents
                                    WHERE id_dossier_antecedent = ?)
                """, "Mise à jour de la date du dossier", idDossierAntecedent);
        return true;
    }

    @Override
    public Long findPatientIdByDossierAntecedent(Long idDossierAntecedent) {
        if (idDossierAntecedent == null) return null;
        PreparedStatement statement = null;
        ResultSet resultSet = null;
        try {
            statement = JdbcUtil.prepareStatement(connection, """
                    SELECT d.id_patient
                    FROM dossier_antecedents da
                    JOIN dossiers_medicaux d ON d.id_dossier = da.id_dossier
                    WHERE da.id_dossier_antecedent = ?
                    """, false, idDossierAntecedent);
            resultSet = statement.executeQuery();
            return resultSet.next() ? resultSet.getLong(1) : null;
        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException(
                    "Erreur pendant la recherche du patient de l'antécédent du dossier", e);
        } finally {
            JdbcUtil.closeResource(resultSet);
            JdbcUtil.closeResource(statement);
        }
    }

    @Override
    public boolean isPatientArchived(Long idPatient) {
        if (idPatient == null) return false;
        PreparedStatement statement = null;
        ResultSet resultSet = null;
        try {
            statement = JdbcUtil.prepareStatement(connection,
                    "SELECT archive FROM patients WHERE id_patient = ?", false, idPatient);
            resultSet = statement.executeQuery();
            return resultSet.next() && resultSet.getBoolean(1);
        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException(
                    "Erreur pendant la lecture de l'état d'archivage du patient", e);
        } finally {
            JdbcUtil.closeResource(resultSet);
            JdbcUtil.closeResource(statement);
        }
    }

    private List<Antecedent> find(String sql, Object... parameters) {
        var antecedents = new ArrayList<Antecedent>();
        PreparedStatement statement = null;
        ResultSet resultSet = null;
        try {
            statement = JdbcUtil.prepareStatement(connection, sql, false, parameters);
            resultSet = statement.executeQuery();
            while (resultSet.next()) antecedents.add(RowMappers.toAntecedent(resultSet));
            return antecedents;
        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException("Erreur pendant la lecture des antécédents", e);
        } finally {
            JdbcUtil.closeResource(resultSet);
            JdbcUtil.closeResource(statement);
        }
    }

    private int executeUpdate(String sql, String operation, Object... parameters) {
        PreparedStatement statement = null;
        try {
            statement = JdbcUtil.prepareStatement(connection, sql, false, parameters);
            var affectedRows = statement.executeUpdate();
            JdbcUtil.logAffectedRows(operation, affectedRows);
            return affectedRows;
        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException("Erreur JDBC : " + operation, e);
        } finally {
            JdbcUtil.closeResource(statement);
        }
    }

    private void requireAntecedent(Antecedent antecedent) {
        if (antecedent == null) throw new IllegalArgumentException("L'antécédent est obligatoire");
        if (antecedent.getCode() == null || antecedent.getCode().isBlank()
                || antecedent.getType() == null
                || antecedent.getLibelle() == null || antecedent.getLibelle().isBlank()
                || antecedent.getPriorite() == null) {
            throw new IllegalArgumentException("Code, type, libellé et priorité sont obligatoires");
        }
    }

    private boolean beginTransaction() {
        try {
            if (!connection.getAutoCommit()) return false;
            connection.setAutoCommit(false);
            return true;
        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException(
                    "Impossible de démarrer la transaction des antécédents", e);
        }
    }

    private void rollback(boolean transactionLocale) {
        if (!transactionLocale) return;
        try {
            connection.rollback();
        } catch (SQLException e) {
            System.err.println("Impossible d'annuler la transaction des antécédents : "
                    + e.getMessage());
        }
    }

    private void restoreAutoCommit(boolean transactionLocale) {
        if (!transactionLocale) return;
        try {
            connection.setAutoCommit(true);
        } catch (SQLException e) {
            System.err.println("Impossible de restaurer l'auto-commit JDBC : " + e.getMessage());
        }
    }
}