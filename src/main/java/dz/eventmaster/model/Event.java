package dz.eventmaster.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class Event {

    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");
    private static final DateTimeFormatter INPUT = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm");

    private int id;
    private String title;
    private String description;
    private String imagePath; // file name inside the uploads folder, or null
    private int categoryId;
    private int venueId;
    private int organizerId;
    private LocalDateTime startAt;
    private LocalDateTime endAt;
    private int maxParticipants;
    private BigDecimal price = BigDecimal.ZERO;
    private EventStatus status = EventStatus.PUBLISHED;

    // Read-only values joined from other tables
    private String categoryName;
    private String venueName;
    private String venueAddress;
    private String venueCity;
    private String organizerName;
    private int reservedSeats; // seats in pending or confirmed reservations

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getImagePath() { return imagePath; }
    public void setImagePath(String imagePath) { this.imagePath = imagePath; }

    public int getCategoryId() { return categoryId; }
    public void setCategoryId(int categoryId) { this.categoryId = categoryId; }

    public int getVenueId() { return venueId; }
    public void setVenueId(int venueId) { this.venueId = venueId; }

    public int getOrganizerId() { return organizerId; }
    public void setOrganizerId(int organizerId) { this.organizerId = organizerId; }

    public LocalDateTime getStartAt() { return startAt; }
    public void setStartAt(LocalDateTime startAt) { this.startAt = startAt; }

    public LocalDateTime getEndAt() { return endAt; }
    public void setEndAt(LocalDateTime endAt) { this.endAt = endAt; }

    public int getMaxParticipants() { return maxParticipants; }
    public void setMaxParticipants(int maxParticipants) { this.maxParticipants = maxParticipants; }

    public BigDecimal getPrice() { return price; }
    public void setPrice(BigDecimal price) { this.price = price; }

    public EventStatus getStatus() { return status; }
    public void setStatus(EventStatus status) { this.status = status; }

    public String getCategoryName() { return categoryName; }
    public void setCategoryName(String categoryName) { this.categoryName = categoryName; }

    public String getVenueName() { return venueName; }
    public void setVenueName(String venueName) { this.venueName = venueName; }

    public String getVenueAddress() { return venueAddress; }
    public void setVenueAddress(String venueAddress) { this.venueAddress = venueAddress; }

    public String getVenueCity() { return venueCity; }
    public void setVenueCity(String venueCity) { this.venueCity = venueCity; }

    public String getOrganizerName() { return organizerName; }
    public void setOrganizerName(String organizerName) { this.organizerName = organizerName; }

    public int getReservedSeats() { return reservedSeats; }
    public void setReservedSeats(int reservedSeats) { this.reservedSeats = reservedSeats; }

    // ----- Derived values used by the pages -----

    public int getAvailableSeats() {
        return Math.max(0, maxParticipants - reservedSeats);
    }

    public boolean isFree() {
        return price == null || price.signum() == 0;
    }

    /** "18/12/2026 20:00 – 23:00", or both full dates when the event spans several days. */
    public String getWhenLabel() {
        if (startAt == null || endAt == null) {
            return "";
        }
        if (startAt.toLocalDate().equals(endAt.toLocalDate())) {
            return startAt.format(DATE_TIME) + " – " + endAt.format(TIME);
        }
        return startAt.format(DATE_TIME) + " – " + endAt.format(DATE_TIME);
    }

    /** Values for <input type="datetime-local">. */
    public String getStartInput() { return startAt == null ? "" : startAt.format(INPUT); }
    public String getEndInput() { return endAt == null ? "" : endAt.format(INPUT); }
}
