package dz.eventmaster.model;

public enum PaymentMethod {
    CASH("Cash"),
    CARD("Bank card"),
    CCP("CCP transfer"),
    BARIDIMOB("BaridiMob");

    private final String label;

    PaymentMethod(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    public static PaymentMethod parse(String text) {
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
