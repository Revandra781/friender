package friender.model;

import friender.data.Text;
import friender.exception.DataFileException;

/** userId agreed to swap photos in matchId. Photos show only once both sides agree. */
public class Consent {
    private final String matchId;
    private final String userId;

    public Consent(String matchId, String userId) {
        this.matchId = matchId;
        this.userId = userId;
    }

    public String getMatchId() { return matchId; }
    public String getUserId() { return userId; }

    public String toLine() {
        return matchId + "|" + userId;
    }

    public static Consent fromLine(String line, int lineNo) throws DataFileException {
        String[] f = Text.fields(line);
        if (f.length != 2) throw new DataFileException("consents.txt", lineNo, "expected 2 fields, found " + f.length);
        return new Consent(f[0], f[1]);
    }
}
