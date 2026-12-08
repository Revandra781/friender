package friender.exception;

/** Signed in, but this account may not do this (not a moderator, photo reveal turned off, not your match). */
public class NotAllowedException extends FrienderException {
    public NotAllowedException(String code) {
        super(code);
    }

    @Override
    public int status() {
        return 403;
    }
}
