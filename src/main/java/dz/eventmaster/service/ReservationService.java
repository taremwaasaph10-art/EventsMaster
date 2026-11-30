package dz.eventmaster.service;

import java.math.BigDecimal;
import java.security.SecureRandom;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDateTime;

import dz.eventmaster.model.PaymentMethod;
import dz.eventmaster.model.ReservationStatus;
import dz.eventmaster.util.DBConnection;

/**
 * Booking rules (Module 4), shared by the web application and the mobile API.
 *
 * Every change runs in one database transaction that first locks the event row,
 * so two people booking at the same moment can never take more seats than exist.
 *
 * Rules:
 *  - only PUBLISHED events that have not ended can be booked;
 *  - seats held = seats of PENDING and CONFIRMED reservations;
 *  - total amount = seats x the event's price;
 *  - the number of seats can be changed only while the reservation is PENDING and unpaid;
 *  - PENDING can become CONFIRMED, DECLINED or CANCELLED; CONFIRMED can become CANCELLED.
 *
 * Payments (Module 6) and tickets (Module 5) follow the reservation:
 *  - the amount to pay is always the reservation's total; payment is simulated;
 *  - tickets (one per seat, each with a unique code) are issued as soon as the
 *    reservation is both CONFIRMED and PAID; free reservations count as paid on confirmation;
 *  - declining or cancelling a reservation cancels its tickets, refunds a paid
 *    payment and closes an unpaid one.
 */
public class ReservationService {

    /** The locked event row, as needed by the rules. */
    private record EventRow(String title, BigDecimal price, int maxParticipants, String status,
                            LocalDateTime endAt, int organizerId) {
    }

    /** The locked reservation row. */
    private record ReservationRow(int userId, int eventId, int seats, ReservationStatus status, BigDecimal total) {
    }

    private static final SecureRandom RANDOM = new SecureRandom();
    /** Letters and digits that cannot be confused with each other (no 0/O, 1/I/L). */
    private static final String CODE_ALPHABET = "ABCDEFGHJKMNPQRSTUVWXYZ23456789";

    /**
     * Books seats for a participant. The reservation starts as PENDING.
     * @return the id of the new reservation
     */
    public int book(int participantId, int eventId, int seats) throws BookingException, SQLException {
        if (seats < 1) {
            throw new BookingException("Choose at least 1 seat.");
        }
        try (Connection con = DBConnection.getConnection()) {
            con.setAutoCommit(false);
            try {
                EventRow event = lockEvent(con, eventId);
                if (event == null) {
                    throw new BookingException("This event no longer exists.");
                }
                requireBookable(event);
                String participantName = activeParticipantName(con, participantId);
                if (participantName == null) {
                    throw new BookingException("Choose an active participant account.");
                }
                requireSeats(event, seats, heldSeats(con, eventId));

                int id;
                String sql = "INSERT INTO reservations (user_id, event_id, seats, total_amount, status) "
                           + "VALUES (?, ?, ?, ?, 'PENDING')";
                try (PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                    ps.setInt(1, participantId);
                    ps.setInt(2, eventId);
                    ps.setInt(3, seats);
                    ps.setBigDecimal(4, event.price().multiply(BigDecimal.valueOf(seats)));
                    ps.executeUpdate();
                    try (ResultSet keys = ps.getGeneratedKeys()) {
                        keys.next();
                        id = keys.getInt(1);
                    }
                }
                notify(con, participantId, "Reservation received",
                    "Your request for " + seatText(seats) + " for “" + event.title() + "” is awaiting confirmation.");
                notify(con, event.organizerId(), "New reservation",
                    participantName + " requested " + seatText(seats) + " for “" + event.title() + "”.");
                con.commit();
                return id;
            } catch (BookingException | SQLException | RuntimeException e) {
                con.rollback();
                throw e;
            }
        }
    }

    /** Changes the number of seats of a PENDING reservation and recalculates its total. */
    public void changeSeats(int reservationId, int seats) throws BookingException, SQLException {
        if (seats < 1) {
            throw new BookingException("Choose at least 1 seat.");
        }
        try (Connection con = DBConnection.getConnection()) {
            con.setAutoCommit(false);
            try {
                Integer eventId = eventIdOf(con, reservationId);
                if (eventId == null) {
                    throw new BookingException("This reservation no longer exists.");
                }
                EventRow event = lockEvent(con, eventId);   // always lock the event first
                ReservationRow reservation = lockReservation(con, reservationId);
                if (event == null || reservation == null) {
                    throw new BookingException("This reservation no longer exists.");
                }
                if (reservation.status() != ReservationStatus.PENDING) {
                    throw new BookingException("Only pending reservations can be edited.");
                }
                if (hasPaidPayment(con, reservationId)) {
                    throw new BookingException("This reservation is already paid, so its seats cannot be changed. "
                        + "Cancel it and create a new one instead.");
                }
                requireBookable(event);
                // Seats held by other reservations; this one's current seats are given back first.
                requireSeats(event, seats, heldSeats(con, eventId) - reservation.seats());

                String sql = "UPDATE reservations SET seats = ?, total_amount = ? WHERE id = ?";
                try (PreparedStatement ps = con.prepareStatement(sql)) {
                    ps.setInt(1, seats);
                    ps.setBigDecimal(2, event.price().multiply(BigDecimal.valueOf(seats)));
                    ps.setInt(3, reservationId);
                    ps.executeUpdate();
                }
                // An unpaid payment request follows the new total.
                try (PreparedStatement ps = con.prepareStatement(
                        "UPDATE payments SET amount = ? WHERE reservation_id = ? AND status = 'PENDING'")) {
                    ps.setBigDecimal(1, event.price().multiply(BigDecimal.valueOf(seats)));
                    ps.setInt(2, reservationId);
                    ps.executeUpdate();
                }
                notify(con, reservation.userId(), "Reservation updated",
                    "Your reservation for “" + event.title() + "” is now for " + seatText(seats) + ".");
                con.commit();
            } catch (BookingException | SQLException | RuntimeException e) {
                con.rollback();
                throw e;
            }
        }
    }

    public void confirm(int reservationId) throws BookingException, SQLException {
        changeStatus(reservationId, ReservationStatus.CONFIRMED);
    }

    public void decline(int reservationId) throws BookingException, SQLException {
        changeStatus(reservationId, ReservationStatus.DECLINED);
    }

    public void cancel(int reservationId) throws BookingException, SQLException {
        changeStatus(reservationId, ReservationStatus.CANCELLED);
    }

    private void changeStatus(int reservationId, ReservationStatus target) throws BookingException, SQLException {
        try (Connection con = DBConnection.getConnection()) {
            con.setAutoCommit(false);
            try {
                Integer eventId = eventIdOf(con, reservationId);
                if (eventId == null) {
                    throw new BookingException("This reservation no longer exists.");
                }
                EventRow event = lockEvent(con, eventId);
                ReservationRow reservation = lockReservation(con, reservationId);
                if (event == null || reservation == null) {
                    throw new BookingException("This reservation no longer exists.");
                }
                ReservationStatus current = reservation.status();
                boolean allowed = switch (target) {
                    case CONFIRMED, DECLINED -> current == ReservationStatus.PENDING;
                    case CANCELLED -> current == ReservationStatus.PENDING || current == ReservationStatus.CONFIRMED;
                    default -> false;
                };
                if (!allowed) {
                    throw new BookingException("This reservation is already " + current.getLabel().toLowerCase()
                        + " and cannot be " + target.getLabel().toLowerCase() + ".");
                }
                if (target == ReservationStatus.CONFIRMED && "CANCELLED".equals(event.status())) {
                    throw new BookingException("“" + event.title() + "” was cancelled, so its reservations cannot be confirmed.");
                }

                try (PreparedStatement ps = con.prepareStatement("UPDATE reservations SET status = ? WHERE id = ?")) {
                    ps.setString(1, target.name());
                    ps.setInt(2, reservationId);
                    ps.executeUpdate();
                }
                String message;
                if (target == ReservationStatus.CONFIRMED) {
                    message = "Your " + seatText(reservation.seats()) + " for “" + event.title() + "” "
                        + (reservation.seats() == 1 ? "is" : "are") + " confirmed.";
                    if (reservation.total().signum() == 0 && !hasPaidPayment(con, reservationId)) {
                        // Free event: nothing to pay, so record a zero payment.
                        savePaidPayment(con, reservationId, BigDecimal.ZERO, PaymentMethod.CASH);
                    }
                    if (!hasPaidPayment(con, reservationId)) {
                        message += " Pay " + reservation.total().stripTrailingZeros().toPlainString()
                            + " DZD to receive your tickets.";
                    }
                } else {
                    message = "Your reservation for “" + event.title() + "” was "
                        + target.getLabel().toLowerCase() + ".";
                    if (releasePaymentsAndTickets(con, reservationId)) {
                        message += " Your payment was refunded.";
                    }
                }
                notify(con, reservation.userId(), "Reservation " + target.getLabel().toLowerCase(), message);
                issueTicketsIfDue(con, reservationId, target, reservation, event);
                con.commit();
            } catch (BookingException | SQLException | RuntimeException e) {
                con.rollback();
                throw e;
            }
        }
    }

    /**
     * Records the (simulated) payment of a reservation. The amount is always the
     * reservation's total. Tickets are issued at once if the reservation is confirmed.
     */
    public void recordPayment(int reservationId, PaymentMethod method) throws BookingException, SQLException {
        if (method == null) {
            throw new BookingException("Choose a payment method.");
        }
        try (Connection con = DBConnection.getConnection()) {
            con.setAutoCommit(false);
            try {
                Integer eventId = eventIdOf(con, reservationId);
                if (eventId == null) {
                    throw new BookingException("This reservation no longer exists.");
                }
                EventRow event = lockEvent(con, eventId);
                ReservationRow reservation = lockReservation(con, reservationId);
                if (event == null || reservation == null) {
                    throw new BookingException("This reservation no longer exists.");
                }
                if (!reservation.status().holdsSeats()) {
                    throw new BookingException("This reservation is " + reservation.status().getLabel().toLowerCase()
                        + ", so it cannot be paid.");
                }
                if ("CANCELLED".equals(event.status())) {
                    throw new BookingException("“" + event.title() + "” was cancelled, so it cannot be paid for.");
                }
                if (hasPaidPayment(con, reservationId)) {
                    throw new BookingException("This reservation is already paid.");
                }
                savePaidPayment(con, reservationId, reservation.total(), method);
                notify(con, reservation.userId(), "Payment received",
                    "We received your payment of " + reservation.total().stripTrailingZeros().toPlainString()
                    + " DZD for “" + event.title() + "”.");
                issueTicketsIfDue(con, reservationId, reservation.status(), reservation, event);
                con.commit();
            } catch (BookingException | SQLException | RuntimeException e) {
                con.rollback();
                throw e;
            }
        }
    }

    // ----- Payments and tickets inside the transaction -----

    private boolean hasPaidPayment(Connection con, int reservationId) throws SQLException {
        String sql = "SELECT 1 FROM payments WHERE reservation_id = ? AND status = 'PAID'";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, reservationId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    /** Turns the reservation's unpaid payment request into a paid one, or creates a paid payment. */
    private void savePaidPayment(Connection con, int reservationId, BigDecimal amount, PaymentMethod method)
            throws SQLException {
        String update = "UPDATE payments SET amount = ?, method = ?, status = 'PAID', paid_at = NOW() "
                      + "WHERE reservation_id = ? AND status = 'PENDING' ORDER BY id LIMIT 1";
        try (PreparedStatement ps = con.prepareStatement(update)) {
            ps.setBigDecimal(1, amount);
            ps.setString(2, method.name());
            ps.setInt(3, reservationId);
            if (ps.executeUpdate() > 0) {
                return;
            }
        }
        String insert = "INSERT INTO payments (reservation_id, amount, method, status, paid_at) "
                      + "VALUES (?, ?, ?, 'PAID', NOW())";
        try (PreparedStatement ps = con.prepareStatement(insert)) {
            ps.setInt(1, reservationId);
            ps.setBigDecimal(2, amount);
            ps.setString(3, method.name());
            ps.executeUpdate();
        }
    }

    /**
     * For a declined or cancelled reservation: cancels its unused tickets, refunds a
     * paid payment and closes an unpaid one.
     * @return true when money was refunded
     */
    private boolean releasePaymentsAndTickets(Connection con, int reservationId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(
                "UPDATE tickets SET status = 'CANCELLED' WHERE reservation_id = ? AND status = 'VALID'")) {
            ps.setInt(1, reservationId);
            ps.executeUpdate();
        }
        try (PreparedStatement ps = con.prepareStatement(
                "UPDATE payments SET status = 'FAILED' WHERE reservation_id = ? AND status = 'PENDING'")) {
            ps.setInt(1, reservationId);
            ps.executeUpdate();
        }
        try (PreparedStatement ps = con.prepareStatement(
                "UPDATE payments SET status = 'REFUNDED' WHERE reservation_id = ? AND status = 'PAID' AND amount > 0")) {
            ps.setInt(1, reservationId);
            return ps.executeUpdate() > 0;
        }
    }

    /** Issues one ticket per seat once the reservation is confirmed and paid (and has no tickets yet). */
    private void issueTicketsIfDue(Connection con, int reservationId, ReservationStatus status,
                                   ReservationRow reservation, EventRow event) throws SQLException {
        if (status != ReservationStatus.CONFIRMED || !hasPaidPayment(con, reservationId)) {
            return;
        }
        try (PreparedStatement ps = con.prepareStatement(
                "SELECT 1 FROM tickets WHERE reservation_id = ? AND status <> 'CANCELLED'")) {
            ps.setInt(1, reservationId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return; // already issued
                }
            }
        }
        String sql = "INSERT INTO tickets (reservation_id, ticket_code, status) VALUES (?, ?, 'VALID')";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            for (int i = 0; i < reservation.seats(); i++) {
                ps.setInt(1, reservationId);
                ps.setString(2, newTicketCode(reservationId));
                ps.addBatch();
            }
            ps.executeBatch();
        }
        notify(con, reservation.userId(), "Tickets ready",
            "Your " + (reservation.seats() == 1 ? "ticket" : reservation.seats() + " tickets")
            + " for “" + event.title() + "” " + (reservation.seats() == 1 ? "is" : "are") + " ready.");
    }

    /** Unique ticket number, e.g. EMDZ-000042-K7QX2M (reservation number + 6 random characters). */
    private static String newTicketCode(int reservationId) {
        StringBuilder code = new StringBuilder(String.format("EMDZ-%06d-", reservationId));
        for (int i = 0; i < 6; i++) {
            code.append(CODE_ALPHABET.charAt(RANDOM.nextInt(CODE_ALPHABET.length())));
        }
        return code.toString();
    }

    // ----- Rules -----

    private void requireBookable(EventRow event) throws BookingException {
        if (!"PUBLISHED".equals(event.status())) {
            throw new BookingException("“" + event.title() + "” is not open for booking.");
        }
        if (!event.endAt().isAfter(LocalDateTime.now())) {
            throw new BookingException("“" + event.title() + "” has already ended.");
        }
    }

    private void requireSeats(EventRow event, int wanted, int heldByOthers) throws BookingException {
        int available = Math.max(0, event.maxParticipants() - heldByOthers);
        if (available == 0) {
            throw new BookingException("“" + event.title() + "” is fully booked.");
        }
        if (wanted > available) {
            throw new BookingException("Only " + seatText(available) + " left for “" + event.title() + "”.");
        }
    }

    private static String seatText(int seats) {
        return seats + (seats == 1 ? " seat" : " seats");
    }

    // ----- Queries inside the transaction -----

    private EventRow lockEvent(Connection con, int eventId) throws SQLException {
        String sql = "SELECT title, price, max_participants, status, end_at, organizer_id "
                   + "FROM events WHERE id = ? FOR UPDATE";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, eventId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return null;
                }
                return new EventRow(rs.getString(1), rs.getBigDecimal(2), rs.getInt(3), rs.getString(4),
                    rs.getTimestamp(5).toLocalDateTime(), rs.getInt(6));
            }
        }
    }

    private ReservationRow lockReservation(Connection con, int reservationId) throws SQLException {
        String sql = "SELECT user_id, event_id, seats, status, total_amount FROM reservations WHERE id = ? FOR UPDATE";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, reservationId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return null;
                }
                return new ReservationRow(rs.getInt(1), rs.getInt(2), rs.getInt(3),
                    ReservationStatus.valueOf(rs.getString(4)), rs.getBigDecimal(5));
            }
        }
    }

    private Integer eventIdOf(Connection con, int reservationId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement("SELECT event_id FROM reservations WHERE id = ?")) {
            ps.setInt(1, reservationId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : null;
            }
        }
    }

    private int heldSeats(Connection con, int eventId) throws SQLException {
        String sql = "SELECT COALESCE(SUM(seats), 0) FROM reservations "
                   + "WHERE event_id = ? AND status IN ('PENDING','CONFIRMED')";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, eventId);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }

    /** The participant's name, or null when the account is missing, disabled or not a participant. */
    private String activeParticipantName(Connection con, int userId) throws SQLException {
        String sql = "SELECT full_name FROM users WHERE id = ? AND role = 'PARTICIPANT' AND status = 'ACTIVE'";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getString(1) : null;
            }
        }
    }

    private void notify(Connection con, int userId, String title, String message) throws SQLException {
        String sql = "INSERT INTO notifications (user_id, title, message) VALUES (?, ?, ?)";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.setString(2, title);
            ps.setString(3, message);
            ps.executeUpdate();
        }
    }
}
