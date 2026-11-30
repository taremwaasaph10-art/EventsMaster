package dz.eventmaster.dao;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

import dz.eventmaster.model.Payment;
import dz.eventmaster.model.PaymentMethod;
import dz.eventmaster.model.PaymentStatus;
import dz.eventmaster.util.DBConnection;

/** Read queries for payments. Payments are recorded through ReservationService. */
public class PaymentDAO {

    /** Optional search criteria for {@link #findAll}; null fields are ignored. */
    public static class Filter {
        public String search;        // participant name, email or event title
        public PaymentStatus status;
        public PaymentMethod method;
        public Integer organizerId;  // only payments for this organizer's events
        public Integer userId;       // only this participant's payments

        public String getSearch() { return search; }
        public PaymentStatus getStatus() { return status; }
        public PaymentMethod getMethod() { return method; }
        public Integer getOrganizerId() { return organizerId; }
        public Integer getUserId() { return userId; }
    }

    private static final String FROM =
        " FROM payments p "
      + "JOIN reservations r ON r.id = p.reservation_id "
      + "JOIN users u ON u.id = r.user_id "
      + "JOIN events e ON e.id = r.event_id";

    private static final String SELECT =
        "SELECT p.id, p.reservation_id, p.amount, p.method, p.status, p.paid_at, p.created_at, "
      + "r.seats, u.full_name AS participant_name, u.email AS participant_email, "
      + "e.title AS event_title, e.organizer_id AS event_organizer_id" + FROM;

    /** Payment history matching the filter, newest first. */
    public List<Payment> findAll(Filter f) throws SQLException {
        StringBuilder sql = new StringBuilder(SELECT).append(" WHERE 1=1");
        List<Object> params = new ArrayList<>();
        appendFilter(sql, params, f);
        sql.append(" ORDER BY COALESCE(p.paid_at, p.created_at) DESC, p.id DESC");

        List<Payment> list = new ArrayList<>();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(map(rs));
                }
            }
        }
        return list;
    }

    /** Sum of the amounts with the given status, for one organizer's events or (null) for all. */
    public BigDecimal total(PaymentStatus status, Integer organizerId) throws SQLException {
        String sql = "SELECT COALESCE(SUM(p.amount), 0)" + FROM + " WHERE p.status = ?"
                   + (organizerId != null ? " AND e.organizer_id = ?" : "");
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, status.name());
            if (organizerId != null) {
                ps.setInt(2, organizerId);
            }
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getBigDecimal(1);
            }
        }
    }

    private void appendFilter(StringBuilder sql, List<Object> params, Filter f) {
        if (f.search != null && !f.search.isBlank()) {
            sql.append(" AND (u.full_name LIKE ? OR u.email LIKE ? OR e.title LIKE ?)");
            String like = "%" + f.search.trim() + "%";
            params.add(like);
            params.add(like);
            params.add(like);
        }
        if (f.status != null) {
            sql.append(" AND p.status = ?");
            params.add(f.status.name());
        }
        if (f.method != null) {
            sql.append(" AND p.method = ?");
            params.add(f.method.name());
        }
        if (f.organizerId != null) {
            sql.append(" AND e.organizer_id = ?");
            params.add(f.organizerId);
        }
        if (f.userId != null) {
            sql.append(" AND r.user_id = ?");
            params.add(f.userId);
        }
    }

    private Payment map(ResultSet rs) throws SQLException {
        Payment p = new Payment();
        p.setId(rs.getInt("id"));
        p.setReservationId(rs.getInt("reservation_id"));
        p.setAmount(rs.getBigDecimal("amount"));
        p.setMethod(PaymentMethod.valueOf(rs.getString("method")));
        p.setStatus(PaymentStatus.valueOf(rs.getString("status")));
        Timestamp paidAt = rs.getTimestamp("paid_at");
        p.setPaidAt(paidAt == null ? null : paidAt.toLocalDateTime());
        p.setCreatedAt(rs.getTimestamp("created_at").toLocalDateTime());
        p.setSeats(rs.getInt("seats"));
        p.setParticipantName(rs.getString("participant_name"));
        p.setParticipantEmail(rs.getString("participant_email"));
        p.setEventTitle(rs.getString("event_title"));
        p.setEventOrganizerId(rs.getInt("event_organizer_id"));
        return p;
    }
}
