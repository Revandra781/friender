package friender.model;

import friender.data.Text;
import friender.exception.DataFileException;

/** One interest chip, with its English and Bahasa Melayu label. */
public class Interest {
    private final String id;
    private final String en;
    private final String ms;

    public Interest(String id, String en, String ms) {
        this.id = id;
        this.en = en;
        this.ms = ms;
    }

    public String getId() { return id; }

    public String label(String lang) {
        return "ms".equals(lang) ? ms : en;
    }

    public String toLine() {
        return String.join("|", id, Text.escape(en), Text.escape(ms));
    }

    public static Interest fromLine(String line, int lineNo) throws DataFileException {
        String[] f = Text.fields(line);
        if (f.length != 3) throw new DataFileException("interests.txt", lineNo, "expected 3 fields, found " + f.length);
        return new Interest(f[0], Text.unescape(f[1]), Text.unescape(f[2]));
    }
}
