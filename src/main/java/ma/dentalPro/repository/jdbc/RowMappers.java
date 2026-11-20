package ma.dentalPro.repository.jdbc;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import ma.dentalPro.domain.Antecedent;
import ma.dentalPro.domain.Document;
import ma.dentalPro.domain.DossierMedical;
import ma.dentalPro.domain.Mutuelle;
import ma.dentalPro.domain.Patient;
import ma.dentalPro.domain.TypeAntecedent;
import ma.dentalPro.domain.TypeDocument;

/**
 * Centralise les fonctions qui transforment une ligne SQL en objet metier.
 * Les futurs mappings Consultation, RendezVous et autres entites seront ajoutes ici.
 */
public final class RowMappers {

    private RowMappers() {
    }

    /**
     * Transforme une ligne de la table patients en objet Patient.
     */
    public static Patient toPatient(ResultSet resultSet) throws SQLException {
        var patient = new Patient();
        patient.setIdPatient(resultSet.getLong("id_patient"));
        patient.setNom(resultSet.getString("nom"));
        patient.setPrenom(resultSet.getString("prenom"));
        patient.setAge(resultSet.getInt("age"));
        return patient;
    }

    public static Mutuelle toMutuelle(ResultSet resultSet) throws SQLException {
        return new Mutuelle(
                resultSet.getLong("id_mutuelle"),
                resultSet.getString("nom"),
                resultSet.getDouble("taux_couverture")
        );
    }

    public static DossierMedical toDossierMedical(ResultSet resultSet) throws SQLException {
        return new DossierMedical(
                resultSet.getLong("id_dossier"),
                resultSet.getLong("id_patient"),
                resultSet.getString("medecin_traitant"),
                resultSet.getObject("date_creation", LocalDate.class)
        );
    }

    public static Antecedent toAntecedent(ResultSet resultSet) throws SQLException {
        return new Antecedent(
                resultSet.getLong("id_antecedent"),
                resultSet.getLong("id_dossier"),
                TypeAntecedent.valueOf(resultSet.getString("type")),
                resultSet.getString("description")
        );
    }

    public static Document toDocument(ResultSet resultSet) throws SQLException {
        return new Document(
                resultSet.getLong("id_document"),
                resultSet.getLong("id_dossier"),
                TypeDocument.valueOf(resultSet.getString("type")),
                resultSet.getString("nom_fichier"),
                resultSet.getString("chemin_fichier"),
                resultSet.getObject("date_ajout", LocalDate.class)
        );
    }
}