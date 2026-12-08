package friender.exception;

/** A form value breaks a rule, e.g. a nickname that is too short or an unknown interest. */
public class InvalidInputException extends FrienderException {
    public InvalidInputException(String code) {
        super(code);
    }

    @Override
    public int status() {
        return 400;
    }
}
