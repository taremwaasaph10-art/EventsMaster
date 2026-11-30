package dz.eventmaster.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class Reservation {

    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private int id;
    private int userId;
    private int eventId;
    private int seats;
    private BigDecimal totalAmount = BigDecimal.ZERO;
    private ReservationStatus status = ReservationStatus.PENDING;
    private LocalDateTime createdAt;

    // Read-only values joined from the participant and the event
    private String participantName;
    private String participantEmail;
    private String participantPhone;
    private String eventTitle;
    private LocalDateTime eventStartAt;
    private int eventOrganizerId;
    private boolean paid;     // a PAID payment exists
    private int ticketCount;  // tickets issued and not cancelled

    public boolean isPaid() { return paid; }
    public void setPaid(boolean paid) { this.paid = paid; }

    public int getTicketCount() { return ticketCount; }
    public void setTicketCount(int ticketCount) { this.ticketCount = ticketCount; }

    /** True while the reservation holds seats and has not been paid yet. */
    public boolean isPayable() { return status.holdsSeats() && !paid; }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public int getUserId() { return userId; }
    public void setUserId(int userId) { this.userId = userId; }

    public int getEventId() { return eventId; }
    public void setEventId(int eventId) { this.eventId = eventId; }

    public int getSeats() { return seats; }
    public void setSeats(int seats) { this.seats = seats; }

    public BigDecimal getTotalAmount() { return totalAmount; }
    public void setTotalAmount(BigDecimal totalAmount) { this.totalAmount = totalAmount; }

    public ReservationStatus getStatus() { return status; }
    public void setStatus(ReservationStatus status) { this.status = status; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public String getParticipantName() { return participantName; }
    public void setParticipantName(String participantName) { this.participantName = participantName; }

    public String getParticipantEmail() { return participantEmail; }
    public void setParticipantEmail(String participantEmail) { this.participantEmail = participantEmail; }

    public String getParticipantPhone() { return participantPhone; }
    public void setParticipantPhone(String participantPhone) { this.participantPhone = participantPhone; }

    public String getEventTitle() { return eventTitle; }
    public void setEventTitle(String eventTitle) { this.eventTitle = eventTitle; }

    public LocalDateTime getEventStartAt() { return eventStartAt; }
    public void setEventStartAt(LocalDateTime eventStartAt) { this.eventStartAt = eventStartAt; }

    public int getEventOrganizerId() { return eventOrganizerId; }
    public void setEventOrganizerId(int eventOrganizerId) { this.eventOrganizerId = eventOrganizerId; }

    // ----- Derived values used by the pages -----

    public String getCreatedLabel() { return createdAt == null ? "" : createdAt.format(DATE_TIME); }
    public String getEventStartLabel() { return eventStartAt == null ? "" : eventStartAt.format(DATE_TIME); }

    public boolean isPending() { return status == ReservationStatus.PENDING; }
    public boolean isConfirmed() { return status == ReservationStatus.CONFIRMED; }

    /** Reference shown to users, e.g. R-000042. */
    public String getReference() { return String.format("R-%06d", id); }
}
