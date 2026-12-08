package friender.model;

import friender.data.Text;
import friender.exception.DataFileException;

public class Message {
    private final String id;
    private final String matchId;
    private final String sender;
    private final long createdAt;
    private final String body;

    public Message(String id, String matchId, String sender, long createdAt, String body) {
        this.id = id;
        this.matchId = matchId;
        this.sender = sender;
        this.createdAt = createdAt;
        this.body = body;
    }

    public String getId() { return id; }
    public String getMatchId() { return matchId; }
    public String getSender() { return sender; }
    public long getCreatedAt() { return createdAt; }
    public String getBody() { return body; }

    public String toLine() {
        return String.join("|", id, matchId, sender, Long.toString(createdAt), Text.escape(body));
    }

    public static Message fromLine(String line, int lineNo) throws DataFileException {
        String[] f = Text.fields(line);
        if (f.length != 5) throw new DataFileException("messages.txt", lineNo, "expected 5 fields, found " + f.length);
        try {
            return new Message(f[0], f[1], f[2], Long.parseLong(f[3]), Text.unescape(f[4]));
        } catch (NumberFormatException e) {
            throw new DataFileException("messages.txt", lineNo, "bad time");
        }
    }
}
