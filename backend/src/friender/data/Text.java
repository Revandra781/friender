package friender.data;

/**
 * Line format used by every data file: fields separated by '|', list items by ';'.
 * Free text is escaped so a '|', ';' or newline typed by a student cannot break a line.
 */
public final class Text {
    private Text() {
    }

    public static String escape(String s) {
        if (s == null) return "";
        StringBuilder b = new StringBuilder(s.length());
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '\\' -> b.append("\\\\");
                case '|' -> b.append("\\p");
                case ';' -> b.append("\\s");
                case '\n' -> b.append("\\n");
                case '\r' -> { }
                default -> b.append(c);
            }
        }
        return b.toString();
    }

    public static String unescape(String s) {
        StringBuilder b = new StringBuilder(s.length());
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c != '\\' || i + 1 == s.length()) {
                b.append(c);
                continue;
            }
            char n = s.charAt(++i);
            b.append(switch (n) {
                case 'p' -> '|';
                case 's' -> ';';
                case 'n' -> '\n';
                default -> n;
            });
        }
        return b.toString();
    }

    /** Splits a line into its fields. Escaped text never contains a raw '|'. */
    public static String[] fields(String line) {
        return line.split("\\|", -1);
    }

    public static String joinList(String[] items) {
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < items.length; i++) {
            if (i > 0) b.append(';');
            b.append(escape(items[i]));
        }
        return b.toString();
    }

    public static String[] splitList(String field) {
        if (field.isEmpty()) return new String[0];
        String[] raw = field.split(";", -1);
        for (int i = 0; i < raw.length; i++) raw[i] = unescape(raw[i]);
        return raw;
    }

    /** Empty field means "no value" for coordinates. */
    public static String num(double d) {
        return Double.isNaN(d) ? "" : Double.toString(d);
    }

    public static double parseNum(String s) {
        return s.isEmpty() ? Double.NaN : Double.parseDouble(s);
    }
}
