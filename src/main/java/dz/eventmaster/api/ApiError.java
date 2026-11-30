package dz.eventmaster.api;

/** Stops the request and answers with this HTTP status and message as {"error": "..."}. */
public class ApiError extends RuntimeException {

    private static final long serialVersionUID = 1L;

    private final int status;

    public ApiError(int status, String message) {
        super(message);
        this.status = status;
    }

    public int getStatus() {
        return status;
    }
}
