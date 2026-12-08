package friender.exception;

/** Parent of every rule violation the API reports: a short code for the frontend and an HTTP status. */
public abstract class FrienderException extends Exception {
    protected FrienderException(String code) {
        super(code);
    }

    public String code() {
        return getMessage();
    }

    public abstract int status();
}
