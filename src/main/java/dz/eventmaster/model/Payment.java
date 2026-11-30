package dz.eventmaster.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class Payment {

    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private int id;
    private int reservationId;
    private BigDecimal amount = BigDecimal.ZERO;
    private PaymentMethod method;
    private PaymentStatus status;
    private LocalDateTime paidAt;
    private LocalDateTime createdAt;

    // Read-only values joined from the reservation, participant and event
    private String participantName;
    private String participantEmail;
    private String eventTitle;
    private int eventOrganizerId;
    private int seats;

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public int getReservationId() { return reservationId; }
    public void setReservationId(int reservationId) { this.reservationId = reservationId; }

    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal amount) { this.amount = amount; }

    public PaymentMethod getMethod() { return method; }
    public void setMethod(PaymentMethod method) { this.method = method; }

    public PaymentStatus getStatus() { return status; }
    public void setStatus(PaymentStatus status) { this.status = status; }

    public LocalDateTime getPaidAt() { return paidAt; }
    public void setPaidAt(LocalDateTime paidAt) { this.paidAt = paidAt; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public String getParticipantName() { return participantName; }
    public void setParticipantName(String participantName) { this.participantName = participantName; }

    public String getParticipantEmail() { return participantEmail; }
    public void setParticipantEmail(String participantEmail) { this.participantEmail = participantEmail; }

    public String getEventTitle() { return eventTitle; }
    public void setEventTitle(String eventTitle) { this.eventTitle = eventTitle; }

    public int getEventOrganizerId() { return eventOrganizerId; }
    public void setEventOrganizerId(int eventOrganizerId) { this.eventOrganizerId = eventOrganizerId; }

    public int getSeats() { return seats; }
    public void setSeats(int seats) { this.seats = seats; }

    // ----- Derived values used by the pages -----

    public String getReference() { return String.format("P-%06d", id); }
    public String getReservationReference() { return String.format("R-%06d", reservationId); }
    public String getPaidLabel() { return paidAt == null ? "" : paidAt.format(DATE_TIME); }
    public String getCreatedLabel() { return createdAt == null ? "" : createdAt.format(DATE_TIME); }
    public boolean isFree() { return amount == null || amount.signum() == 0; }
}
