package friender.exception;

/** The target student is blocked, suspended, out of range or hidden by their settings. */
public class NotVisibleException extends FrienderException {
    public NotVisibleException() {
        super("not_visible");
    }

    @Override
    public int status() {
        return 403;
    }
}
