package dz.eventmaster.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import dz.eventmaster.model.Notification;
import dz.eventmaster.model.Role;
import dz.eventmaster.util.DBConnection;

public class NotificationDAO {

    private static final String SELECT =
        "SELECT n.id, n.user_id, n.title, n.message, n.is_read, n.created_at, "
      + "u.full_name AS recipient_name, u.role AS recipient_role "
      + "FROM notifications n JOIN users u ON u.id = n.user_id";

    /** One user's notifications, newest first. */
    public List<Notification> findForUser(int userId) throws SQLException {
        return query(SELECT + " WHERE n.user_id = ? ORDER BY n.created_at DESC, n.id DESC", userId);
    }

    /** The most recent notifications sent to anyone (administrator overview). */
    public List<Notification> findRecent(int limit) throws SQLException {
        return query(SELECT + " ORDER BY n.created_at DESC, n.id DESC LIMIT ?", limit);
    }

    public int countUnread(int userId) throws SQLException {
        String sql = "SELECT COUNT(*) FROM notifications WHERE user_id = ? AND is_read = FALSE";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }

    /** Marks one of the user's own notifications as read. */
    public void markRead(int id, int userId) throws SQLException {
        update("UPDATE notifications SET is_read = TRUE WHERE id = ? AND user_id = ?", id, userId);
    }

    public void markAllRead(int userId) throws SQLException {
        update("UPDATE notifications SET is_read = TRUE WHERE user_id = ? AND is_read = FALSE", userId);
    }

    /** Deletes one of the user's own notifications. */
    public void delete(int id, int userId) throws SQLException {
        update("DELETE FROM notifications WHERE id = ? AND user_id = ?", id, userId);
    }

    /** Deletes any notification (administrators only). */
    public void deleteAny(int id) throws SQLException {
        update("DELETE FROM notifications WHERE id = ?", id);
    }

    /** Sends the same notification to every listed user. Returns how many were sent. */
    public int send(List<Integer> userIds, String title, String message) throws SQLException {
        if (userIds.isEmpty()) {
            return 0;
        }
        String sql = "INSERT INTO notifications (user_id, title, message) VALUES (?, ?, ?)";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            con.setAutoCommit(false);
            for (int userId : userIds) {
                ps.setInt(1, userId);
                ps.setString(2, title);
                ps.setString(3, message);
                ps.addBatch();
            }
            ps.executeBatch();
            con.commit();
        }
        return userIds.size();
    }

    // ----- Audiences -----

    /** Ids of the active accounts with this role, or of every active account when role is null. */
    public List<Integer> activeUserIds(Role role) throws SQLException {
        String sql = "SELECT id FROM users WHERE status = 'ACTIVE'" + (role != null ? " AND role = ?" : "");
        return role != null ? ids(sql, role.name()) : ids(sql);
    }

    /** Ids of the participants holding a pending or confirmed reservation for the event. */
    public List<Integer> eventParticipantIds(int eventId) throws SQLException {
        return ids("SELECT DISTINCT user_id FROM reservations WHERE event_id = ? AND status IN ('PENDING','CONFIRMED')",
            eventId);
    }

    // ----- Helpers -----

    private List<Integer> ids(String sql, Object... params) throws SQLException {
        List<Integer> ids = new ArrayList<>();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) {
                ps.setObject(i + 1, params[i]);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    ids.add(rs.getInt(1));
                }
            }
        }
        return ids;
    }

    private void update(String sql, int... params) throws SQLException {
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) {
                ps.setInt(i + 1, params[i]);
            }
            ps.executeUpdate();
        }
    }

    private List<Notification> query(String sql, int param) throws SQLException {
        List<Notification> list = new ArrayList<>();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, param);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Notification n = new Notification();
                    n.setId(rs.getInt("id"));
                    n.setUserId(rs.getInt("user_id"));
                    n.setTitle(rs.getString("title"));
                    n.setMessage(rs.getString("message"));
                    n.setRead(rs.getBoolean("is_read"));
                    n.setCreatedAt(rs.getTimestamp("created_at").toLocalDateTime());
                    n.setRecipientName(rs.getString("recipient_name"));
                    n.setRecipientRole(Role.valueOf(rs.getString("recipient_role")));
                    list.add(n);
                }
            }
        }
        return list;
    }
}
