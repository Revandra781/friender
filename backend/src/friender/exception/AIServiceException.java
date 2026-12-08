package friender.exception;

/**
 * The AI could not answer: no key in config.txt, no internet, the service refused or failed.
 * Callers catch it, show the user a clear fallback message, and the rest of the app keeps working.
 */
public class AIServiceException extends FrienderException {
    private final String userMessage;

    public AIServiceException(String userMessage) {
        super("ai_unavailable");
        this.userMessage = userMessage;
    }

    /** Plain-English reason, safe to show to the user. */
    public String getUserMessage() {
        return userMessage;
    }

    @Override
    public int status() {
        return 503;
    }
}
