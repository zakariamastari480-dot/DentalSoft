package ma.dentalPro.repository.jdbc;

import java.sql.ResultSet;
import java.sql.SQLException;
<<<<<<< HEAD
import java.time.LocalDate;
import ma.dentalPro.domain.Antecedent;
import ma.dentalPro.domain.Document;
import ma.dentalPro.domain.DossierMedical;
import ma.dentalPro.domain.Mutuelle;
import ma.dentalPro.domain.Patient;
import ma.dentalPro.domain.TypeAntecedent;
import ma.dentalPro.domain.TypeDocument;
import ma.dentalPro.domain.GroupeSanguin;
import ma.dentalPro.domain.Sexe;
import java.time.LocalDateTime;

/**
 * Centralise les fonctions qui transforment une ligne SQL en objet metier.
 * Les futurs mappings Consultation, RendezVous et autres entites seront ajoutes ici.
=======
import ma.dentalPro.domain.enums.*;
import ma.dentalPro.domain.patient.Antecedent;
import ma.dentalPro.domain.patient.DossierMedical;
import ma.dentalPro.domain.patient.Patient;
import ma.dentalPro.domain.users.*;

/**
 * Centralise les fonctions qui transforment une ligne SQL en objet métier.
 * Les futurs mappings Consultation, RendezVous et autres entités seront ajoutés ici.
>>>>>>> origin/hind-br
 */
public final class RowMappers {

    private RowMappers() {
    }

<<<<<<< HEAD
    /**
     * Transforme une ligne de la requête patients (+ LEFT JOIN mutuelles) en objet Patient.
     */
=======
>>>>>>> origin/hind-br
    public static Patient toPatient(ResultSet resultSet) throws SQLException {
        var patient = new Patient();
        patient.setIdPatient(resultSet.getLong("id_patient"));
        patient.setNom(resultSet.getString("nom"));
        patient.setPrenom(resultSet.getString("prenom"));
<<<<<<< HEAD
        patient.setDateNaissance(resultSet.getObject("date_naissance", LocalDate.class));

        var sexe = resultSet.getString("sexe");
        patient.setSexe(sexe == null ? null : Sexe.valueOf(sexe));

=======

        var age = resultSet.getObject("age", Integer.class);
        patient.setAge(age);
        var naissance = resultSet.getDate("date_naissance");
        patient.setDateNaissance(naissance == null ? null : naissance.toLocalDate());

        var sexe = resultSet.getString("sexe");
        patient.setSexe(sexe == null ? null : Sexe.valueOf(sexe));
>>>>>>> origin/hind-br
        patient.setCin(resultSet.getString("cin"));
        patient.setTelephone(resultSet.getString("telephone"));
        patient.setEmail(resultSet.getString("email"));
        patient.setAdresse(resultSet.getString("adresse"));
        patient.setProfession(resultSet.getString("profession"));

<<<<<<< HEAD
        var groupe = resultSet.getString("groupe_sanguin");
        if (groupe != null) {
            patient.setGroupeSanguin(GroupeSanguin.valueOf(groupe));
        }

        patient.setNumeroAssurance(resultSet.getString("numero_assurance"));
        patient.setContactUrgenceNom(resultSet.getString("contact_urgence_nom"));
        patient.setContactUrgenceTelephone(resultSet.getString("contact_urgence_telephone"));

        patient.setIdMutuelle(resultSet.getObject("m_id", Long.class));
        patient.setMutuelle(resultSet.getString("m_nom"));
        patient.setArchive(resultSet.getBoolean("archive"));
        patient.setDateArchivage(resultSet.getObject("date_archivage", LocalDateTime.class));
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
=======
        var groupeSanguin = resultSet.getString("groupe_sanguin");
        patient.setGroupeSanguin(groupeSanguin == null
                ? GroupeSanguin.INCONNU
                : GroupeSanguin.valueOf(groupeSanguin));
        patient.setMutuelle(resultSet.getString("mutuelle"));
        patient.setNumeroAssurance(resultSet.getString("numero_assurance"));
        patient.setContactUrgenceNom(resultSet.getString("contact_urgence_nom"));
        patient.setContactUrgenceTelephone(resultSet.getString("contact_urgence_telephone"));
        return patient;
    }

    public static Antecedent toAntecedent(ResultSet resultSet) throws SQLException {
        return Antecedent.builder()
                .idAntecedent(resultSet.getLong("id_antecedent"))
                .code(resultSet.getString("code"))
                .type(TypeAntecedent.valueOf(resultSet.getString("type")))
                .libelle(resultSet.getString("libelle"))
                .description(resultSet.getString("description"))
                .priorite(PrioriteAntecedent.valueOf(resultSet.getString("priorite")))
                .actif(resultSet.getBoolean("actif"))
                .build();
    }

    public static DossierMedical toDossierMedical(
            ResultSet resultSet,
            Patient patient
    ) throws SQLException {
        var medecin = new Medecin();
        var medecinId = resultSet.getObject("id_medecin_createur", Long.class);
        medecin.setId(medecinId);

        var dossier = new DossierMedical();
        dossier.setIdDossier(resultSet.getLong("id_dossier"));
        dossier.setNumeroDossier(resultSet.getString("numero_dossier"));
        dossier.setPatientProprietaire(patient);
        dossier.setMedecinCreateur(medecinId == null ? null : medecin);
        dossier.setDateCreation(resultSet.getTimestamp("date_creation").toLocalDateTime());
        dossier.setDateDerniereMiseAJour(
                resultSet.getTimestamp("date_derniere_mise_a_jour").toLocalDateTime());
        return dossier;
    }

    public static Role toRole(ResultSet resultSet) throws SQLException {
        return new Role(
                resultSet.getLong("id_role"),
                resultSet.getString("libelle"),
                RoleType.valueOf(resultSet.getString("type")),
                new java.util.ArrayList<>()
        );
    }

    public static Utilisateur toUtilisateur(ResultSet resultSet) throws SQLException {
        var kind = resultSet.getString("user_kind");
        Utilisateur utilisateur = switch (kind == null ? "UTILISATEUR" : kind) {
            case "MEDECIN" -> new Medecin();
            case "SECRETAIRE" -> new Secretaire();
            case "ADMIN" -> new Admin();
            default -> new Utilisateur();
        };
        utilisateur.setId(resultSet.getLong("id_utilisateur"));
        utilisateur.setNom(resultSet.getString("nom"));
        utilisateur.setPrenom(resultSet.getString("prenom"));
        utilisateur.setEmail(resultSet.getString("email"));
        utilisateur.setAdresse(resultSet.getString("adresse"));
        utilisateur.setCin(resultSet.getString("cin"));
        utilisateur.setTel(resultSet.getString("tel"));

        var sexe = resultSet.getString("sexe");
        utilisateur.setSexe(sexe == null ? null : Sexe.valueOf(sexe));
        utilisateur.setLogin(resultSet.getString("login"));
        utilisateur.setMotDePasse(resultSet.getString("mot_de_passe"));

        var lastLogin = resultSet.getTimestamp("last_login_date");
        utilisateur.setLastLoginDate(lastLogin == null ? null : lastLogin.toLocalDateTime());
        var naissance = resultSet.getDate("date_naissance");
        utilisateur.setDateNaissance(naissance == null ? null : naissance.toLocalDate());
        utilisateur.setAvatar(resultSet.getString("avatar"));
        if (utilisateur instanceof Staff staff) {
            staff.setSalaire(resultSet.getObject("salaire", Double.class));
            staff.setPrime(resultSet.getObject("prime", Double.class));
            var recrutement = resultSet.getDate("date_recrutement");
            staff.setDateRecrutement(recrutement == null ? null : recrutement.toLocalDate());
            staff.setSoldeConge(resultSet.getObject("solde_conge", Integer.class));
            staff.setMatricule(resultSet.getString("matricule"));
            staff.setFonction(resultSet.getString("fonction"));
            staff.setActif(resultSet.getObject("staff_actif", Boolean.class));
        }
        if (utilisateur instanceof Medecin medecin) {
            medecin.setSpecialite(resultSet.getString("specialite"));
            medecin.setNumeroOrdre(resultSet.getString("numero_ordre"));
            medecin.setGrade(resultSet.getString("grade_medecin"));
        } else if (utilisateur instanceof Secretaire secretaire) {
            secretaire.setPoste(resultSet.getString("poste_secretaire"));
            secretaire.setNiveauEtude(resultSet.getString("niveau_etude"));
            secretaire.setLangues(resultSet.getString("langues"));
        } else if (utilisateur instanceof Admin admin) {
            admin.setNiveauAcces(resultSet.getString("niveau_acces"));
            admin.setPerimetreAdministration(resultSet.getString("perimetre_administration"));
            var nomination = resultSet.getDate("date_nomination");
            admin.setDateNomination(nomination == null ? null : nomination.toLocalDate());
        }
        return utilisateur;
    }

}
>>>>>>> origin/hind-br
