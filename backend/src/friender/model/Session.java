package friender.model;

import friender.data.Text;
import friender.exception.DataFileException;

/** A signed-in browser. The token travels in an HttpOnly cookie. */
public class Session {
    private final String token;
    private final String accountId;
    private final long createdAt;

    public Session(String token, String accountId, long createdAt) {
        this.token = token;
        this.accountId = accountId;
        this.createdAt = createdAt;
    }

    public String getToken() { return token; }
    public String getAccountId() { return accountId; }
    public long getCreatedAt() { return createdAt; }

    public String toLine() {
        return String.join("|", token, accountId, Long.toString(createdAt));
    }

    public static Session fromLine(String line, int lineNo) throws DataFileException {
        String[] f = Text.fields(line);
        if (f.length != 3) throw new DataFileException("sessions.txt", lineNo, "expected 3 fields, found " + f.length);
        try {
            return new Session(f[0], f[1], Long.parseLong(f[2]));
        } catch (NumberFormatException e) {
            throw new DataFileException("sessions.txt", lineNo, "bad time");
        }
    }
}
