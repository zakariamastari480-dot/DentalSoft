package ma.dentalPro.service.cabinet;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import ma.dentalPro.domain.enums.RoleType;
import ma.dentalPro.repository.jdbc.JdbcUtil;
import ma.dentalPro.service.security.authentication.api.AuthService;
import ma.dentalPro.service.shared.exception.ServiceException;

/** BF-07 : paramètres du cabinet unique, réservés à l'administrateur. */
public class CabinetService {

    public record Cabinet(String nom, String adresse, String telephone, String email, String ice) { }

    private final Connection connection;
    private final AuthService authService;

    public CabinetService(Connection connection, AuthService authService) {
        this.connection = connection;
        this.authService = authService;
    }

    public Cabinet get() {
        requireAdmin();
        PreparedStatement statement = null;
        ResultSet rs = null;
        try {
            statement = JdbcUtil.prepareStatement(connection,
                    "SELECT nom, adresse, telephone, email, ice FROM cabinets ORDER BY id_cabinet LIMIT 1",
                    false);
            rs = statement.executeQuery();
            return rs.next()
                    ? new Cabinet(rs.getString(1), rs.getString(2), rs.getString(3),
                    rs.getString(4), rs.getString(5))
                    : new Cabinet("", "", "", "", "");
        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException("Erreur pendant la lecture du cabinet", e);
        } finally {
            JdbcUtil.closeResource(rs);
            JdbcUtil.closeResource(statement);
        }
    }

    public void save(Cabinet cabinet) {
        requireAdmin();
        var nom = clean(cabinet.nom());
        var adresse = clean(cabinet.adresse());
        var telephone = clean(cabinet.telephone());
        var email = clean(cabinet.email());
        var ice = clean(cabinet.ice());
        if (nom == null) throw new ServiceException("Le nom du cabinet est obligatoire");
        limiter("Nom", nom, 150);
        limiter("Adresse", adresse, 255);
        limiter("Téléphone", telephone, 30);
        limiter("Email", email, 190);
        limiter("ICE", ice, 50);
        if (email != null && !email.matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")) {
            throw new ServiceException("Adresse email invalide");
        }
        // un seul cabinet en version 1.0 : on modifie l'existant, on ne le crée que s'il manque
        if (executer("UPDATE cabinets SET nom = ?, adresse = ?, telephone = ?, email = ?, ice = ? "
                + "ORDER BY id_cabinet LIMIT 1", nom, adresse, telephone, email, ice) == 0) {
            executer("INSERT INTO cabinets (nom, adresse, telephone, email, ice) VALUES (?, ?, ?, ?, ?)",
                    nom, adresse, telephone, email, ice);
        }
    }

    private int executer(String sql, Object... values) {
        PreparedStatement statement = null;
        try {
            statement = JdbcUtil.prepareStatement(connection, sql, false, values);
            return statement.executeUpdate();
        } catch (SQLException e) {
            throw JdbcUtil.dataAccessException("Erreur pendant l'enregistrement du cabinet", e);
        } finally {
            JdbcUtil.closeResource(statement);
        }
    }

    private void requireAdmin() {
        var principal = authService.getCurrentPrincipal();
        if (principal == null || principal.role() != RoleType.ADMIN) {
            throw new ServiceException("Action réservée à l'administrateur");
        }
    }

    private void limiter(String champ, String valeur, int max) {
        if (valeur != null && valeur.length() > max) {
            throw new ServiceException(champ + " : " + max + " caractères maximum");
        }
    }

    private String clean(String valeur) {
        return valeur == null || valeur.isBlank() ? null : valeur.trim();
    }
}