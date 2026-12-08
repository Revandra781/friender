package friender.exception;

/** A line in a data .txt file cannot be read. The loader skips that line and keeps going. */
public class DataFileException extends Exception {
    public DataFileException(String file, int lineNo, String why) {
        super(file + " line " + lineNo + ": " + why);
    }
}
