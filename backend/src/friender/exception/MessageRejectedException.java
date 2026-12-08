package friender.exception;

/** A chat message was refused. The code is one of: empty, harassment, contact, blocked, rate. */
public class MessageRejectedException extends FrienderException {
    public MessageRejectedException(String reason) {
        super(reason);
    }

    @Override
    public int status() {
        return 422;
    }
}
