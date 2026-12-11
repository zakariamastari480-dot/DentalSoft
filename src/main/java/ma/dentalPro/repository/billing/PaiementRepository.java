package ma.dentalPro.repository.billing;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import ma.dentalPro.domain.billing.Paiement;
import ma.dentalPro.domain.enums.ModePaiement;

public class PaiementRepository {

    public Paiement insert(Connection conn, Paiement paiement) throws SQLException {
        String sql = """
            INSERT INTO paiements (id_facture, reference_unique, date_paiement, montant, mode_paiement)
            VALUES (?, ?, ?, ?, ?)
            """;
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, paiement.getIdFacture());
            ps.setString(2, paiement.getReferenceUnique());
            ps.setTimestamp(3, Timestamp.valueOf(paiement.getDatePaiement()));
            ps.setBigDecimal(4, paiement.getMontant());
            ps.setString(5, paiement.getModePaiement().name());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    paiement.setIdPaiement(keys.getLong(1));
                }
            }
            return paiement;
        }
    }

    public boolean existsByFactureId(Connection conn, Long idFacture) throws SQLException {
        String sql = "SELECT 1 FROM paiements WHERE id_facture = ? LIMIT 1";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, idFacture);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    public boolean existsByReferenceUnique(Connection conn, String referenceUnique) throws SQLException {
        String sql = "SELECT 1 FROM paiements WHERE reference_unique = ? LIMIT 1";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, referenceUnique);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    public List<Paiement> findByFactureId(Connection conn, Long idFacture) throws SQLException {
        String sql = """
            SELECT id_paiement, id_facture, reference_unique, date_paiement, montant, mode_paiement
            FROM paiements
            WHERE id_facture = ?
            ORDER BY date_paiement DESC, id_paiement DESC
            """;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, idFacture);
            List<Paiement> result = new ArrayList<>();
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    result.add(mapPaiement(rs));
                }
            }
            return result;
        }
    }

    public BigDecimal sumPaiementsPeriode(Connection conn, LocalDate dateDebut, LocalDate dateFin) throws SQLException {
        String sql = """
            SELECT COALESCE(SUM(p.montant), 0.00)
            FROM paiements p
            JOIN factures f ON f.id_facture = p.id_facture
            WHERE f.statut <> 'ANNULEE'
              AND DATE(p.date_paiement) BETWEEN ? AND ?
            """;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setDate(1, Date.valueOf(dateDebut));
            ps.setDate(2, Date.valueOf(dateFin));
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getBigDecimal(1) : BigDecimal.ZERO;
            }
        }
    }

    private Paiement mapPaiement(ResultSet rs) throws SQLException {
        Timestamp ts = rs.getTimestamp("date_paiement");
        return Paiement.builder()
                .idPaiement(rs.getLong("id_paiement"))
                .idFacture(rs.getLong("id_facture"))
                .referenceUnique(rs.getString("reference_unique"))
                .datePaiement(ts != null ? ts.toLocalDateTime() : null)
                .montant(rs.getBigDecimal("montant"))
                .modePaiement(ModePaiement.valueOf(rs.getString("mode_paiement")))
                .build();
    }
}