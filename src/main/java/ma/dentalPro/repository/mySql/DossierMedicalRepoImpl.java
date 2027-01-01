package ma.dentalPro.repository.mySql;

import java.sql.Connection;
import java.time.LocalDate;
import java.util.List;
import ma.dentalPro.domain.DossierMedical;
import ma.dentalPro.repository.api.DossierMedicalRepo;
import ma.dentalPro.repository.jdbc.JdbcQuery;
import ma.dentalPro.repository.jdbc.RowMappers;

/**
 * Implémentation JDBC/MySQL du repository des dossiers médicaux.
 * NB : le dossier est créé automatiquement par PatientRepoImpl.save() ; save() ici sert aux cas particuliers.
 */
public class DossierMedicalRepoImpl implements DossierMedicalRepo {

    private static final String SELECT_COLUMNS = "id_dossier, id_patient, medecin_traitant, date_creation";
    private final Connection connection;

    public DossierMedicalRepoImpl(Connection connection) {
        this.connection = connection;
    }

    @Override
    public List<DossierMedical> findAll() {
        return JdbcQuery.list(connection, "SELECT " + SELECT_COLUMNS + " FROM dossiers_medicaux ORDER BY id_dossier",
                RowMappers::toDossierMedical, "Erreur pendant la lecture des dossiers médicaux");
    }

    @Override
    public DossierMedical findById(Long identity) {
        if (identity == null) {
            return null;
        }
        return JdbcQuery.one(connection,
                "SELECT " + SELECT_COLUMNS + " FROM dossiers_medicaux WHERE id_dossier = ?",
                RowMappers::toDossierMedical, "Erreur pendant la recherche du dossier " + identity, identity);
    }

    @Override
    public DossierMedical findByPatientId(Long idPatient) {
        if (idPatient == null) {
            return null;
        }
        return JdbcQuery.one(connection,
                "SELECT " + SELECT_COLUMNS + " FROM dossiers_medicaux WHERE id_patient = ?",
                RowMappers::toDossierMedical,
                "Erreur pendant la recherche du dossier du patient " + idPatient, idPatient);
    }

    @Override
    public DossierMedical save(DossierMedical newElement) {
        if (newElement == null) {
            throw new IllegalArgumentException("Le dossier à enregistrer ne peut pas être null");
        }
        if (newElement.getDateCreation() == null) {
            newElement.setDateCreation(LocalDate.now());
        }
        var id = JdbcQuery.insert(connection,
                "INSERT INTO dossiers_medicaux (id_patient, medecin_traitant, date_creation) VALUES (?, ?, ?)",
                "Ajout du dossier médical", "Erreur pendant la création du dossier médical",
                newElement.getIdPatient(), newElement.getMedecinTraitant(), newElement.getDateCreation());
        newElement.setIdDossier(id);
        return newElement;
    }

    /** Seul le médecin traitant est modifiable : le patient et la date de création ne changent jamais. */
    @Override
    public boolean update(DossierMedical newValuesElement) {
        if (newValuesElement == null || newValuesElement.getIdDossier() == null) {
            return false;
        }
        return JdbcQuery.execute(connection,
                "UPDATE dossiers_medicaux SET medecin_traitant = ? WHERE id_dossier = ?",
                "Modification du dossier médical", "Erreur pendant la modification du dossier médical",
                newValuesElement.getMedecinTraitant(), newValuesElement.getIdDossier()) > 0;
    }

    @Override
    public boolean delete(DossierMedical element) {
        return element != null && deleteById(element.getIdDossier());
    }

    @Override
    public boolean deleteById(Long identity) {
        if (identity == null) {
            return false;
        }
        return JdbcQuery.execute(connection, "DELETE FROM dossiers_medicaux WHERE id_dossier = ?",
                "Suppression du dossier médical", "Erreur pendant la suppression du dossier " + identity,
                identity) > 0;
    }
}
