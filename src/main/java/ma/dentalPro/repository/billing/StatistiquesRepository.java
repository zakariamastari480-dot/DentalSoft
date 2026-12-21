package ma.dentalPro.repository.billing;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import ma.dentalPro.dto.billing.TableauBordDTO;

public class StatistiquesRepository {

    public BigDecimal sumChiffreAffairesPeriode(Connection conn, LocalDate dateDebut, LocalDate dateFin)
            throws SQLException {
        String sql = """
            SELECT COALESCE(SUM(montant_net), 0.00)
            FROM factures
            WHERE statut <> 'ANNULEE'
              AND date_emission BETWEEN ? AND ?
            """;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setDate(1, Date.valueOf(dateDebut));
            ps.setDate(2, Date.valueOf(dateFin));
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getBigDecimal(1) : BigDecimal.ZERO;
            }
        }
    }

    public TableauBordDTO loadFinancialSummary(Connection conn, Long idCabinet,
                                               BigDecimal recettes, BigDecimal charges,
                                               LocalDate dateDebut, LocalDate dateFin) throws SQLException {
        BigDecimal safeRecettes = recettes != null ? recettes : BigDecimal.ZERO;
        BigDecimal safeCharges = charges != null ? charges : BigDecimal.ZERO;
        BigDecimal solde = safeRecettes.subtract(safeCharges);
        BigDecimal ca = sumChiffreAffairesPeriode(conn, dateDebut, dateFin);

        return TableauBordDTO.builder()
                .dateDebut(dateDebut)
                .dateFin(dateFin)
                .recettes(safeRecettes)
                .charges(safeCharges)
                .solde(solde)
                .chiffreAffaires(ca)
                .build();
    }
}