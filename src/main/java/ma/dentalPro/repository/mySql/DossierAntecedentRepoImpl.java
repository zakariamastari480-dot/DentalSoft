package ma.dentalPro.repository.mySql;

import java.sql.Connection;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.List;
import ma.dentalPro.domain.DossierAntecedent;
import ma.dentalPro.domain.NiveauRisque;
import ma.dentalPro.domain.TypeAntecedent;
import ma.dentalPro.repository.api.DossierAntecedentRepo;
import ma.dentalPro.repository.jdbc.JdbcQuery;

public class DossierAntecedentRepoImpl implements DossierAntecedentRepo {

    private final Connection connection;

    public DossierAntecedentRepoImpl(Connection connection) {
        this.connection = connection;
    }

    @Override
    public List<DossierAntecedent> findByDossierId(Long idDossier) {
        if (idDossier == null) {
            return List.of();
        }
        String sql = """
                SELECT da.id_dossier_antecedent, da.id_dossier, da.id_antecedent,
                       a.type, a.description, da.niveau_risque, da.commentaire, da.date_ajout
                FROM dossier_antecedent da
                JOIN antecedents a ON a.id_antecedent = da.id_antecedent
                WHERE da.id_dossier = ?
                ORDER BY da.date_ajout DESC, da.id_dossier_antecedent DESC
                """;
        return JdbcQuery.list(connection, sql, rs -> {
            Timestamp ts = rs.getTimestamp("date_ajout");
            String risqueStr = rs.getString("niveau_risque");
            NiveauRisque risque = risqueStr == null ? NiveauRisque.MODERE : NiveauRisque.valueOf(risqueStr);
            return DossierAntecedent.builder()
                    .idDossierAntecedent(rs.getLong("id_dossier_antecedent"))
                    .idDossier(rs.getLong("id_dossier"))
                    .idAntecedent(rs.getLong("id_antecedent"))
                    .typeAntecedent(TypeAntecedent.valueOf(rs.getString("type")))
                    .descriptionAntecedent(rs.getString("description"))
                    .niveauRisque(risque)
                    .commentaire(rs.getString("commentaire"))
                    .dateAjout(ts == null ? null : ts.toLocalDateTime())
                    .build();
        }, "Erreur lecture des antécédents du dossier " + idDossier, idDossier);
    }

    @Override
    public DossierAntecedent save(DossierAntecedent item) {
        if (item == null || item.getIdDossier() == null || item.getIdAntecedent() == null) {
            throw new IllegalArgumentException("Dossier et antécédent obligatoires");
        }
        LocalDateTime now = item.getDateAjout() == null ? LocalDateTime.now() : item.getDateAjout();
        NiveauRisque risque = item.getNiveauRisque() == null ? NiveauRisque.MODERE : item.getNiveauRisque();
        String sql = """
                INSERT INTO dossier_antecedent (id_dossier, id_antecedent, niveau_risque, commentaire, date_ajout)
                VALUES (?, ?, ?, ?, ?)
                """;
        long id = JdbcQuery.insert(connection, sql, "Ajout antécédent dossier",
                "Erreur ajout antécédent au dossier",
                item.getIdDossier(), item.getIdAntecedent(), risque.name(),
                item.getCommentaire(), Timestamp.valueOf(now));
        item.setIdDossierAntecedent(id);
        item.setNiveauRisque(risque);
        item.setDateAjout(now);
        return item;
    }

    @Override
    public boolean update(DossierAntecedent item) {
        if (item == null || item.getIdDossierAntecedent() == null) {
            return false;
        }
        NiveauRisque risque = item.getNiveauRisque() == null ? NiveauRisque.MODERE : item.getNiveauRisque();
        String sql = """
                UPDATE dossier_antecedent
                SET niveau_risque = ?, commentaire = ?
                WHERE id_dossier_antecedent = ?
                """;
        return JdbcQuery.execute(connection, sql, "Modification antécédent dossier",
                "Erreur modification antécédent dossier",
                risque.name(), item.getCommentaire(), item.getIdDossierAntecedent()) > 0;
    }

    @Override
    public boolean deleteById(Long idDossierAntecedent) {
        if (idDossierAntecedent == null) {
            return false;
        }
        return JdbcQuery.execute(connection,
                "DELETE FROM dossier_antecedent WHERE id_dossier_antecedent = ?",
                "Suppression antécédent dossier",
                "Erreur suppression antécédent dossier", idDossierAntecedent) > 0;
    }
}