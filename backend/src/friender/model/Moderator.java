package friender.model;

/**
 * A student volunteer who also reviews reports, sets account status and approves universities.
 * Moderators are trusted, so the new-account limits do not apply to them.
 */
public class Moderator extends Student {
    public Moderator(String id, String email, long createdAt) {
        super(id, email, createdAt);
    }

    @Override
    public String role() {
        return "MODERATOR";
    }

    @Override
    public boolean canModerate() {
        return true;
    }

    @Override
    public int connectsPerDay(long now) {
        return 100;
    }

    @Override
    public int messagesPerMinute(long now) {
        return 20;
    }
}
