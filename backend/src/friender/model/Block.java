package friender.model;

import friender.data.Text;
import friender.exception.DataFileException;

/** "from" blocked "to". Either direction hides the two students from each other everywhere. */
public class Block {
    private final String from;
    private final String to;

    public Block(String from, String to) {
        this.from = from;
        this.to = to;
    }

    public String getFrom() { return from; }
    public String getTo() { return to; }

    public boolean between(String x, String y) {
        return (from.equals(x) && to.equals(y)) || (from.equals(y) && to.equals(x));
    }

    public String toLine() {
        return from + "|" + to;
    }

    public static Block fromLine(String line, int lineNo) throws DataFileException {
        String[] f = Text.fields(line);
        if (f.length != 2) throw new DataFileException("blocks.txt", lineNo, "expected 2 fields, found " + f.length);
        return new Block(f[0], f[1]);
    }
}
