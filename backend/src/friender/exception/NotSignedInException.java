package friender.exception;

/** The request has no valid session cookie. */
public class NotSignedInException extends FrienderException {
    public NotSignedInException() {
        super("unauthorised");
    }

    @Override
    public int status() {
        return 401;
    }
}
