package friender.model;

import friender.data.Text;
import friender.exception.DataFileException;

/** A student asked for their university to be added. A moderator approves or rejects it. */
public class UniRequest {
    private final String id;
    private final String uniName;
    private final String domain;
    private final long createdAt;
    private String status; // pending, approved or rejected

    public UniRequest(String id, String uniName, String domain, long createdAt, String status) {
        this.id = id;
        this.uniName = uniName;
        this.domain = domain;
        this.createdAt = createdAt;
        this.status = status;
    }

    public String getId() { return id; }
    public String getUniName() { return uniName; }
    public String getDomain() { return domain; }
    public long getCreatedAt() { return createdAt; }
    public String getStatus() { return status; }
    public void setStatus(String s) { status = s; }

    public String toLine() {
        return String.join("|", id, Text.escape(uniName), domain, Long.toString(createdAt), status);
    }

    public static UniRequest fromLine(String line, int lineNo) throws DataFileException {
        String[] f = Text.fields(line);
        if (f.length != 5) throw new DataFileException("requests.txt", lineNo, "expected 5 fields, found " + f.length);
        try {
            return new UniRequest(f[0], Text.unescape(f[1]), f[2], Long.parseLong(f[3]), f[4]);
        } catch (NumberFormatException e) {
            throw new DataFileException("requests.txt", lineNo, "bad time");
        }
    }
}
