package dz.eventmaster.api;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.Map;

import dz.eventmaster.model.Category;
import dz.eventmaster.model.Event;
import dz.eventmaster.model.Notification;
import dz.eventmaster.model.Payment;
import dz.eventmaster.model.Reservation;
import dz.eventmaster.model.Ticket;
import dz.eventmaster.model.User;

/** Turns model objects into the JSON shapes sent to the mobile app. Dates are ISO-8601 local times. */
final class ApiJson {

    private static final DateTimeFormatter ISO = DateTimeFormatter.ISO_LOCAL_DATE_TIME;

    private ApiJson() {
    }

    static String date(LocalDateTime value) {
        return value == null ? null : value.withNano(0).format(ISO);
    }

    static Map<String, Object> user(User u) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", u.getId());
        m.put("fullName", u.getFullName());
        m.put("email", u.getEmail());
        m.put("phone", u.getPhone());
        m.put("role", u.getRole().name());
        return m;
    }

    static Map<String, Object> category(Category c) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", c.getId());
        m.put("name", c.getName());
        m.put("description", c.getDescription());
        return m;
    }

    /** @param baseUrl e.g. http://10.0.2.2:8080/EventMasterDZ, used to build the full image address */
    static Map<String, Object> event(Event e, String baseUrl) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", e.getId());
        m.put("title", e.getTitle());
        m.put("description", e.getDescription());
        m.put("imageUrl", e.getImagePath() == null ? null : baseUrl + "/uploads/" + e.getImagePath());
        m.put("categoryId", e.getCategoryId());
        m.put("categoryName", e.getCategoryName());
        m.put("venueName", e.getVenueName());
        m.put("venueAddress", e.getVenueAddress());
        m.put("venueCity", e.getVenueCity());
        m.put("organizerName", e.getOrganizerName());
        m.put("startAt", date(e.getStartAt()));
        m.put("endAt", date(e.getEndAt()));
        m.put("price", e.getPrice());
        m.put("maxParticipants", e.getMaxParticipants());
        m.put("reservedSeats", e.getReservedSeats());
        m.put("availableSeats", e.getAvailableSeats());
        m.put("status", e.getStatus().name());
        return m;
    }

    /** @param withParticipant true for organizers, who need to know who booked */
    static Map<String, Object> reservation(Reservation r, boolean withParticipant) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", r.getId());
        m.put("reference", r.getReference());
        m.put("eventId", r.getEventId());
        m.put("eventTitle", r.getEventTitle());
        m.put("eventStartAt", date(r.getEventStartAt()));
        m.put("seats", r.getSeats());
        m.put("totalAmount", r.getTotalAmount());
        m.put("status", r.getStatus().name());
        m.put("statusLabel", r.getStatus().getLabel());
        m.put("paid", r.isPaid());
        m.put("payable", r.isPayable() && r.getTotalAmount().signum() > 0);
        m.put("editable", r.isPending() && !r.isPaid());
        m.put("cancellable", r.getStatus().holdsSeats());
        m.put("ticketCount", r.getTicketCount());
        m.put("createdAt", date(r.getCreatedAt()));
        if (withParticipant) {
            m.put("participantName", r.getParticipantName());
            m.put("participantEmail", r.getParticipantEmail());
            m.put("participantPhone", r.getParticipantPhone());
        }
        return m;
    }

    static Map<String, Object> ticket(Ticket t) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", t.getId());
        m.put("code", t.getCode());            // also the content of the QR code
        m.put("status", t.getStatus().name());
        m.put("validity", t.getValidity().name());
        m.put("validityLabel", t.getValidity().getLabel());
        m.put("validityExplanation", t.getValidity().getExplanation());
        m.put("usable", t.isUsable());
        m.put("seatNumber", t.getSeatNumber());
        m.put("seats", t.getSeats());
        m.put("reservationId", t.getReservationId());
        m.put("reservationReference", t.getReservationReference());
        m.put("eventId", t.getEventId());
        m.put("eventTitle", t.getEventTitle());
        m.put("eventStartAt", date(t.getEventStartAt()));
        m.put("eventEndAt", date(t.getEventEndAt()));
        m.put("venueName", t.getVenueName());
        m.put("venueAddress", t.getVenueAddress());
        m.put("venueCity", t.getVenueCity());
        m.put("participantName", t.getParticipantName());
        m.put("participantEmail", t.getParticipantEmail());
        m.put("participantPhone", t.getParticipantPhone());
        m.put("issuedAt", date(t.getIssuedAt()));
        m.put("usedAt", date(t.getUsedAt()));
        return m;
    }

    static Map<String, Object> payment(Payment p) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", p.getId());
        m.put("reference", p.getReference());
        m.put("reservationId", p.getReservationId());
        m.put("reservationReference", p.getReservationReference());
        m.put("eventTitle", p.getEventTitle());
        m.put("seats", p.getSeats());
        m.put("amount", p.getAmount());
        m.put("method", p.getMethod().name());
        m.put("methodLabel", p.getMethod().getLabel());
        m.put("status", p.getStatus().name());
        m.put("statusLabel", p.getStatus().getLabel());
        m.put("paidAt", date(p.getPaidAt()));
        m.put("createdAt", date(p.getCreatedAt()));
        return m;
    }

    static Map<String, Object> notification(Notification n) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", n.getId());
        m.put("title", n.getTitle());
        m.put("message", n.getMessage());
        m.put("read", n.isRead());
        m.put("createdAt", date(n.getCreatedAt()));
        return m;
    }
}
