package dz.eventmaster.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import dz.eventmaster.util.DBConnection;

/** Participant list with booking totals (Module 8). */
public class ParticipantDAO {

    /**
     * Participants by name, each with: id, fullName, email, phone, active, reservations,
     * tickets, spent, lastBooking.
     *
     * @param search      text looked up in name, email and phone, or null/blank
     * @param organizerId null for every participant; otherwise only people who booked this
     *                    organizer's events, counting only those bookings
     */
    public List<Map<String, Object>> findAll(String search, Integer organizerId) throws SQLException {
        String scope = organizerId != null ? " AND e.organizer_id = ?" : "";
        StringBuilder sql = new StringBuilder(
            "SELECT u.id, u.full_name, u.email, u.phone, u.status, "
          + "(SELECT COUNT(*) FROM reservations r JOIN events e ON e.id = r.event_id "
          + "  WHERE r.user_id = u.id" + scope + ") AS reservations, "
          + "(SELECT COUNT(*) FROM tickets t JOIN reservations r ON r.id = t.reservation_id "
          + "  JOIN events e ON e.id = r.event_id "
          + "  WHERE r.user_id = u.id AND t.status <> 'CANCELLED'" + scope + ") AS tickets, "
          + "(SELECT COALESCE(SUM(p.amount), 0) FROM payments p JOIN reservations r ON r.id = p.reservation_id "
          + "  JOIN events e ON e.id = r.event_id "
          + "  WHERE r.user_id = u.id AND p.status = 'PAID'" + scope + ") AS spent, "
          + "(SELECT MAX(r.created_at) FROM reservations r JOIN events e ON e.id = r.event_id "
          + "  WHERE r.user_id = u.id" + scope + ") AS last_booking "
          + "FROM users u WHERE u.role = 'PARTICIPANT'");
        List<Object> params = new ArrayList<>();
        if (organizerId != null) {
            for (int i = 0; i < 4; i++) {
                params.add(organizerId);
            }
            sql.append(" AND EXISTS (SELECT 1 FROM reservations r JOIN events e ON e.id = r.event_id "
                     + "WHERE r.user_id = u.id AND e.organizer_id = ?)");
            params.add(organizerId);
        }
        if (search != null && !search.isBlank()) {
            sql.append(" AND (u.full_name LIKE ? OR u.email LIKE ? OR u.phone LIKE ?)");
            String like = "%" + search.trim() + "%";
            params.add(like);
            params.add(like);
            params.add(like);
        }
        sql.append(" ORDER BY u.full_name, u.id");

        DateTimeFormatter date = DateTimeFormatter.ofPattern("dd/MM/yyyy");
        List<Map<String, Object>> rows = new ArrayList<>();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Map<String, Object> row = new LinkedHashMap<>();
                    row.put("id", rs.getInt("id"));
                    row.put("fullName", rs.getString("full_name"));
                    row.put("email", rs.getString("email"));
                    row.put("phone", rs.getString("phone"));
                    row.put("active", "ACTIVE".equals(rs.getString("status")));
                    row.put("reservations", rs.getInt("reservations"));
                    row.put("tickets", rs.getInt("tickets"));
                    row.put("spent", rs.getBigDecimal("spent"));
                    Timestamp last = rs.getTimestamp("last_booking");
                    row.put("lastBooking", last == null ? null : last.toLocalDateTime().format(date));
                    rows.add(row);
                }
            }
        }
        return rows;
    }
}
