package dz.eventmaster.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import dz.eventmaster.model.Event;
import dz.eventmaster.model.EventStatus;
import dz.eventmaster.util.DBConnection;

public class EventDAO {

    /** Optional search criteria for {@link #findAll}; null fields are ignored. */
    public static class Filter {
        public String search;
        public Integer categoryId;
        public Integer venueId;
        public Integer organizerId;
        public EventStatus status;

        // Getters so the pages can read the current filter
        public String getSearch() { return search; }
        public Integer getCategoryId() { return categoryId; }
        public Integer getVenueId() { return venueId; }
        public Integer getOrganizerId() { return organizerId; }
        public EventStatus getStatus() { return status; }
    }

    private static final String SELECT =
        "SELECT e.id, e.title, e.description, e.image_path, e.category_id, e.venue_id, e.organizer_id, "
      + "e.start_at, e.end_at, e.max_participants, e.price, e.status, "
      + "c.name AS category_name, v.name AS venue_name, v.address AS venue_address, v.city AS venue_city, "
      + "u.full_name AS organizer_name, "
      + "COALESCE((SELECT SUM(r.seats) FROM reservations r "
      + "          WHERE r.event_id = e.id AND r.status IN ('PENDING','CONFIRMED')), 0) AS reserved_seats "
      + "FROM events e "
      + "JOIN categories c ON c.id = e.category_id "
      + "JOIN venues v ON v.id = e.venue_id "
      + "JOIN users u ON u.id = e.organizer_id";

    /** Events matching the filter, most recent start date first. */
    public List<Event> findAll(Filter f) throws SQLException {
        StringBuilder sql = new StringBuilder(SELECT).append(" WHERE 1=1");
        List<Object> params = new ArrayList<>();
        if (f.search != null && !f.search.isBlank()) {
            sql.append(" AND (e.title LIKE ? OR e.description LIKE ?)");
            String like = "%" + f.search.trim() + "%";
            params.add(like);
            params.add(like);
        }
        if (f.categoryId != null) {
            sql.append(" AND e.category_id = ?");
            params.add(f.categoryId);
        }
        if (f.venueId != null) {
            sql.append(" AND e.venue_id = ?");
            params.add(f.venueId);
        }
        if (f.organizerId != null) {
            sql.append(" AND e.organizer_id = ?");
            params.add(f.organizerId);
        }
        if (f.status != null) {
            sql.append(" AND e.status = ?");
            params.add(f.status.name());
        }
        sql.append(" ORDER BY e.start_at DESC, e.id DESC");

        List<Event> events = new ArrayList<>();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    events.add(map(rs));
                }
            }
        }
        return events;
    }

    public Event findById(int id) throws SQLException {
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(SELECT + " WHERE e.id = ?")) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? map(rs) : null;
            }
        }
    }

    /**
     * Events (not cancelled) that occupy the venue at any moment between start and end.
     * @param excludeEventId an event to ignore (the one being edited), or 0
     */
    public List<Event> findVenueConflicts(int venueId, LocalDateTime start, LocalDateTime end, int excludeEventId)
            throws SQLException {
        String sql = SELECT + " WHERE e.venue_id = ? AND e.status <> 'CANCELLED' AND e.id <> ? "
                   + "AND e.start_at < ? AND e.end_at > ? ORDER BY e.start_at";
        List<Event> events = new ArrayList<>();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, venueId);
            ps.setInt(2, excludeEventId);
            ps.setTimestamp(3, Timestamp.valueOf(end));
            ps.setTimestamp(4, Timestamp.valueOf(start));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    events.add(map(rs));
                }
            }
        }
        return events;
    }

    /** Number of events, for one organizer or (null) for everyone. */
    public int count(Integer organizerId) throws SQLException {
        String sql = "SELECT COUNT(*) FROM events" + (organizerId != null ? " WHERE organizer_id = ?" : "");
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            if (organizerId != null) {
                ps.setInt(1, organizerId);
            }
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }

    public void create(Event e) throws SQLException {
        String sql = "INSERT INTO events (title, description, image_path, category_id, venue_id, organizer_id, "
                   + "start_at, end_at, max_participants, price, status) VALUES (?,?,?,?,?,?,?,?,?,?,?)";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            bind(ps, e);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    e.setId(keys.getInt(1));
                }
            }
        }
    }

    public void update(Event e) throws SQLException {
        String sql = "UPDATE events SET title = ?, description = ?, image_path = ?, category_id = ?, venue_id = ?, "
                   + "organizer_id = ?, start_at = ?, end_at = ?, max_participants = ?, price = ?, status = ? "
                   + "WHERE id = ?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            bind(ps, e);
            ps.setInt(12, e.getId());
            ps.executeUpdate();
        }
    }

    /** Throws SQLIntegrityConstraintViolationException when the event has reservations. */
    public void delete(int id) throws SQLException {
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement("DELETE FROM events WHERE id = ?")) {
            ps.setInt(1, id);
            ps.executeUpdate();
        }
    }

    private void bind(PreparedStatement ps, Event e) throws SQLException {
        ps.setString(1, e.getTitle());
        ps.setString(2, e.getDescription());
        ps.setString(3, e.getImagePath());
        ps.setInt(4, e.getCategoryId());
        ps.setInt(5, e.getVenueId());
        ps.setInt(6, e.getOrganizerId());
        ps.setTimestamp(7, Timestamp.valueOf(e.getStartAt()));
        ps.setTimestamp(8, Timestamp.valueOf(e.getEndAt()));
        ps.setInt(9, e.getMaxParticipants());
        ps.setBigDecimal(10, e.getPrice());
        ps.setString(11, e.getStatus().name());
    }

    private Event map(ResultSet rs) throws SQLException {
        Event e = new Event();
        e.setId(rs.getInt("id"));
        e.setTitle(rs.getString("title"));
        e.setDescription(rs.getString("description"));
        e.setImagePath(rs.getString("image_path"));
        e.setCategoryId(rs.getInt("category_id"));
        e.setVenueId(rs.getInt("venue_id"));
        e.setOrganizerId(rs.getInt("organizer_id"));
        e.setStartAt(rs.getTimestamp("start_at").toLocalDateTime());
        e.setEndAt(rs.getTimestamp("end_at").toLocalDateTime());
        e.setMaxParticipants(rs.getInt("max_participants"));
        e.setPrice(rs.getBigDecimal("price"));
        e.setStatus(EventStatus.valueOf(rs.getString("status")));
        e.setCategoryName(rs.getString("category_name"));
        e.setVenueName(rs.getString("venue_name"));
        e.setVenueAddress(rs.getString("venue_address"));
        e.setVenueCity(rs.getString("venue_city"));
        e.setOrganizerName(rs.getString("organizer_name"));
        e.setReservedSeats(rs.getInt("reserved_seats"));
        return e;
    }
}
