package ma.dentalPro.repository.consultation;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import ma.dentalPro.domain.consultation.Dent;
import ma.dentalPro.domain.enums.EtatDent;

public class DentRepository {

    private final Connection connection;

    public DentRepository(Connection connection) {
        this.connection = connection;
    }

    public List<Dent> findByDossierId(Long idDossier) throws SQLException {
        String sql = """
                SELECT id_dent, id_dossier, code_fdi, nom_dent, etat_dent, remarque
                FROM dents
                WHERE id_dossier = ?
                ORDER BY code_fdi ASC
                """;
        List<Dent> dents = new ArrayList<>();
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setLong(1, idDossier);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    dents.add(mapRow(rs));
                }
            }
        }
        return dents;
    }

    public Optional<Dent> findByDossierAndFdi(Long idDossier, int codeFdi) throws SQLException {
        String sql = """
                SELECT id_dent, id_dossier, code_fdi, nom_dent, etat_dent, remarque
                FROM dents
                WHERE id_dossier = ? AND code_fdi = ?
                """;
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setLong(1, idDossier);
            ps.setInt(2, codeFdi);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRow(rs));
                }
            }
        }
        return Optional.empty();
    }

    public Dent upsert(Dent dent) throws SQLException {
        String sql = """
                INSERT INTO dents (id_dossier, code_fdi, nom_dent, etat_dent, remarque)
                VALUES (?, ?, ?, ?, ?)
                ON DUPLICATE KEY UPDATE
                    nom_dent = VALUES(nom_dent),
                    etat_dent = VALUES(etat_dent),
                    remarque = VALUES(remarque)
                """;
        boolean previousAutoCommit = connection.getAutoCommit();
        try {
            connection.setAutoCommit(false);
            try (PreparedStatement ps = connection.prepareStatement(sql, PreparedStatement.RETURN_GENERATED_KEYS)) {
                ps.setLong(1, dent.getIdDossier());
                ps.setInt(2, dent.getCodeFdi());
                ps.setString(3, dent.getNom());
                ps.setString(4, (dent.getEtat() != null ? dent.getEtat() : EtatDent.SAINE).name());
                ps.setString(5, dent.getRemarque());
                ps.executeUpdate();
            }
            connection.commit();
            return findByDossierAndFdi(dent.getIdDossier(), dent.getCodeFdi()).orElse(dent);
        } catch (SQLException e) {
            connection.rollback();
            throw e;
        } finally {
            connection.setAutoCommit(previousAutoCommit);
        }
    }

    private Dent mapRow(ResultSet rs) throws SQLException {
        String etatStr = rs.getString("etat_dent");
        EtatDent etat = EtatDent.SAINE;
        if (etatStr != null && !etatStr.isBlank()) {
            try {
                etat = EtatDent.valueOf(etatStr.trim().toUpperCase());
            } catch (IllegalArgumentException ignored) {
                etat = EtatDent.SAINE;
            }
        }
        return Dent.builder()
                .idDent(rs.getLong("id_dent"))
                .idDossier(rs.getLong("id_dossier"))
                .codeFdi(rs.getInt("code_fdi"))
                .nom(rs.getString("nom_dent"))
                .etat(etat)
                .remarque(rs.getString("remarque"))
                .build();
    }
}