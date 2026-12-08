package friender.model;

import friender.data.Text;
import friender.exception.DataFileException;

/** A student's reveal photo, kept as a JPEG data URL so it fits in a text file. */
public class Photo {
    private final String userId;
    private final String dataUrl;

    public Photo(String userId, String dataUrl) {
        this.userId = userId;
        this.dataUrl = dataUrl;
    }

    public String getUserId() { return userId; }
    public String getDataUrl() { return dataUrl; }

    public String toLine() {
        return userId + "|" + dataUrl;
    }

    public static Photo fromLine(String line, int lineNo) throws DataFileException {
        String[] f = Text.fields(line);
        if (f.length != 2 || !f[1].startsWith("data:image/jpeg;base64,")) throw new DataFileException("photos.txt", lineNo, "not a JPEG data URL");
        return new Photo(f[0], f[1]);
    }
}
