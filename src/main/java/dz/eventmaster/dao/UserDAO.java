package dz.eventmaster.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

import dz.eventmaster.model.Role;
import dz.eventmaster.model.User;
import dz.eventmaster.util.DBConnection;

public class UserDAO {

    private static final String COLUMNS =
        "id, full_name, email, password, phone, role, status, created_at";

    public User findById(int id) throws SQLException {
        return findOne("SELECT " + COLUMNS + " FROM users WHERE id = ?", id);
    }

    public User findByEmail(String email) throws SQLException {
        return findOne("SELECT " + COLUMNS + " FROM users WHERE email = ?", email);
    }

    /** The active account holding this mobile-app token, or null. */
    public User findByToken(String token) throws SQLException {
        if (token == null || token.isBlank()) {
            return null;
        }
        return findOne("SELECT " + COLUMNS + " FROM users WHERE api_token = ? AND status = 'ACTIVE'", token);
    }

    /** Stores the mobile-app token of a user (null signs the app out). */
    public void setToken(int id, String token) throws SQLException {
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement("UPDATE users SET api_token = ? WHERE id = ?")) {
            ps.setString(1, token);
            ps.setInt(2, id);
            ps.executeUpdate();
        }
    }

    /**
     * Lists users, newest first.
     * @param role   only this role, or null for every role
     * @param search text looked up in name, email and phone, or null/blank for no search
     */
    public List<User> findAll(Role role, String search) throws SQLException {
        StringBuilder sql = new StringBuilder("SELECT " + COLUMNS + " FROM users WHERE 1=1");
        List<Object> params = new ArrayList<>();
        if (role != null) {
            sql.append(" AND role = ?");
            params.add(role.name());
        }
        if (search != null && !search.isBlank()) {
            sql.append(" AND (full_name LIKE ? OR email LIKE ? OR phone LIKE ?)");
            String like = "%" + search.trim() + "%";
            params.add(like);
            params.add(like);
            params.add(like);
        }
        sql.append(" ORDER BY created_at DESC, id DESC");

        List<User> users = new ArrayList<>();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    users.add(map(rs));
                }
            }
        }
        return users;
    }

    /** True when another account (other than excludeId) already uses this email. */
    public boolean emailTaken(String email, int excludeId) throws SQLException {
        String sql = "SELECT 1 FROM users WHERE email = ? AND id <> ?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, email);
            ps.setInt(2, excludeId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    public int count(Role role) throws SQLException {
        String sql = "SELECT COUNT(*) FROM users WHERE role = ?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, role.name());
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }

    /** Inserts the user and sets its generated id. */
    public void create(User u) throws SQLException {
        String sql = "INSERT INTO users (full_name, email, password, phone, role, status) VALUES (?,?,?,?,?,?)";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, u.getFullName());
            ps.setString(2, u.getEmail());
            ps.setString(3, u.getPassword());
            ps.setString(4, u.getPhone());
            ps.setString(5, u.getRole().name());
            ps.setString(6, u.isActive() ? "ACTIVE" : "DISABLED");
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    u.setId(keys.getInt(1));
                }
            }
        }
    }

    /** Updates name, email, phone, role and status. The password is left untouched. */
    public void update(User u) throws SQLException {
        String sql = "UPDATE users SET full_name = ?, email = ?, phone = ?, role = ?, status = ? WHERE id = ?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, u.getFullName());
            ps.setString(2, u.getEmail());
            ps.setString(3, u.getPhone());
            ps.setString(4, u.getRole().name());
            ps.setString(5, u.isActive() ? "ACTIVE" : "DISABLED");
            ps.setInt(6, u.getId());
            ps.executeUpdate();
        }
    }

    public void updatePassword(int id, String password) throws SQLException {
        // Changing the password also signs the account out of the mobile app.
        String sql = "UPDATE users SET password = ?, api_token = NULL WHERE id = ?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, password);
            ps.setInt(2, id);
            ps.executeUpdate();
        }
    }

    public void setActive(int id, boolean active) throws SQLException {
        String sql = active
            ? "UPDATE users SET status = 'ACTIVE' WHERE id = ?"
            : "UPDATE users SET status = 'DISABLED', api_token = NULL WHERE id = ?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, id);
            ps.executeUpdate();
        }
    }

    /**
     * Deletes the user. Throws SQLIntegrityConstraintViolationException when the
     * account still owns events or reservations.
     */
    public void delete(int id) throws SQLException {
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement("DELETE FROM users WHERE id = ?")) {
            ps.setInt(1, id);
            ps.executeUpdate();
        }
    }

    private User findOne(String sql, Object param) throws SQLException {
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setObject(1, param);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? map(rs) : null;
            }
        }
    }

    private User map(ResultSet rs) throws SQLException {
        User u = new User();
        u.setId(rs.getInt("id"));
        u.setFullName(rs.getString("full_name"));
        u.setEmail(rs.getString("email"));
        u.setPassword(rs.getString("password"));
        u.setPhone(rs.getString("phone"));
        u.setRole(Role.valueOf(rs.getString("role")));
        u.setActive("ACTIVE".equals(rs.getString("status")));
        u.setCreatedAt(rs.getTimestamp("created_at"));
        return u;
    }
}
