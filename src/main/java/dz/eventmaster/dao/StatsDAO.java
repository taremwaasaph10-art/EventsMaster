package dz.eventmaster.dao;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import dz.eventmaster.util.DBConnection;

/**
 * Statistics for the dashboard and reports (Module 9).
 *
 * Every method takes an organizerId: null means "all events" (administrators),
 * otherwise only that organizer's events are counted.
 *
 * Definitions used everywhere:
 *  - seats reserved = seats of PENDING and CONFIRMED reservations;
 *  - tickets sold   = tickets that are not cancelled (valid or used);
 *  - revenue        = sum of PAID payments (refunded payments are not counted).
 *
 * Rows are returned as maps so the pages can read them directly (row.title, row.revenue, ...).
 */
public class StatsDAO {

    private static final DateTimeFormatter MONTH_KEY = DateTimeFormatter.ofPattern("yyyy-MM");
    private static final DateTimeFormatter MONTH_LABEL = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH);
    private static final DateTimeFormatter MONTH_SHORT = DateTimeFormatter.ofPattern("MMM", Locale.ENGLISH);

    /** Headline totals: events, participants, reservations, ticketsSold, revenue. */
    public Map<String, Object> totals(Integer organizerId) throws SQLException {
        String scope = organizerId != null ? " AND e.organizer_id = ?" : "";
        Map<String, Object> totals = new LinkedHashMap<>();
        try (Connection con = DBConnection.getConnection()) {
            totals.put("events", number(con, organizerId,
                "SELECT COUNT(*) FROM events e WHERE 1=1" + scope));
            totals.put("participants", organizerId == null
                ? number(con, null, "SELECT COUNT(*) FROM users WHERE role = 'PARTICIPANT'")
                : number(con, organizerId, "SELECT COUNT(DISTINCT r.user_id) FROM reservations r "
                    + "JOIN events e ON e.id = r.event_id WHERE 1=1" + scope));
            totals.put("reservations", number(con, organizerId,
                "SELECT COUNT(*) FROM reservations r JOIN events e ON e.id = r.event_id WHERE 1=1" + scope));
            totals.put("ticketsSold", number(con, organizerId,
                "SELECT COUNT(*) FROM tickets t JOIN reservations r ON r.id = t.reservation_id "
                + "JOIN events e ON e.id = r.event_id WHERE t.status <> 'CANCELLED'" + scope));
            totals.put("revenue", number(con, organizerId,
                "SELECT COALESCE(SUM(p.amount), 0) FROM payments p JOIN reservations r ON r.id = p.reservation_id "
                + "JOIN events e ON e.id = r.event_id WHERE p.status = 'PAID'" + scope));
        }
        return totals;
    }

    /**
     * One row per event, most recent first: id, title, category, startAt, status, capacity,
     * reservations, seats, tickets, used, revenue, fillPercent.
     */
    public List<Map<String, Object>> byEvent(Integer organizerId) throws SQLException {
        String sql =
            "SELECT e.id, e.title, c.name AS category, e.start_at, e.status, e.max_participants, "
          + "(SELECT COUNT(*) FROM reservations r WHERE r.event_id = e.id) AS reservations, "
          + "(SELECT COALESCE(SUM(r.seats), 0) FROM reservations r "
          + "  WHERE r.event_id = e.id AND r.status IN ('PENDING','CONFIRMED')) AS seats, "
          + "(SELECT COUNT(*) FROM tickets t JOIN reservations r ON r.id = t.reservation_id "
          + "  WHERE r.event_id = e.id AND t.status <> 'CANCELLED') AS tickets, "
          + "(SELECT COUNT(*) FROM tickets t JOIN reservations r ON r.id = t.reservation_id "
          + "  WHERE r.event_id = e.id AND t.status = 'USED') AS used, "
          + "(SELECT COALESCE(SUM(p.amount), 0) FROM payments p JOIN reservations r ON r.id = p.reservation_id "
          + "  WHERE r.event_id = e.id AND p.status = 'PAID') AS revenue "
          + "FROM events e JOIN categories c ON c.id = e.category_id"
          + (organizerId != null ? " WHERE e.organizer_id = ?" : "")
          + " ORDER BY e.start_at DESC, e.id DESC";
        DateTimeFormatter date = DateTimeFormatter.ofPattern("dd/MM/yyyy");
        List<Map<String, Object>> rows = new ArrayList<>();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            if (organizerId != null) {
                ps.setInt(1, organizerId);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Map<String, Object> row = new LinkedHashMap<>();
                    int capacity = rs.getInt("max_participants");
                    int seats = rs.getInt("seats");
                    row.put("id", rs.getInt("id"));
                    row.put("title", rs.getString("title"));
                    row.put("category", rs.getString("category"));
                    row.put("date", rs.getTimestamp("start_at").toLocalDateTime().format(date));
                    row.put("status", rs.getString("status"));
                    row.put("capacity", capacity);
                    row.put("reservations", rs.getInt("reservations"));
                    row.put("seats", seats);
                    row.put("tickets", rs.getInt("tickets"));
                    row.put("used", rs.getInt("used"));
                    row.put("revenue", rs.getBigDecimal("revenue"));
                    row.put("fillPercent", capacity == 0 ? 0 : Math.round(seats * 100f / capacity));
                    rows.add(row);
                }
            }
        }
        return rows;
    }

    /** The events with the most seats reserved (events without reservations are left out). */
    public List<Map<String, Object>> mostPopular(Integer organizerId, int limit) throws SQLException {
        List<Map<String, Object>> rows = new ArrayList<>(byEvent(organizerId));
        rows.removeIf(row -> (int) row.get("seats") == 0);
        rows.sort((a, b) -> Integer.compare((int) b.get("seats"), (int) a.get("seats")));
        if (rows.size() > limit) {
            rows = new ArrayList<>(rows.subList(0, limit));
        }
        int max = rows.isEmpty() ? 1 : (int) rows.get(0).get("seats");
        for (Map<String, Object> row : rows) {
            row.put("barPercent", Math.max(2, Math.round((int) row.get("seats") * 100f / max)));
        }
        return rows;
    }

    /** One row per category: category, events, seats, tickets, revenue (largest revenue first). */
    public List<Map<String, Object>> byCategory(Integer organizerId) throws SQLException {
        Map<String, Map<String, Object>> grouped = new LinkedHashMap<>();
        for (Map<String, Object> event : byEvent(organizerId)) {
            Map<String, Object> row = grouped.computeIfAbsent((String) event.get("category"), name -> {
                Map<String, Object> fresh = new LinkedHashMap<>();
                fresh.put("category", name);
                fresh.put("events", 0);
                fresh.put("seats", 0);
                fresh.put("tickets", 0);
                fresh.put("revenue", BigDecimal.ZERO);
                return fresh;
            });
            row.put("events", (int) row.get("events") + 1);
            row.put("seats", (int) row.get("seats") + (int) event.get("seats"));
            row.put("tickets", (int) row.get("tickets") + (int) event.get("tickets"));
            row.put("revenue", ((BigDecimal) row.get("revenue")).add((BigDecimal) event.get("revenue")));
        }
        List<Map<String, Object>> rows = new ArrayList<>(grouped.values());
        rows.sort((a, b) -> ((BigDecimal) b.get("revenue")).compareTo((BigDecimal) a.get("revenue")));
        return rows;
    }

    /**
     * Monthly statistics for the last {@code months} months, oldest first, including months with
     * no activity: key (2026-11), label (November 2026), shortLabel (Nov), reservations (by booking
     * date), tickets (by issue date), revenue (by payment date).
     */
    public List<Map<String, Object>> monthly(Integer organizerId, int months) throws SQLException {
        Map<String, Map<String, Object>> byKey = new LinkedHashMap<>();
        YearMonth current = YearMonth.now();
        for (int i = months - 1; i >= 0; i--) {
            YearMonth month = current.minusMonths(i);
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("key", month.format(MONTH_KEY));
            row.put("label", month.format(MONTH_LABEL));
            row.put("shortLabel", month.format(MONTH_SHORT));
            row.put("reservations", 0);
            row.put("tickets", 0);
            row.put("revenue", BigDecimal.ZERO);
            byKey.put(month.format(MONTH_KEY), row);
        }
        String scope = organizerId != null ? " AND e.organizer_id = ?" : "";
        try (Connection con = DBConnection.getConnection()) {
            fillMonthly(con, organizerId, byKey, "reservations", false,
                "SELECT DATE_FORMAT(r.created_at, '%Y-%m') AS m, COUNT(*) FROM reservations r "
                + "JOIN events e ON e.id = r.event_id WHERE 1=1" + scope + " GROUP BY m");
            fillMonthly(con, organizerId, byKey, "tickets", false,
                "SELECT DATE_FORMAT(t.issued_at, '%Y-%m') AS m, COUNT(*) FROM tickets t "
                + "JOIN reservations r ON r.id = t.reservation_id JOIN events e ON e.id = r.event_id "
                + "WHERE t.status <> 'CANCELLED'" + scope + " GROUP BY m");
            fillMonthly(con, organizerId, byKey, "revenue", true,
                "SELECT DATE_FORMAT(p.paid_at, '%Y-%m') AS m, SUM(p.amount) FROM payments p "
                + "JOIN reservations r ON r.id = p.reservation_id JOIN events e ON e.id = r.event_id "
                + "WHERE p.status = 'PAID' AND p.paid_at IS NOT NULL" + scope + " GROUP BY m");
        }
        return new ArrayList<>(byKey.values());
    }

    private void fillMonthly(Connection con, Integer organizerId, Map<String, Map<String, Object>> byKey,
                             String field, boolean money, String sql) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            if (organizerId != null) {
                ps.setInt(1, organizerId);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Map<String, Object> row = byKey.get(rs.getString(1));
                    if (row != null) {
                        row.put(field, money ? rs.getBigDecimal(2) : (Object) rs.getInt(2));
                    }
                }
            }
        }
    }

    private Object number(Connection con, Integer organizerId, String sql) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            if (organizerId != null) {
                ps.setInt(1, organizerId);
            }
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getBigDecimal(1);
            }
        }
    }
}
