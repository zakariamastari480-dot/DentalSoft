package ma.dentalPro.dao;

import ma.dentalPro.config.JdbcConnectionFactory;
import ma.dentalPro.model.Cabinet;

import java.io.IOException;
import java.io.InputStream;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;

public class CabinetDAO {

    private static final Properties DB_PROPERTIES = loadProperties();

    private static Properties loadProperties() {
        Properties props = new Properties();
        // كنقلبو على الملف في الكلاس-پات
        try (InputStream input = CabinetDAO.class.getClassLoader().getResourceAsStream("application.properties")) {            if (input == null) {
                // هاد الميساج كيعاونا نعرفو باللي الملف مازال ما وصلش لـ target/classes
                throw new IllegalStateException("خطأ: ما لقيتش ملف application.properties. تأكدي أن src/main/resources معلّم كـ Resources Root وديري Rebuild.");
            }
            props.load(input);
        } catch (IOException e) {
            throw new IllegalStateException("وقع خطأ أثناء قراءة application.properties", e);
        }
        return props;
    }

    private Connection getConnection() throws SQLException {
        return JdbcConnectionFactory.createConnection(DB_PROPERTIES);
    }

    public boolean ajouter(Cabinet cabinet) {
        String sql = "INSERT INTO cabinet (nom, adresse) VALUES (?, ?)";
        try (Connection conn = getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            stmt.setString(1, cabinet.getNom());
            stmt.setString(2, cabinet.getAdresse());

            int rows = stmt.executeUpdate();
            if (rows > 0) {
                try (ResultSet keys = stmt.getGeneratedKeys()) {
                    if (keys.next()) {
                        cabinet.setIdCabinet(keys.getLong(1));
                    }
                }
                return true;
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    public List<Cabinet> listerTous() {
        List<Cabinet> liste = new ArrayList<>();
        String sql = "SELECT id_cabinet, nom, adresse FROM cabinet ORDER BY id_cabinet DESC";

        try (Connection conn = getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {

            while (rs.next()) {
                Cabinet c = new Cabinet(
                        rs.getLong("id_cabinet"),
                        rs.getString("nom"),
                        rs.getString("adresse")
                );
                liste.add(c);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return liste;
    }

    public boolean modifier(Cabinet cabinet) {
        String sql = "UPDATE cabinet SET nom = ?, adresse = ? WHERE id_cabinet = ?";
        try (Connection conn = getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, cabinet.getNom());
            stmt.setString(2, cabinet.getAdresse());
            stmt.setLong(3, cabinet.getIdCabinet());

            return stmt.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    public boolean supprimer(Long idCabinet) {
        String sql = "DELETE FROM cabinet WHERE id_cabinet = ?";
        try (Connection conn = getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setLong(1, idCabinet);
            return stmt.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }
}