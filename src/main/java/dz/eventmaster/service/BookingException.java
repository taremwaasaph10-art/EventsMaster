package dz.eventmaster.service;

/** A booking rule was broken. The message is written for the end user. */
public class BookingException extends Exception {

    private static final long serialVersionUID = 1L;

    public BookingException(String message) {
        super(message);
    }
}
