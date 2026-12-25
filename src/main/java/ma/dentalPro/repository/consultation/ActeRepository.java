package ma.dentalPro.repository.consultation;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import ma.dentalPro.domain.consultation.Acte;

public class ActeRepository {

    private final Connection connection;

    public ActeRepository(Connection connection) {
        this.connection = connection;
    }

    public List<Acte> findAllActifs() throws SQLException {
        String sql = """
                SELECT id_acte, code_acte, libelle, categorie, tarif_base, acte_global, actif
                FROM actes
                WHERE actif = TRUE
                ORDER BY categorie, libelle
                """;
        List<Acte> actes = new ArrayList<>();
        try (PreparedStatement ps = connection.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                actes.add(mapRow(rs));
            }
        }
        return actes;
    }

    public Optional<Acte> findById(Long idActe) throws SQLException {
        String sql = """
                SELECT id_acte, code_acte, libelle, categorie, tarif_base, acte_global, actif
                FROM actes
                WHERE id_acte = ?
                """;
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setLong(1, idActe);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRow(rs));
                }
            }
        }
        return Optional.empty();
    }

    private Acte mapRow(ResultSet rs) throws SQLException {
        BigDecimal tarif = rs.getBigDecimal("tarif_base");
        return Acte.builder()
                .idActe(rs.getLong("id_acte"))
                .code(rs.getString("code_acte"))
                .libelle(rs.getString("libelle"))
                .categorie(rs.getString("categorie"))
                .tarifBase(tarif != null ? tarif : BigDecimal.ZERO)
                .acteGlobal(rs.getBoolean("acte_global"))
                .actif(rs.getBoolean("actif"))
                .build();
    }
}