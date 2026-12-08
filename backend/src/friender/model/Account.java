package friender.model;

import friender.exception.DataFileException;

/**
 * Anyone who can sign in. Subclasses decide the role, what the account may do,
 * and how fast it may connect and message.
 */
public abstract class Account {
    public static final long DAY_MS = 24L * 60 * 60 * 1000;

    protected final String id;
    protected final String email;
    protected final long createdAt;
    protected String status = "active"; // active, suspended or banned

    protected Account(String id, String email, long createdAt) {
        this.id = id;
        this.email = email;
        this.createdAt = createdAt;
    }

    public String getId() { return id; }

    public String getEmail() { return email; }

    public long getCreatedAt() { return createdAt; }

    public String getStatus() { return status; }

    public void setStatus(String status) { this.status = status; }

    /** Name written in the first field of accounts.txt. */
    public abstract String role();

    /** True when the account may open the moderation screen. */
    public abstract boolean canModerate();

    public abstract int connectsPerDay(long now);

    public abstract int messagesPerMinute(long now);

    /** One line of accounts.txt. */
    public abstract String toLine();

    /** Reads one accounts.txt line, building the subclass named in its first field. */
    public static Account fromLine(String line, int lineNo) throws DataFileException {
        String type = line.substring(0, Math.max(0, line.indexOf('|')));
        return switch (type) {
            case "STUDENT" -> Student.parse(false, line, lineNo);
            case "MODERATOR" -> Student.parse(true, line, lineNo);
            default -> throw new DataFileException("accounts.txt", lineNo, "unknown account type '" + type + "'");
        };
    }
}
