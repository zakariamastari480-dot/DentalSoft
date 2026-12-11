package ma.dentalPro.repository.billing;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import ma.dentalPro.domain.billing.Facture;
import ma.dentalPro.domain.enums.StatutFacture;
import ma.dentalPro.dto.billing.PageResult;

public class FactureRepository {

    public Optional<Facture> findById(Connection conn, Long idFacture) throws SQLException {
        String sql = """
            SELECT id_facture, id_consultation, numero_facture, date_emission,
                   montant_brut, part_mutuelle, montant_net, reste_a_payer, statut
            FROM factures
            WHERE id_facture = ?
            """;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, idFacture);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(mapFacture(rs)) : Optional.empty();
            }
        }
    }

    public boolean existsByConsultationId(Connection conn, Long idConsultation) throws SQLException {
        String sql = "SELECT 1 FROM factures WHERE id_consultation = ? LIMIT 1";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, idConsultation);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    public Facture insert(Connection conn, Facture facture) throws SQLException {
        String sql = """
            INSERT INTO factures (
                id_consultation, numero_facture, date_emission,
                montant_brut, part_mutuelle, montant_net, reste_a_payer, statut
            ) VALUES (?, ?, ?, ?, ?, ?, ?, ?)
            """;
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, facture.getIdConsultation());
            ps.setString(2, facture.getNumeroFacture());
            ps.setDate(3, Date.valueOf(facture.getDateEmission()));
            ps.setBigDecimal(4, facture.getMontantBrut());
            ps.setBigDecimal(5, facture.getPartMutuelle());
            ps.setBigDecimal(6, facture.getMontantNet());
            ps.setBigDecimal(7, facture.getResteAPayer());
            ps.setString(8, facture.getStatut().name());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    facture.setIdFacture(keys.getLong(1));
                }
            }
            return facture;
        }
    }

    public void updateApresOperation(Connection conn, Facture facture) throws SQLException {
        String sql = """
            UPDATE factures
            SET montant_net = ?, reste_a_payer = ?, statut = ?
            WHERE id_facture = ?
            """;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setBigDecimal(1, facture.getMontantNet());
            ps.setBigDecimal(2, facture.getResteAPayer());
            ps.setString(3, facture.getStatut().name());
            ps.setLong(4, facture.getIdFacture());
            ps.executeUpdate();
        }
    }

    public PageResult<Facture> findPage(Connection conn, StatutFacture statut, int page, int pageSize)
            throws SQLException {
        int safePage = Math.max(1, page);
        int safeSize = Math.max(1, pageSize);
        int offset = (safePage - 1) * safeSize;

        StringBuilder where = new StringBuilder(" WHERE 1=1");
        List<Object> params = new ArrayList<>();
        if (statut != null) {
            where.append(" AND statut = ?");
            params.add(statut.name());
        }

        long total = countWithWhere(conn, where.toString(), params);

        StringBuilder dataSql = new StringBuilder("""
            SELECT id_facture, id_consultation, numero_facture, date_emission,
                   montant_brut, part_mutuelle, montant_net, reste_a_payer, statut
            FROM factures
            """);
        dataSql.append(where);
        dataSql.append(" ORDER BY date_emission DESC, id_facture DESC LIMIT ? OFFSET ?");

        List<Object> dataParams = new ArrayList<>(params);
        dataParams.add(safeSize);
        dataParams.add(offset);

        List<Facture> items = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(dataSql.toString())) {
            bindParams(ps, dataParams);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    items.add(mapFacture(rs));
                }
            }
        }

        return PageResult.<Facture>builder()
                .items(items)
                .page(safePage)
                .pageSize(safeSize)
                .totalElements(total)
                .build();
    }

    private long countWithWhere(Connection conn, String where, List<Object> params) throws SQLException {
        String sql = "SELECT COUNT(*) FROM factures" + where;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            bindParams(ps, params);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getLong(1) : 0L;
            }
        }
    }

    private void bindParams(PreparedStatement ps, List<Object> params) throws SQLException {
        for (int i = 0; i < params.size(); i++) {
            ps.setObject(i + 1, params.get(i));
        }
    }

    private Facture mapFacture(ResultSet rs) throws SQLException {
        Date dateEmission = rs.getDate("date_emission");
        return Facture.builder()
                .idFacture(rs.getLong("id_facture"))
                .idConsultation(rs.getLong("id_consultation"))
                .numeroFacture(rs.getString("numero_facture"))
                .dateEmission(dateEmission != null ? dateEmission.toLocalDate() : null)
                .montantBrut(rs.getBigDecimal("montant_brut"))
                .partMutuelle(rs.getBigDecimal("part_mutuelle"))
                .montantNet(rs.getBigDecimal("montant_net"))
                .resteAPayer(rs.getBigDecimal("reste_a_payer"))
                .statut(StatutFacture.valueOf(rs.getString("statut")))
                .build();
    }
}