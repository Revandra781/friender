package friender.exception;

/** Wrong, expired or over-tried verification code. */
public class InvalidCodeException extends FrienderException {
    public InvalidCodeException(String code) {
        super(code);
    }

    @Override
    public int status() {
        return 400;
    }
}
