package dz.eventmaster.model;

public enum ReservationStatus {
    PENDING("Pending"),
    CONFIRMED("Confirmed"),
    DECLINED("Declined"),
    CANCELLED("Cancelled");

    private final String label;

    ReservationStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    /** Pending and confirmed reservations hold seats; declined and cancelled ones do not. */
    public boolean holdsSeats() {
        return this == PENDING || this == CONFIRMED;
    }

    /** Returns the matching status, or null when the text is not a valid status name. */
    public static ReservationStatus parse(String text) {
        if (text == null) {
            return null;
        }
        try {
            return valueOf(text.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
