package ma.dentalPro.repository.mySql.patient;

import java.sql.*;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import ma.dentalPro.domain.patient.Patient;
import ma.dentalPro.dto.patient.request.PatientGroupField;
import ma.dentalPro.dto.patient.request.PatientSearchRequest;
import ma.dentalPro.dto.patient.request.PatientSortField;
import ma.dentalPro.dto.patient.request.PatientStatusFilter;
import ma.dentalPro.dto.patient.request.SortDirection;
import ma.dentalPro.repository.api.patient.AntecedentRepo;
import ma.dentalPro.repository.api.patient.DossierMedicalRepo;
import ma.dentalPro.repository.api.patient.PatientRepo;
import ma.dentalPro.repository.jdbc.JdbcUtil;
import ma.dentalPro.repository.jdbc.RowMappers;
import ma.dentalPro.shared.RepositoryException;

/**
 * Repository JDBC/MySQL de la table patients. Le chargement enrichit l'entité
 * avec ses relations, mais leur écriture est orchestrée par la couche service.
 */
public class PatientRepoImpl implements PatientRepo {

    private static final String SELECT_COLUMNS = """
            id_patient, code_patient, nom, prenom, age, date_naissance, sexe, cin,
            telephone, email, adresse, profession, groupe_sanguin,
            mutuelle, id_mutuelle, numero_assurance, contact_urgence_nom,
            contact_urgence_telephone, archive
            """;

    private final Connection connection;
    private final AntecedentRepo antecedentRepo;
    private final DossierMedicalRepo dossierMedicalRepo;

    public PatientRepoImpl(Connection connection) {
        this.connection = connection;
        antecedentRepo = new AntecedentRepoImpl(connection);
        dossierMedicalRepo = new DossierMedicalRepoImpl(connection);
    }

    @Override
    public List<Patient> findAll() {
        return findPatients("SELECT " + SELECT_COLUMNS + " FROM patients ORDER BY id_patient");
    }

    @Override
    public Patient findById(Long identity) {
        if (identity == null) return null;
        var patients = findPatients(
                "SELECT " + SELECT_COLUMNS + " FROM patients WHERE id_patient = ?", identity);
        return patients.isEmpty() ? null : patients.getFirst();
    }

    @Override
    public List<Patient> findByNomLike(String mc) {
        var motif = "%" + (mc == null ? "" : mc.trim()) + "%";
        return findPatients("SELECT " + SELECT_COLUMNS + """
                 FROM patients
                 WHERE LOWER(nom) LIKE LOWER(?) OR LOWER(prenom) LIKE LOWER(?)
                 ORDER BY nom, prenom
                """, motif, motif);
    }

    @Override
    public Patient save(Patient patient) {
        requirePatient(patient);
        var sql = """
                INSERT INTO patients (
                    nom, prenom, age, date_naissance, sexe, cin, telephone,
                    email, adresse, profession, groupe_sanguin, mutuelle, id_mutuelle,
                    numero_assurance, contact_urgence_nom, contact_urgence_telephone
                ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """;
        PreparedStatement statement = null;
        ResultSet generatedKeys = null;
        try {
            statement = JdbcUtil.prepareStatement(connection, sql, true, patientParameters(patient));
            var affectedRows = statement.executeUpdate();
            JdbcUtil.logAffectedRows("Ajout du patient", affectedRows);
            if (affectedRows == 0) throw new RepositoryException("Aucun patient n'a été ajouté");

            generatedKeys = statement.getGeneratedKeys();
            if (!generatedKeys.next()) {
                throw new RepositoryException("MySQL n'a retourné aucun identifiant patient");
            }
            patient.setIdPatient(generatedKeys.getLong(1));
            attribuerCodePatient(patient);
            return patient;
        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException("Erreur pendant l'enregistrement du patient", e);
        } finally {
            JdbcUtil.closeResource(generatedKeys);
            JdbcUtil.closeResource(statement);
        }
    }

    @Override
    public boolean update(Patient patient) {
        if (patient == null || patient.getIdPatient() == null) return false;
        requirePatient(patient);
        var sql = """
                UPDATE patients SET
                    nom = ?, prenom = ?, age = ?, date_naissance = ?, sexe = ?,
                    cin = ?, telephone = ?, email = ?, adresse = ?, profession = ?,
                    groupe_sanguin = ?, mutuelle = ?, id_mutuelle = ?, numero_assurance = ?,
                    contact_urgence_nom = ?, contact_urgence_telephone = ?
                WHERE id_patient = ?
                """;
        PreparedStatement statement = null;
        try {
            var parameters = new ArrayList<>(Arrays.asList(patientParameters(patient)));
            parameters.add(patient.getIdPatient());
            statement = JdbcUtil.prepareStatement(connection, sql, false, parameters.toArray());
            var affectedRows = statement.executeUpdate();
            JdbcUtil.logAffectedRows("Modification du patient", affectedRows);
            if (affectedRows == 0 && !patientExists(patient.getIdPatient())) {
                return false;
            }
            return true;
        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException(
                    "Erreur pendant la modification du patient " + patient.getIdPatient(), e);
        } finally {
            JdbcUtil.closeResource(statement);
        }
    }

    @Override
    public boolean updateMutuelle(Long idPatient, Long idMutuelle, String nomMutuelle, String numeroAssurance) {
        if (idPatient == null) return false;
        PreparedStatement statement = null;
        try {
            statement = JdbcUtil.prepareStatement(connection,
                    "UPDATE patients SET id_mutuelle = ?, mutuelle = ?, numero_assurance = ? WHERE id_patient = ?",
                    false, idMutuelle, nomMutuelle, numeroAssurance, idPatient);
            var affectedRows = statement.executeUpdate();
            JdbcUtil.logAffectedRows("Mutuelle du patient", affectedRows);
            return affectedRows > 0 || patientExists(idPatient);
        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException(
                    "Erreur pendant le changement de mutuelle du patient " + idPatient, e);
        } finally {
            JdbcUtil.closeResource(statement);
        }
    }

    @Override
    public boolean updateArchive(Long idPatient, boolean archive) {
        if (idPatient == null) return false;
        PreparedStatement statement = null;
        try {
            statement = JdbcUtil.prepareStatement(connection,
                    "UPDATE patients SET archive = ? WHERE id_patient = ?", false, archive, idPatient);
            var affectedRows = statement.executeUpdate();
            JdbcUtil.logAffectedRows(archive ? "Archivage du patient" : "Désarchivage du patient", affectedRows);
            return affectedRows > 0 || patientExists(idPatient);
        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException(
                    "Erreur pendant le changement d'archivage du patient " + idPatient, e);
        } finally {
            JdbcUtil.closeResource(statement);
        }
    }

    @Override
    public boolean delete(Patient patient) {
        return patient != null && deleteById(patient.getIdPatient());
    }

    @Override
    public boolean deleteById(Long identity) {
        if (identity == null) return false;
        PreparedStatement statement = null;
        try {
            statement = JdbcUtil.prepareStatement(
                    connection, "DELETE FROM patients WHERE id_patient = ?", false, identity);
            var affectedRows = statement.executeUpdate();
            JdbcUtil.logAffectedRows("Suppression du patient", affectedRows);
            return affectedRows > 0;
        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException("Erreur pendant la suppression du patient " + identity, e);
        } finally {
            JdbcUtil.closeResource(statement);
        }
    }

    /** Génère l'identifiant lisible PAT-0001... à partir de l'id technique. */
    private void attribuerCodePatient(Patient patient) throws SQLException {
        if (patient.getCodePatient() != null && !patient.getCodePatient().isBlank()) return;
        var code = String.format("PAT-%04d", patient.getIdPatient());
        PreparedStatement statement = null;
        try {
            statement = JdbcUtil.prepareStatement(connection,
                    "UPDATE patients SET code_patient = ? WHERE id_patient = ?", false,
                    code, patient.getIdPatient());
            statement.executeUpdate();
            patient.setCodePatient(code);
        } finally {
            JdbcUtil.closeResource(statement);
        }
    }

    // ------------------------------------------------------------------
    // Recherche avancée (BF-36) : filtre + tri + pagination côté SQL
    // ------------------------------------------------------------------

    private static final String VILLE_SQL =
            "COALESCE(NULLIF(TRIM(SUBSTRING_INDEX(adresse, ',', -1)), ''), 'Non renseignée')";

    private record Filtre(String where, List<Object> parametres) { }

    @Override
    public long count(PatientSearchRequest criteres) {
        var filtre = construireFiltre(criteres);
        PreparedStatement statement = null;
        ResultSet resultSet = null;
        try {
            statement = JdbcUtil.prepareStatement(connection,
                    "SELECT COUNT(*) FROM patients" + filtre.where(), false,
                    filtre.parametres().toArray());
            resultSet = statement.executeQuery();
            return resultSet.next() ? resultSet.getLong(1) : 0L;
        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException("Erreur pendant le comptage des patients", e);
        } finally {
            JdbcUtil.closeResource(resultSet);
            JdbcUtil.closeResource(statement);
        }
    }

    @Override
    public List<Patient> search(PatientSearchRequest criteres, int offset, int limit) {
        var filtre = construireFiltre(criteres);
        var parametres = new ArrayList<>(filtre.parametres());
        parametres.add(limit);
        parametres.add(offset);
        return findPatients("SELECT " + SELECT_COLUMNS + " FROM patients" + filtre.where()
                        + " ORDER BY " + construireOrdre(criteres) + " LIMIT ? OFFSET ?",
                parametres.toArray());
    }

    private Filtre construireFiltre(PatientSearchRequest criteres) {
        var clauses = new ArrayList<String>();
        var parametres = new ArrayList<Object>();
        var statut = criteres == null || criteres.statut() == null
                ? PatientStatusFilter.ACTIFS : criteres.statut();
        switch (statut) {
            case ACTIFS -> clauses.add("archive = FALSE");
            case ARCHIVES -> clauses.add("archive = TRUE");
            case TOUS -> { }
        }
        if (criteres != null) {
            var texte = criteres.recherche() == null ? "" : criteres.recherche().trim();
            if (!texte.isEmpty()) {
                var motif = "%" + echapperLike(texte) + "%";
                clauses.add("(LOWER(nom) LIKE LOWER(?) OR LOWER(prenom) LIKE LOWER(?)"
                        + " OR LOWER(CONCAT_WS(' ', prenom, nom)) LIKE LOWER(?)"
                        + " OR LOWER(CONCAT_WS(' ', nom, prenom)) LIKE LOWER(?)"
                        + " OR telephone LIKE ? OR LOWER(code_patient) LIKE LOWER(?))");
                for (var i = 0; i < 6; i++) parametres.add(motif);
            }
            if (criteres.sexe() != null) {
                clauses.add("sexe = ?");
                parametres.add(criteres.sexe().name());
            }
            if (criteres.groupeSanguin() != null) {
                clauses.add("groupe_sanguin = ?");
                parametres.add(criteres.groupeSanguin().name());
            }
        }
        var where = clauses.isEmpty() ? "" : " WHERE " + String.join(" AND ", clauses);
        return new Filtre(where, parametres);
    }

    /** Ordre déterministe : regroupement, tri demandé, puis nom, prénom, id_patient. */
    private String construireOrdre(PatientSearchRequest criteres) {
        var parties = new ArrayList<String>();
        var groupe = criteres == null || criteres.groupField() == null
                ? PatientGroupField.AUCUN : criteres.groupField();
        switch (groupe) {
            case SEXE -> parties.add("COALESCE(sexe, 'Non renseigné') ASC");
            case VILLE -> parties.add(VILLE_SQL + " ASC");
            case AUCUN -> { }
        }
        var tri = criteres == null || criteres.sortField() == null
                ? PatientSortField.NOM : criteres.sortField();
        var sens = criteres != null && criteres.direction() == SortDirection.DESCENDANT
                ? "DESC" : "ASC";
        switch (tri) {
            case NOM -> { parties.add("nom " + sens); parties.add("prenom " + sens); }
            case AGE -> { parties.add("age IS NULL"); parties.add("age " + sens); }
            case SEXE -> parties.add("COALESCE(sexe, '') " + sens);
            case VILLE -> parties.add(VILLE_SQL + " " + sens);
            case EMAIL -> { parties.add("email IS NULL"); parties.add("email " + sens); }
        }
        parties.add("nom ASC");
        parties.add("prenom ASC");
        parties.add("id_patient ASC");
        return String.join(", ", parties);
    }

    private String echapperLike(String texte) {
        return texte.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }

    private List<Patient> findPatients(String sql, Object... parameters) {
        var patients = new ArrayList<Patient>();
        PreparedStatement statement = null;
        ResultSet resultSet = null;
        try {
            statement = JdbcUtil.prepareStatement(connection, sql, false, parameters);
            resultSet = statement.executeQuery();
            while (resultSet.next()) patients.add(RowMappers.toPatient(resultSet));
        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException("Erreur pendant la lecture des patients", e);
        } finally {
            JdbcUtil.closeResource(resultSet);
            JdbcUtil.closeResource(statement);
        }
        patients.forEach(this::chargerRelations);
        return patients;
    }

    private void chargerRelations(Patient patient) {
        patient.chargerAntecedents(antecedentRepo.findByPatientId(patient.getIdPatient()));
        patient.setDossierMedical(dossierMedicalRepo.findByPatient(patient));
    }

    private Object[] patientParameters(Patient patient) {
        return new Object[] {
                patient.getNom(), patient.getPrenom(), patient.getAge(),
                patient.getDateNaissance() == null ? null : Date.valueOf(patient.getDateNaissance()),
                patient.getSexe() == null ? null : patient.getSexe().name(),
                patient.getCin(), patient.getTelephone(), patient.getEmail(), patient.getAdresse(),
                patient.getProfession(),
                patient.getGroupeSanguin() == null ? null : patient.getGroupeSanguin().name(),
                patient.getMutuelle(), patient.getIdMutuelle(), patient.getNumeroAssurance(),
                patient.getContactUrgenceNom(), patient.getContactUrgenceTelephone()
        };
    }

    private void requirePatient(Patient patient) {
        if (patient == null) throw new IllegalArgumentException("Le patient est obligatoire");
        if (patient.getNom() == null || patient.getNom().isBlank()) {
            throw new IllegalArgumentException("Le nom du patient est obligatoire");
        }
    }

    private boolean patientExists(Long patientId) {
        PreparedStatement statement = null;
        ResultSet resultSet = null;
        try {
            statement = JdbcUtil.prepareStatement(
                    connection, "SELECT 1 FROM patients WHERE id_patient = ?", false, patientId);
            resultSet = statement.executeQuery();
            return resultSet.next();
        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException(
                    "Erreur pendant la vérification du patient " + patientId, e);
        } finally {
            JdbcUtil.closeResource(resultSet);
            JdbcUtil.closeResource(statement);
        }
    }

}