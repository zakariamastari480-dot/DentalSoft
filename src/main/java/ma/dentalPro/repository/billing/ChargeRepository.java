package ma.dentalPro.repository.billing;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import ma.dentalPro.domain.billing.Charge;
import ma.dentalPro.dto.billing.PageResult;

public class ChargeRepository {

    public Charge insert(Connection conn, Charge charge) throws SQLException {
        String sql = """
            INSERT INTO charges (id_cabinet, libelle, categorie, montant, date_charge)
            VALUES (?, ?, ?, ?, ?)
            """;
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, charge.getIdCabinet());
            ps.setString(2, charge.getLibelle());
            ps.setString(3, charge.getCategorie());
            ps.setBigDecimal(4, charge.getMontant());
            ps.setDate(5, Date.valueOf(charge.getDateCharge()));
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    charge.setIdCharge(keys.getLong(1));
                }
            }
            return charge;
        }
    }

    public PageResult<Charge> findPage(Connection conn, Long idCabinet, LocalDate dateDebut, LocalDate dateFin,
                                       int page, int pageSize) throws SQLException {
        int safePage = Math.max(1, page);
        int safeSize = Math.max(1, pageSize);
        int offset = (safePage - 1) * safeSize;

        StringBuilder where = new StringBuilder(" WHERE 1=1");
        List<Object> params = new ArrayList<>();
        if (idCabinet != null) {
            where.append(" AND id_cabinet = ?");
            params.add(idCabinet);
        }
        if (dateDebut != null) {
            where.append(" AND date_charge >= ?");
            params.add(Date.valueOf(dateDebut));
        }
        if (dateFin != null) {
            where.append(" AND date_charge <= ?");
            params.add(Date.valueOf(dateFin));
        }

        long total = countWithWhere(conn, where.toString(), params);

        StringBuilder dataSql = new StringBuilder("""
            SELECT id_charge, id_cabinet, libelle, categorie, montant, date_charge
            FROM charges
            """);
        dataSql.append(where);
        dataSql.append(" ORDER BY date_charge DESC, id_charge DESC LIMIT ? OFFSET ?");

        List<Object> dataParams = new ArrayList<>(params);
        dataParams.add(safeSize);
        dataParams.add(offset);

        List<Charge> items = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(dataSql.toString())) {
            bindParams(ps, dataParams);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    items.add(mapCharge(rs));
                }
            }
        }

        return PageResult.<Charge>builder()
                .items(items)
                .page(safePage)
                .pageSize(safeSize)
                .totalElements(total)
                .build();
    }

    public BigDecimal sumChargesPeriode(Connection conn, Long idCabinet, LocalDate dateDebut, LocalDate dateFin)
            throws SQLException {
        String sql = """
            SELECT COALESCE(SUM(montant), 0.00)
            FROM charges
            WHERE id_cabinet = ?
              AND date_charge BETWEEN ? AND ?
            """;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, idCabinet);
            ps.setDate(2, Date.valueOf(dateDebut));
            ps.setDate(3, Date.valueOf(dateFin));
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getBigDecimal(1) : BigDecimal.ZERO;
            }
        }
    }

    private long countWithWhere(Connection conn, String where, List<Object> params) throws SQLException {
        String sql = "SELECT COUNT(*) FROM charges" + where;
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

    private Charge mapCharge(ResultSet rs) throws SQLException {
        Date dateCharge = rs.getDate("date_charge");
        return Charge.builder()
                .idCharge(rs.getLong("id_charge"))
                .idCabinet(rs.getLong("id_cabinet"))
                .libelle(rs.getString("libelle"))
                .categorie(rs.getString("categorie"))
                .montant(rs.getBigDecimal("montant"))
                .dateCharge(dateCharge != null ? dateCharge.toLocalDate() : null)
                .build();
    }
}