package dz.eventmaster.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import dz.eventmaster.model.Reservation;
import dz.eventmaster.model.ReservationStatus;
import dz.eventmaster.util.DBConnection;

/** Read queries for reservations. Changes go through ReservationService, which enforces the booking rules. */
public class ReservationDAO {

    /** Optional search criteria for {@link #findAll}; null fields are ignored. */
    public static class Filter {
        public String search;        // participant name, email or event title
        public Integer eventId;
        public Integer userId;       // the participant
        public Integer organizerId;  // only reservations for this organizer's events
        public ReservationStatus status;

        public String getSearch() { return search; }
        public Integer getEventId() { return eventId; }
        public Integer getUserId() { return userId; }
        public Integer getOrganizerId() { return organizerId; }
        public ReservationStatus getStatus() { return status; }
    }

    private static final String SELECT =
        "SELECT r.id, r.user_id, r.event_id, r.seats, r.total_amount, r.status, r.created_at, "
      + "u.full_name AS participant_name, u.email AS participant_email, u.phone AS participant_phone, "
      + "e.title AS event_title, e.start_at AS event_start_at, e.organizer_id AS event_organizer_id, "
      + "EXISTS (SELECT 1 FROM payments p WHERE p.reservation_id = r.id AND p.status = 'PAID') AS paid, "
      + "(SELECT COUNT(*) FROM tickets t WHERE t.reservation_id = r.id AND t.status <> 'CANCELLED') AS ticket_count "
      + "FROM reservations r "
      + "JOIN users u ON u.id = r.user_id "
      + "JOIN events e ON e.id = r.event_id";

    /** Reservations matching the filter, newest first. */
    public List<Reservation> findAll(Filter f) throws SQLException {
        StringBuilder sql = new StringBuilder(SELECT).append(" WHERE 1=1");
        List<Object> params = new ArrayList<>();
        appendFilter(sql, params, f);
        sql.append(" ORDER BY r.created_at DESC, r.id DESC");

        List<Reservation> list = new ArrayList<>();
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

    public Reservation findById(int id) throws SQLException {
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(SELECT + " WHERE r.id = ?")) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? map(rs) : null;
            }
        }
    }

    /**
     * Number of reservations per status (every status present, 0 when none),
     * for one organizer's events or (null) for all events.
     */
    public Map<ReservationStatus, Integer> countByStatus(Integer organizerId) throws SQLException {
        Map<ReservationStatus, Integer> counts = new EnumMap<>(ReservationStatus.class);
        for (ReservationStatus s : ReservationStatus.values()) {
            counts.put(s, 0);
        }
        String sql = "SELECT r.status, COUNT(*) FROM reservations r JOIN events e ON e.id = r.event_id"
                   + (organizerId != null ? " WHERE e.organizer_id = ?" : "") + " GROUP BY r.status";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            if (organizerId != null) {
                ps.setInt(1, organizerId);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    counts.put(ReservationStatus.valueOf(rs.getString(1)), rs.getInt(2));
                }
            }
        }
        return counts;
    }

    private void appendFilter(StringBuilder sql, List<Object> params, Filter f) {
        if (f.search != null && !f.search.isBlank()) {
            sql.append(" AND (u.full_name LIKE ? OR u.email LIKE ? OR e.title LIKE ?)");
            String like = "%" + f.search.trim() + "%";
            params.add(like);
            params.add(like);
            params.add(like);
        }
        if (f.eventId != null) {
            sql.append(" AND r.event_id = ?");
            params.add(f.eventId);
        }
        if (f.userId != null) {
            sql.append(" AND r.user_id = ?");
            params.add(f.userId);
        }
        if (f.organizerId != null) {
            sql.append(" AND e.organizer_id = ?");
            params.add(f.organizerId);
        }
        if (f.status != null) {
            sql.append(" AND r.status = ?");
            params.add(f.status.name());
        }
    }

    private Reservation map(ResultSet rs) throws SQLException {
        Reservation r = new Reservation();
        r.setId(rs.getInt("id"));
        r.setUserId(rs.getInt("user_id"));
        r.setEventId(rs.getInt("event_id"));
        r.setSeats(rs.getInt("seats"));
        r.setTotalAmount(rs.getBigDecimal("total_amount"));
        r.setStatus(ReservationStatus.valueOf(rs.getString("status")));
        r.setCreatedAt(rs.getTimestamp("created_at").toLocalDateTime());
        r.setParticipantName(rs.getString("participant_name"));
        r.setParticipantEmail(rs.getString("participant_email"));
        r.setParticipantPhone(rs.getString("participant_phone"));
        r.setEventTitle(rs.getString("event_title"));
        r.setEventStartAt(rs.getTimestamp("event_start_at").toLocalDateTime());
        r.setEventOrganizerId(rs.getInt("event_organizer_id"));
        r.setPaid(rs.getBoolean("paid"));
        r.setTicketCount(rs.getInt("ticket_count"));
        return r;
    }
}
