package friender.model;

import friender.data.Text;
import friender.exception.DataFileException;

public class Report {
    public static final String[] REASONS = {"harassment", "spam", "fake", "underage", "unsafe", "other"};

    private final String id;
    private final String reporter;
    private final String reported;
    private final String reason;
    private final long createdAt;
    private String status; // open or resolved
    private final String details;

    public Report(String id, String reporter, String reported, String reason, long createdAt, String status, String details) {
        this.id = id;
        this.reporter = reporter;
        this.reported = reported;
        this.reason = reason;
        this.createdAt = createdAt;
        this.status = status;
        this.details = details;
    }

    public String getId() { return id; }
    public String getReporter() { return reporter; }
    public String getReported() { return reported; }
    public String getReason() { return reason; }
    public long getCreatedAt() { return createdAt; }
    public String getStatus() { return status; }
    public String getDetails() { return details; }

    public void resolve() {
        status = "resolved";
    }

    public String toLine() {
        return String.join("|", id, reporter, reported, reason, Long.toString(createdAt), status, Text.escape(details));
    }

    public static Report fromLine(String line, int lineNo) throws DataFileException {
        String[] f = Text.fields(line);
        if (f.length != 7) throw new DataFileException("reports.txt", lineNo, "expected 7 fields, found " + f.length);
        try {
            return new Report(f[0], f[1], f[2], f[3], Long.parseLong(f[4]), f[5], Text.unescape(f[6]));
        } catch (NumberFormatException e) {
            throw new DataFileException("reports.txt", lineNo, "bad time");
        }
    }
}
