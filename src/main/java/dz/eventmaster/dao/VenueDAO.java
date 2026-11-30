package dz.eventmaster.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

import dz.eventmaster.model.Venue;
import dz.eventmaster.util.DBConnection;

public class VenueDAO {

    /** All venues by name, each with its total and upcoming event counts. */
    public List<Venue> findAll() throws SQLException {
        String sql = "SELECT v.id, v.name, v.address, v.city, v.capacity, "
                   + "COUNT(e.id) AS event_count, "
                   + "COALESCE(SUM(e.end_at >= NOW() AND e.status <> 'CANCELLED'), 0) AS upcoming_count "
                   + "FROM venues v LEFT JOIN events e ON e.venue_id = v.id "
                   + "GROUP BY v.id, v.name, v.address, v.city, v.capacity ORDER BY v.name";
        List<Venue> list = new ArrayList<>();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Venue v = map(rs);
                v.setEventCount(rs.getInt("event_count"));
                v.setUpcomingCount(rs.getInt("upcoming_count"));
                list.add(v);
            }
        }
        return list;
    }

    public Venue findById(int id) throws SQLException {
        String sql = "SELECT id, name, address, city, capacity FROM venues WHERE id = ?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? map(rs) : null;
            }
        }
    }

    /** Largest "maximum participants" among the venue's events that are not cancelled (0 if none). */
    public int largestEventSize(int venueId) throws SQLException {
        String sql = "SELECT COALESCE(MAX(max_participants), 0) FROM events WHERE venue_id = ? AND status <> 'CANCELLED'";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, venueId);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }

    public void create(Venue v) throws SQLException {
        String sql = "INSERT INTO venues (name, address, city, capacity) VALUES (?, ?, ?, ?)";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, v.getName());
            ps.setString(2, v.getAddress());
            ps.setString(3, v.getCity());
            ps.setInt(4, v.getCapacity());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    v.setId(keys.getInt(1));
                }
            }
        }
    }

    public void update(Venue v) throws SQLException {
        String sql = "UPDATE venues SET name = ?, address = ?, city = ?, capacity = ? WHERE id = ?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, v.getName());
            ps.setString(2, v.getAddress());
            ps.setString(3, v.getCity());
            ps.setInt(4, v.getCapacity());
            ps.setInt(5, v.getId());
            ps.executeUpdate();
        }
    }

    /** Throws SQLIntegrityConstraintViolationException when events are still attached to the venue. */
    public void delete(int id) throws SQLException {
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement("DELETE FROM venues WHERE id = ?")) {
            ps.setInt(1, id);
            ps.executeUpdate();
        }
    }

    private Venue map(ResultSet rs) throws SQLException {
        Venue v = new Venue();
        v.setId(rs.getInt("id"));
        v.setName(rs.getString("name"));
        v.setAddress(rs.getString("address"));
        v.setCity(rs.getString("city"));
        v.setCapacity(rs.getInt("capacity"));
        return v;
    }
}
