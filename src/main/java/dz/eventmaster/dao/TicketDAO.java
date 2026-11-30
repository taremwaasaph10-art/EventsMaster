package dz.eventmaster.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

import dz.eventmaster.model.EventStatus;
import dz.eventmaster.model.ReservationStatus;
import dz.eventmaster.model.Ticket;
import dz.eventmaster.model.TicketStatus;
import dz.eventmaster.util.DBConnection;

/** Read queries for tickets. Tickets are issued by ReservationService and used through TicketService. */
public class TicketDAO {

    /** Optional search criteria for {@link #findAll}; null fields are ignored. */
    public static class Filter {
        public String search;        // ticket code, participant name or email
        public Integer eventId;
        public Integer reservationId;
        public TicketStatus status;
        public Integer organizerId;  // only tickets for this organizer's events
        public Integer userId;       // only this participant's tickets

        public String getSearch() { return search; }
        public Integer getEventId() { return eventId; }
        public Integer getReservationId() { return reservationId; }
        public TicketStatus getStatus() { return status; }
        public Integer getOrganizerId() { return organizerId; }
        public Integer getUserId() { return userId; }
    }

    private static final String SELECT =
        "SELECT t.id, t.reservation_id, t.ticket_code, t.status, t.issued_at, t.used_at, "
      + "r.status AS reservation_status, r.seats, "
      + "(SELECT COUNT(*) FROM tickets t2 WHERE t2.reservation_id = t.reservation_id AND t2.id <= t.id) AS seat_number, "
      + "u.full_name AS participant_name, u.email AS participant_email, u.phone AS participant_phone, "
      + "e.id AS event_id, e.title AS event_title, e.start_at AS event_start_at, e.end_at AS event_end_at, "
      + "e.status AS event_status, e.organizer_id AS event_organizer_id, "
      + "v.name AS venue_name, v.address AS venue_address, v.city AS venue_city "
      + "FROM tickets t "
      + "JOIN reservations r ON r.id = t.reservation_id "
      + "JOIN users u ON u.id = r.user_id "
      + "JOIN events e ON e.id = r.event_id "
      + "JOIN venues v ON v.id = e.venue_id";

    /** Tickets matching the filter, newest first. */
    public List<Ticket> findAll(Filter f) throws SQLException {
        StringBuilder sql = new StringBuilder(SELECT).append(" WHERE 1=1");
        List<Object> params = new ArrayList<>();
        if (f.search != null && !f.search.isBlank()) {
            sql.append(" AND (t.ticket_code LIKE ? OR u.full_name LIKE ? OR u.email LIKE ?)");
            String like = "%" + f.search.trim() + "%";
            params.add(like);
            params.add(like);
            params.add(like);
        }
        if (f.eventId != null) {
            sql.append(" AND e.id = ?");
            params.add(f.eventId);
        }
        if (f.reservationId != null) {
            sql.append(" AND t.reservation_id = ?");
            params.add(f.reservationId);
        }
        if (f.status != null) {
            sql.append(" AND t.status = ?");
            params.add(f.status.name());
        }
        if (f.organizerId != null) {
            sql.append(" AND e.organizer_id = ?");
            params.add(f.organizerId);
        }
        if (f.userId != null) {
            sql.append(" AND r.user_id = ?");
            params.add(f.userId);
        }
        sql.append(" ORDER BY t.issued_at DESC, t.id DESC");

        List<Ticket> list = new ArrayList<>();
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

    public Ticket findById(int id) throws SQLException {
        return findOne(SELECT + " WHERE t.id = ?", id);
    }

    /** Looks a ticket up by its unique code (case-insensitive, surrounding spaces ignored). */
    public Ticket findByCode(String code) throws SQLException {
        if (code == null || code.isBlank()) {
            return null;
        }
        return findOne(SELECT + " WHERE t.ticket_code = ?", code.trim().toUpperCase());
    }

    private Ticket findOne(String sql, Object param) throws SQLException {
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setObject(1, param);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? map(rs) : null;
            }
        }
    }

    private Ticket map(ResultSet rs) throws SQLException {
        Ticket t = new Ticket();
        t.setId(rs.getInt("id"));
        t.setReservationId(rs.getInt("reservation_id"));
        t.setCode(rs.getString("ticket_code"));
        t.setStatus(TicketStatus.valueOf(rs.getString("status")));
        t.setIssuedAt(rs.getTimestamp("issued_at").toLocalDateTime());
        Timestamp usedAt = rs.getTimestamp("used_at");
        t.setUsedAt(usedAt == null ? null : usedAt.toLocalDateTime());
        t.setReservationStatus(ReservationStatus.valueOf(rs.getString("reservation_status")));
        t.setSeats(rs.getInt("seats"));
        t.setSeatNumber(rs.getInt("seat_number"));
        t.setParticipantName(rs.getString("participant_name"));
        t.setParticipantEmail(rs.getString("participant_email"));
        t.setParticipantPhone(rs.getString("participant_phone"));
        t.setEventId(rs.getInt("event_id"));
        t.setEventTitle(rs.getString("event_title"));
        t.setEventStartAt(rs.getTimestamp("event_start_at").toLocalDateTime());
        t.setEventEndAt(rs.getTimestamp("event_end_at").toLocalDateTime());
        t.setEventStatus(EventStatus.valueOf(rs.getString("event_status")));
        t.setEventOrganizerId(rs.getInt("event_organizer_id"));
        t.setVenueName(rs.getString("venue_name"));
        t.setVenueAddress(rs.getString("venue_address"));
        t.setVenueCity(rs.getString("venue_city"));
        return t;
    }
}
