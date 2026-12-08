package friender.exception;

/** The email is not on a listed student domain, so the person cannot sign up. */
public class InvalidEmailException extends FrienderException {
    public InvalidEmailException() {
        super("domain_not_allowed");
    }

    @Override
    public int status() {
        return 400;
    }
}
