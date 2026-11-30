package dz.eventmaster.model;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class Ticket {

    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");

    /** Result of checking a ticket at the door. */
    public enum Validity {
        VALID("Valid", "This ticket is valid and has not been used."),
        USED("Already used", "This ticket was already used to enter."),
        CANCELLED("Cancelled", "This ticket was cancelled with its reservation."),
        EVENT_CANCELLED("Event cancelled", "The event was cancelled, so this ticket cannot be used."),
        EXPIRED("Expired", "The event has already ended.");

        private final String label;
        private final String explanation;

        Validity(String label, String explanation) {
            this.label = label;
            this.explanation = explanation;
        }

        public String getLabel() { return label; }
        public String getExplanation() { return explanation; }
    }

    private int id;
    private int reservationId;
    private String code;
    private TicketStatus status;
    private LocalDateTime issuedAt;
    private LocalDateTime usedAt;

    // Read-only values joined from the reservation, participant, event and venue
    private ReservationStatus reservationStatus;
    private int seats;       // seats in the reservation
    private int seatNumber;  // this ticket's position within the reservation (1, 2, ...)
    private String participantName;
    private String participantEmail;
    private String participantPhone;
    private int eventId;
    private String eventTitle;
    private LocalDateTime eventStartAt;
    private LocalDateTime eventEndAt;
    private EventStatus eventStatus;
    private int eventOrganizerId;
    private String venueName;
    private String venueAddress;
    private String venueCity;

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public int getReservationId() { return reservationId; }
    public void setReservationId(int reservationId) { this.reservationId = reservationId; }

    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }

    public TicketStatus getStatus() { return status; }
    public void setStatus(TicketStatus status) { this.status = status; }

    public LocalDateTime getIssuedAt() { return issuedAt; }
    public void setIssuedAt(LocalDateTime issuedAt) { this.issuedAt = issuedAt; }

    public LocalDateTime getUsedAt() { return usedAt; }
    public void setUsedAt(LocalDateTime usedAt) { this.usedAt = usedAt; }

    public ReservationStatus getReservationStatus() { return reservationStatus; }
    public void setReservationStatus(ReservationStatus reservationStatus) { this.reservationStatus = reservationStatus; }

    public int getSeats() { return seats; }
    public void setSeats(int seats) { this.seats = seats; }

    public int getSeatNumber() { return seatNumber; }
    public void setSeatNumber(int seatNumber) { this.seatNumber = seatNumber; }

    public String getParticipantName() { return participantName; }
    public void setParticipantName(String participantName) { this.participantName = participantName; }

    public String getParticipantEmail() { return participantEmail; }
    public void setParticipantEmail(String participantEmail) { this.participantEmail = participantEmail; }

    public String getParticipantPhone() { return participantPhone; }
    public void setParticipantPhone(String participantPhone) { this.participantPhone = participantPhone; }

    public int getEventId() { return eventId; }
    public void setEventId(int eventId) { this.eventId = eventId; }

    public String getEventTitle() { return eventTitle; }
    public void setEventTitle(String eventTitle) { this.eventTitle = eventTitle; }

    public LocalDateTime getEventStartAt() { return eventStartAt; }
    public void setEventStartAt(LocalDateTime eventStartAt) { this.eventStartAt = eventStartAt; }

    public LocalDateTime getEventEndAt() { return eventEndAt; }
    public void setEventEndAt(LocalDateTime eventEndAt) { this.eventEndAt = eventEndAt; }

    public EventStatus getEventStatus() { return eventStatus; }
    public void setEventStatus(EventStatus eventStatus) { this.eventStatus = eventStatus; }

    public int getEventOrganizerId() { return eventOrganizerId; }
    public void setEventOrganizerId(int eventOrganizerId) { this.eventOrganizerId = eventOrganizerId; }

    public String getVenueName() { return venueName; }
    public void setVenueName(String venueName) { this.venueName = venueName; }

    public String getVenueAddress() { return venueAddress; }
    public void setVenueAddress(String venueAddress) { this.venueAddress = venueAddress; }

    public String getVenueCity() { return venueCity; }
    public void setVenueCity(String venueCity) { this.venueCity = venueCity; }

    // ----- Derived values used by the pages -----

    /** Whether the ticket can be used to enter, and if not, why. */
    public Validity getValidity() {
        if (status == TicketStatus.USED) {
            return Validity.USED;
        }
        if (status == TicketStatus.CANCELLED || reservationStatus != ReservationStatus.CONFIRMED) {
            return Validity.CANCELLED;
        }
        if (eventStatus == EventStatus.CANCELLED) {
            return Validity.EVENT_CANCELLED;
        }
        if (eventEndAt != null && !eventEndAt.isAfter(LocalDateTime.now())) {
            return Validity.EXPIRED;
        }
        return Validity.VALID;
    }

    public boolean isUsable() { return getValidity() == Validity.VALID; }

    public String getReservationReference() { return String.format("R-%06d", reservationId); }
    public String getIssuedLabel() { return issuedAt == null ? "" : issuedAt.format(DATE_TIME); }
    public String getUsedLabel() { return usedAt == null ? "" : usedAt.format(DATE_TIME); }

    public String getEventWhenLabel() {
        if (eventStartAt == null || eventEndAt == null) {
            return "";
        }
        if (eventStartAt.toLocalDate().equals(eventEndAt.toLocalDate())) {
            return eventStartAt.format(DATE_TIME) + " – " + eventEndAt.format(TIME);
        }
        return eventStartAt.format(DATE_TIME) + " – " + eventEndAt.format(DATE_TIME);
    }
}
