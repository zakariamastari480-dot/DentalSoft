package ma.dentalPro.repository.mySql;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import ma.dentalPro.domain.PageResult;
import ma.dentalPro.domain.Patient;
import ma.dentalPro.domain.PatientRechercheCritere;
import ma.dentalPro.repository.api.PatientRepo;
import ma.dentalPro.repository.jdbc.JdbcQuery;
import ma.dentalPro.repository.jdbc.JdbcUtil;
import ma.dentalPro.repository.jdbc.RowMappers;

public class PatientRepoImpl implements PatientRepo {

    private static final String SELECT_PATIENT = """
            SELECT p.id_patient, p.nom, p.prenom, p.date_naissance, p.sexe, p.cin,
                   p.telephone, p.email, p.adresse, p.profession, p.groupe_sanguin,
                   p.numero_assurance, p.contact_urgence_nom, p.contact_urgence_telephone,
                   p.archive, p.date_archivage,
                   m.id_mutuelle AS m_id, m.nom AS m_nom
            FROM patients p
            LEFT JOIN mutuelles m ON m.id_mutuelle = p.id_mutuelle
            """;

    private static final String SQL_INSERT = """
            INSERT INTO patients (nom, prenom, date_naissance, sexe, cin, telephone, email,
                                  adresse, profession, groupe_sanguin, numero_assurance,
                                  contact_urgence_nom, contact_urgence_telephone)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            """;

    private static final String SQL_UPDATE = """
            UPDATE patients SET nom = ?, prenom = ?, date_naissance = ?, sexe = ?, cin = ?,
                   telephone = ?, email = ?, adresse = ?, profession = ?, groupe_sanguin = ?,
                   numero_assurance = ?, contact_urgence_nom = ?, contact_urgence_telephone = ?
            WHERE id_patient = ?
            """;

    private final Connection connection;

    public PatientRepoImpl(Connection connection) {
        this.connection = connection;
    }

    @Override
    public List<Patient> findAll() {
        return JdbcQuery.list(connection, SELECT_PATIENT + "ORDER BY p.id_patient ASC",
                RowMappers::toPatient, "Erreur pendant la lecture des patients");
    }

    @Override
    public Patient findById(Long identity) {
        if (identity == null) {
            return null;
        }
        return JdbcQuery.one(connection, SELECT_PATIENT + "WHERE p.id_patient = ?",
                RowMappers::toPatient, "Erreur pendant la recherche du patient " + identity, identity);
    }

    @Override
    public Patient save(Patient newElement) {
        if (newElement == null) {
            throw new IllegalArgumentException("Le patient à enregistrer ne peut pas être null");
        }
        try {
            var autoCommitInitial = connection.getAutoCommit();
            connection.setAutoCommit(false);
            try {
                var id = JdbcQuery.insert(connection, SQL_INSERT, "Ajout du patient",
                        "Erreur pendant l'enregistrement du patient", valeurs(newElement));

                JdbcQuery.insert(connection,
                        "INSERT INTO dossiers_medicaux (id_patient, date_creation) VALUES (?, ?)",
                        "Création du dossier médical",
                        "Erreur pendant la création du dossier médical",
                        id, LocalDate.now());

                JdbcQuery.insert(connection,
                        "INSERT INTO historique_administratif (id_patient, action, details, auteur_role, date_action) VALUES (?, ?, ?, ?, ?)",
                        "Historique création patient",
                        "Erreur enregistrement historique création patient",
                        id, "CREATION", "Création fiche patient et dossier médical #" + id,
                        "SYSTEME", LocalDateTime.now());

                connection.commit();
                newElement.setIdPatient(id);
                return newElement;
            } catch (RuntimeException e) {
                connection.rollback();
                throw e;
            } finally {
                connection.setAutoCommit(autoCommitInitial);
            }
        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException("Erreur de transaction pendant l'enregistrement du patient", e);
        }
    }

    @Override
    public boolean update(Patient newValuesElement) {
        if (newValuesElement == null || newValuesElement.getIdPatient() == null) {
            return false;
        }
        var valeurs = valeurs(newValuesElement);
        var parametres = Arrays.copyOf(valeurs, valeurs.length + 1);
        parametres[valeurs.length] = newValuesElement.getIdPatient();

        return JdbcQuery.execute(connection, SQL_UPDATE, "Modification du patient",
                "Erreur pendant la modification du patient " + newValuesElement.getIdPatient(),
                parametres) > 0;
    }

    @Override
    public boolean delete(Patient element) {
        return element != null && deleteById(element.getIdPatient());
    }

    @Override
    public boolean deleteById(Long identity) {
        if (identity == null) {
            return false;
        }
        return JdbcQuery.execute(connection, "DELETE FROM patients WHERE id_patient = ?",
                "Suppression du patient", "Erreur pendant la suppression du patient " + identity,
                identity) > 0;
    }

    @Override
    public List<Patient> findByNomLike(String mc) {
        return JdbcQuery.list(connection,
                SELECT_PATIENT + "WHERE LOWER(p.nom) LIKE LOWER(?) ORDER BY p.nom ASC, p.id_patient ASC",
                RowMappers::toPatient, "Erreur pendant la recherche des patients par nom",
                "%" + (mc == null ? "" : mc.trim()) + "%");
    }

    @Override
    public List<Patient> rechercher(String motCle) {
        var trimmed = motCle == null ? "" : motCle.trim();
        if (trimmed.isEmpty()) {
            return findAll();
        }
        var like = "%" + trimmed + "%";
        Long idExact = null;
        try {
            idExact = Long.parseLong(trimmed);
        } catch (NumberFormatException ignored) {
        }

        if (idExact != null) {
            var sql = SELECT_PATIENT + """
                    WHERE p.id_patient = ?
                       OR LOWER(p.nom) LIKE LOWER(?)
                       OR LOWER(p.prenom) LIKE LOWER(?)
                       OR p.telephone LIKE ?
                    ORDER BY p.nom ASC, p.prenom ASC, p.id_patient ASC
                    """;
            return JdbcQuery.list(connection, sql, RowMappers::toPatient,
                    "Erreur pendant la recherche des patients", idExact, like, like, like);
        }

        var sql = SELECT_PATIENT + """
                WHERE LOWER(p.nom) LIKE LOWER(?)
                   OR LOWER(p.prenom) LIKE LOWER(?)
                   OR p.telephone LIKE ?
                ORDER BY p.nom ASC, p.prenom ASC, p.id_patient ASC
                """;
        return JdbcQuery.list(connection, sql, RowMappers::toPatient,
                "Erreur pendant la recherche des patients", like, like, like);
    }

    @Override
    public PageResult<Patient> rechercherPagine(PatientRechercheCritere critere) {
        PatientRechercheCritere c = critere == null ? new PatientRechercheCritere() : critere;
        int taille = c.getTaillePage() <= 0 ? 15 : c.getTaillePage();
        int page = Math.max(0, c.getPage());

        StringBuilder where = new StringBuilder(" WHERE 1=1 ");
        List<Object> params = new ArrayList<>();

        if (c.getRecherche() != null && !c.getRecherche().isBlank()) {
            String q = c.getRecherche().trim();
            String like = "%" + q + "%";
            Long idExact = null;
            try {
                idExact = Long.parseLong(q);
            } catch (NumberFormatException ignored) {
            }
            if (idExact != null) {
                where.append(" AND (p.id_patient = ? OR LOWER(p.nom) LIKE LOWER(?) OR p.telephone LIKE ?) ");
                params.add(idExact);
                params.add(like);
                params.add(like);
            } else {
                where.append(" AND (LOWER(p.nom) LIKE LOWER(?) OR p.telephone LIKE ?) ");
                params.add(like);
                params.add(like);
            }
        }

        if (c.getArchive() != null) {
            where.append(" AND p.archive = ? ");
            params.add(c.getArchive());
        }

        if (c.getIdMutuelle() != null) {
            where.append(" AND p.id_mutuelle = ? ");
            params.add(c.getIdMutuelle());
        }

        if (c.getSexe() != null) {
            where.append(" AND p.sexe = ? ");
            params.add(c.getSexe().name());
        }

        Long totalObj = JdbcQuery.one(connection,
                "SELECT COUNT(*) FROM patients p LEFT JOIN mutuelles m ON m.id_mutuelle = p.id_mutuelle " + where,
                rs -> rs.getLong(1),
                "Erreur comptage patients", params.toArray());
        long total = totalObj == null ? 0L : totalObj;
        int totalPages = total == 0 ? 1 : (int) Math.ceil((double) total / taille);
        if (page >= totalPages) {
            page = Math.max(0, totalPages - 1);
        }
        int offset = page * taille;

        List<Object> pageParams = new ArrayList<>(params);
        pageParams.add(taille);
        pageParams.add(offset);

        String pageSql = SELECT_PATIENT + where
                + " ORDER BY p.nom ASC, p.prenom ASC, p.id_patient ASC LIMIT ? OFFSET ? ";
        List<Patient> items = JdbcQuery.list(connection, pageSql, RowMappers::toPatient,
                "Erreur pagination patients", pageParams.toArray());

        return PageResult.<Patient>builder()
                .items(items)
                .page(page)
                .taillePage(taille)
                .totalElements(total)
                .totalPages(totalPages)
                .build();
    }

    @Override
    public boolean updateMutuelle(Long idPatient, Long idMutuelle) {
        if (idPatient == null) {
            return false;
        }
        return JdbcQuery.execute(connection,
                "UPDATE patients SET id_mutuelle = ? WHERE id_patient = ?",
                "Rattachement de la mutuelle",
                "Erreur pendant le rattachement de la mutuelle au patient " + idPatient,
                idMutuelle, idPatient) > 0;
    }

    @Override
    public boolean archiver(Long idPatient) {
        if (idPatient == null) {
            return false;
        }
        return JdbcQuery.execute(connection,
                "UPDATE patients SET archive = TRUE, date_archivage = ? WHERE id_patient = ? AND archive = FALSE",
                "Archivage du patient",
                "Erreur pendant l'archivage du patient " + idPatient,
                LocalDateTime.now(), idPatient) > 0;
    }

    @Override
    public boolean desarchiver(Long idPatient) {
        if (idPatient == null) {
            return false;
        }
        return JdbcQuery.execute(connection,
                "UPDATE patients SET archive = FALSE, date_archivage = NULL WHERE id_patient = ? AND archive = TRUE",
                "Désarchivage du patient",
                "Erreur pendant le désarchivage du patient " + idPatient,
                idPatient) > 0;
    }

    private static Object[] valeurs(Patient p) {
        return new Object[]{
                p.getNom(),
                p.getPrenom(),
                p.getDateNaissance(),
                p.getSexe() == null ? null : p.getSexe().name(),
                p.getCin(),
                p.getTelephone(),
                p.getEmail(),
                p.getAdresse(),
                p.getProfession(),
                p.getGroupeSanguin() == null ? "INCONNU" : p.getGroupeSanguin().name(),
                p.getNumeroAssurance(),
                p.getContactUrgenceNom(),
                p.getContactUrgenceTelephone()
        };
    }
}