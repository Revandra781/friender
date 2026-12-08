package friender.exception;

/** Too many connects today or messages this minute. */
public class RateLimitException extends FrienderException {
    public RateLimitException() {
        super("rate_limited");
    }

    @Override
    public int status() {
        return 429;
    }
}
