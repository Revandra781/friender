package friender.exception;

/** No record with this id. */
public class NotFoundException extends FrienderException {
    public NotFoundException(String code) {
        super(code);
    }

    @Override
    public int status() {
        return 404;
    }
}
