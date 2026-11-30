package dz.eventmaster.model;

public enum Role {
    ADMIN("Administrator"),
    ORGANIZER("Organizer"),
    PARTICIPANT("Participant");

    private final String label;

    Role(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    /** Returns the matching role, or null when the text is not a valid role name. */
    public static Role parse(String text) {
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
