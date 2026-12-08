package friender.model;

import friender.data.Text;
import friender.exception.DataFileException;

/** Two students who both pressed Connect. Chat and photo reveal happen inside a match. */
public class Match {
    private final String id;
    private final String a;
    private final String b;
    private final long createdAt;

    public Match(String id, String a, String b, long createdAt) {
        this.id = id;
        this.a = a;
        this.b = b;
        this.createdAt = createdAt;
    }

    public String getId() { return id; }
    public long getCreatedAt() { return createdAt; }

    public boolean includes(String userId) {
        return a.equals(userId) || b.equals(userId);
    }

    public String other(String userId) {
        return a.equals(userId) ? b : a;
    }

    public String toLine() {
        return String.join("|", id, a, b, Long.toString(createdAt));
    }

    public static Match fromLine(String line, int lineNo) throws DataFileException {
        String[] f = Text.fields(line);
        if (f.length != 4) throw new DataFileException("matches.txt", lineNo, "expected 4 fields, found " + f.length);
        try {
            return new Match(f[0], f[1], f[2], Long.parseLong(f[3]));
        } catch (NumberFormatException e) {
            throw new DataFileException("matches.txt", lineNo, "bad time");
        }
    }
}
