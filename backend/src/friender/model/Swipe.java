package friender.model;

import friender.data.Text;
import friender.exception.DataFileException;

/** One decision on a card: "connect" or "pass". Two connects in both directions make a match. */
public class Swipe {
    private final String from;
    private final String to;
    private final String action;
    private final long at;

    public Swipe(String from, String to, String action, long at) {
        this.from = from;
        this.to = to;
        this.action = action;
        this.at = at;
    }

    public String getFrom() { return from; }
    public String getTo() { return to; }
    public String getAction() { return action; }
    public long getAt() { return at; }

    public boolean isConnect() {
        return "connect".equals(action);
    }

    public String toLine() {
        return String.join("|", from, to, action, Long.toString(at));
    }

    public static Swipe fromLine(String line, int lineNo) throws DataFileException {
        String[] f = Text.fields(line);
        if (f.length != 4) throw new DataFileException("swipes.txt", lineNo, "expected 4 fields, found " + f.length);
        try {
            return new Swipe(f[0], f[1], f[2], Long.parseLong(f[3]));
        } catch (NumberFormatException e) {
            throw new DataFileException("swipes.txt", lineNo, "bad time");
        }
    }
}
