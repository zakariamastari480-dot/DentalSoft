package ma.dentalPro.repository.jdbc.security;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import ma.dentalPro.domain.enums.RoleType;
import ma.dentalPro.repository.api.security.UserManagerDao;
import ma.dentalPro.service.api.security.UserManagerService.ManagedUserSummary;

public class UserManagerDaoImpl implements UserManagerDao {

    private final Connection connection;

    public UserManagerDaoImpl(Connection connection) {
        this.connection = Objects.requireNonNull(connection, "connection est obligatoire");
        ensureUserManagementColumns();
    }

    private void ensureUserManagementColumns() {
        ensureColumn("utilisateurs", "id_cabinet", "BIGINT NULL DEFAULT 1");
        ensureColumn("utilisateurs", "actif", "BOOLEAN NOT NULL DEFAULT TRUE");
    }

    private void ensureColumn(String table, String column, String definition) {
        try {
            var meta = connection.getMetaData();
            try (ResultSet rs = meta.getColumns(connection.getCatalog(), null, table, column)) {
                if (rs.next()) {
                    return;
                }
            }
            try (Statement st = connection.createStatement()) {
                st.executeUpdate("ALTER TABLE dentalproauthdb." + table + " ADD COLUMN " + column + " " + definition);
            }
        } catch (SQLException ignored) {
            // Tolérance si déjà présent ou géré par schema.sql
        }
    }

    @Override
    public List<ManagedUserSummary> findAll() {
        String sql = """
                SELECT u.id_utilisateur, u.id_cabinet, u.nom, u.prenom, u.email, u.login, u.actif, r.type
                FROM dentalproauthdb.utilisateurs u
                LEFT JOIN dentalproauthdb.utilisateur_roles ur ON ur.id_utilisateur = u.id_utilisateur
                LEFT JOIN dentalproauthdb.roles r ON r.id_role = ur.id_role
                ORDER BY u.id_utilisateur ASC, r.id_role ASC
                """;

        Map<Long, UserRowBuilder> rows = new LinkedHashMap<>();

        try (PreparedStatement ps = connection.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                long id = rs.getLong("id_utilisateur");
                UserRowBuilder builder = rows.computeIfAbsent(id, k -> {
                    try {
                        Long idCabinet = rs.getObject("id_cabinet") != null ? rs.getLong("id_cabinet") : null;
                        return new UserRowBuilder(
                                id,
                                idCabinet,
                                rs.getString("nom"),
                                rs.getString("prenom"),
                                rs.getString("email"),
                                rs.getString("login"),
                                rs.getBoolean("actif")
                        );
                    } catch (SQLException e) {
                        throw new IllegalStateException("Erreur lecture utilisateur", e);
                    }
                });

                String roleStr = rs.getString("type");
                if (roleStr != null && !roleStr.isBlank()) {
                    RoleType role = RoleType.valueOf(roleStr.trim());
                    if (!builder.roles.contains(role)) {
                        builder.roles.add(role);
                    }
                }
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Erreur lors du chargement des comptes utilisateurs", e);
        }

        return rows.values().stream().map(UserRowBuilder::build).toList();
    }

    @Override
    public Optional<ManagedUserSummary> findById(Long userId) {
        return findAll().stream().filter(u -> Objects.equals(u.id(), userId)).findFirst();
    }

    @Override
    public boolean existsByLogin(String login) {
        String sql = "SELECT 1 FROM dentalproauthdb.utilisateurs WHERE login = ? LIMIT 1";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, login);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Erreur vérification login", e);
        }
    }

    @Override
    public boolean existsByEmail(String email) {
        String sql = "SELECT 1 FROM dentalproauthdb.utilisateurs WHERE email = ? LIMIT 1";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, email);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Erreur vérification email", e);
        }
    }

    @Override
    public Long insertUser(
            Long idCabinet,
            String nom,
            String prenom,
            String email,
            String login,
            String passwordHash,
            boolean actif
    ) {
        String sql = """
                INSERT INTO dentalproauthdb.utilisateurs
                (id_cabinet, nom, prenom, email, login, mot_de_passe, actif)
                VALUES (?, ?, ?, ?, ?, ?, ?)
                """;
        try (PreparedStatement ps = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            if (idCabinet != null) {
                ps.setLong(1, idCabinet);
            } else {
                ps.setNull(1, Types.BIGINT);
            }
            ps.setString(2, nom);
            ps.setString(3, prenom);
            ps.setString(4, email);
            ps.setString(5, login);
            ps.setString(6, passwordHash);
            ps.setBoolean(7, actif);
            ps.executeUpdate();

            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getLong(1);
                }
            }
            throw new IllegalStateException("Aucun ID généré pour le nouvel utilisateur");
        } catch (SQLException e) {
            throw new IllegalStateException("Erreur création utilisateur", e);
        }
    }

    @Override
    public void updateUser(
            Long userId,
            Long idCabinet,
            String nom,
            String prenom,
            String email,
            boolean actif
    ) {
        String sql = """
                UPDATE dentalproauthdb.utilisateurs
                SET id_cabinet = ?, nom = ?, prenom = ?, email = ?, actif = ?
                WHERE id_utilisateur = ?
                """;
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            if (idCabinet != null) {
                ps.setLong(1, idCabinet);
            } else {
                ps.setNull(1, Types.BIGINT);
            }
            ps.setString(2, nom);
            ps.setString(3, prenom);
            ps.setString(4, email);
            ps.setBoolean(5, actif);
            ps.setLong(6, userId);
            int updated = ps.executeUpdate();
            if (updated == 0) {
                throw new IllegalArgumentException("Utilisateur introuvable : " + userId);
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Erreur mise à jour utilisateur", e);
        }
    }

    @Override
    public void updateActif(Long userId, boolean actif) {
        String sql = "UPDATE dentalproauthdb.utilisateurs SET actif = ? WHERE id_utilisateur = ?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setBoolean(1, actif);
            ps.setLong(2, userId);
            int updated = ps.executeUpdate();
            if (updated == 0) {
                throw new IllegalArgumentException("Utilisateur introuvable : " + userId);
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Erreur changement état compte", e);
        }
    }

    @Override
    public void replaceUserRoles(Long userId, List<RoleType> roles) {
        String deleteSql = "DELETE FROM dentalproauthdb.utilisateur_roles WHERE id_utilisateur = ?";
        String insertSql = """
                INSERT INTO dentalproauthdb.utilisateur_roles (id_utilisateur, id_role)
                SELECT ?, r.id_role FROM dentalproauthdb.roles r WHERE r.type = ?
                """;
        try {
            try (PreparedStatement delPs = connection.prepareStatement(deleteSql)) {
                delPs.setLong(1, userId);
                delPs.executeUpdate();
            }
            if (roles != null && !roles.isEmpty()) {
                try (PreparedStatement insPs = connection.prepareStatement(insertSql)) {
                    for (RoleType role : roles.stream().distinct().toList()) {
                        insPs.setLong(1, userId);
                        insPs.setString(2, role.name());
                        insPs.addBatch();
                    }
                    insPs.executeBatch();
                }
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Erreur attribution des rôles", e);
        }
    }

    @Override
    public long countActiveAdminsExcluding(Long excludedUserId) {
        String sql = """
                SELECT COUNT(DISTINCT u.id_utilisateur)
                FROM dentalproauthdb.utilisateurs u
                JOIN dentalproauthdb.utilisateur_roles ur ON ur.id_utilisateur = u.id_utilisateur
                JOIN dentalproauthdb.roles r ON r.id_role = ur.id_role
                WHERE u.actif = TRUE
                  AND r.type = 'ADMIN'
                  AND (? IS NULL OR u.id_utilisateur <> ?)
                """;
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            if (excludedUserId != null) {
                ps.setLong(1, excludedUserId);
                ps.setLong(2, excludedUserId);
            } else {
                ps.setNull(1, Types.BIGINT);
                ps.setNull(2, Types.BIGINT);
            }
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getLong(1) : 0L;
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Erreur comptage administrateurs actifs", e);
        }
    }

    private static final class UserRowBuilder {
        final Long id;
        final Long idCabinet;
        final String nom;
        final String prenom;
        final String email;
        final String login;
        final boolean actif;
        final List<RoleType> roles = new ArrayList<>();

        UserRowBuilder(
                Long id,
                Long idCabinet,
                String nom,
                String prenom,
                String email,
                String login,
                boolean actif
        ) {
            this.id = id;
            this.idCabinet = idCabinet;
            this.nom = nom;
            this.prenom = prenom;
            this.email = email;
            this.login = login;
            this.actif = actif;
        }

        ManagedUserSummary build() {
            return new ManagedUserSummary(id, idCabinet, nom, prenom, email, login, actif, List.copyOf(roles));
        }
    }
}