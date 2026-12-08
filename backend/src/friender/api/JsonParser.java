package friender.api;

import friender.exception.InvalidInputException;

/** Small recursive-descent JSON reader for request bodies and AI responses. Numbers become Double. */
public class JsonParser {
    private final String s;
    private int i;

    private JsonParser(String s) {
        this.s = s;
    }

    public static Object parse(String text) throws InvalidInputException {
        JsonParser p = new JsonParser(text);
        p.ws();
        Object v = p.value();
        p.ws();
        if (p.i != p.s.length()) throw new InvalidInputException("bad_json");
        return v;
    }

    /** Parses text that must be an object; an empty body counts as {}. */
    public static JsonObject object(String text) throws InvalidInputException {
        if (text == null || text.isBlank()) return new JsonObject();
        if (parse(text) instanceof JsonObject o) return o;
        throw new InvalidInputException("bad_json");
    }

    private Object value() throws InvalidInputException {
        if (i >= s.length()) throw new InvalidInputException("bad_json");
        char c = s.charAt(i);
        if (c == '{') return object();
        if (c == '[') return array();
        if (c == '"') return string();
        if (s.startsWith("true", i)) { i += 4; return Boolean.TRUE; }
        if (s.startsWith("false", i)) { i += 5; return Boolean.FALSE; }
        if (s.startsWith("null", i)) { i += 4; return null; }
        return number();
    }

    private JsonObject object() throws InvalidInputException {
        JsonObject o = new JsonObject();
        i++;
        ws();
        if (peek() == '}') { i++; return o; }
        while (true) {
            ws();
            if (peek() != '"') throw new InvalidInputException("bad_json");
            String k = string();
            ws();
            expect(':');
            ws();
            o.put(k, value());
            ws();
            if (peek() == ',') { i++; continue; }
            expect('}');
            return o;
        }
    }

    private JsonArray array() throws InvalidInputException {
        JsonArray a = new JsonArray();
        i++;
        ws();
        if (peek() == ']') { i++; return a; }
        while (true) {
            ws();
            a.add(value());
            ws();
            if (peek() == ',') { i++; continue; }
            expect(']');
            return a;
        }
    }

    private String string() throws InvalidInputException {
        StringBuilder b = new StringBuilder();
        i++;
        while (i < s.length()) {
            char c = s.charAt(i++);
            if (c == '"') return b.toString();
            if (c != '\\') { b.append(c); continue; }
            if (i >= s.length()) break;
            char e = s.charAt(i++);
            switch (e) {
                case 'n' -> b.append('\n');
                case 't' -> b.append('\t');
                case 'r' -> b.append('\r');
                case 'b' -> b.append('\b');
                case 'f' -> b.append('\f');
                case 'u' -> {
                    if (i + 4 > s.length()) throw new InvalidInputException("bad_json");
                    b.append((char) Integer.parseInt(s.substring(i, i + 4), 16));
                    i += 4;
                }
                default -> b.append(e);
            }
        }
        throw new InvalidInputException("bad_json");
    }

    private Double number() throws InvalidInputException {
        int start = i;
        while (i < s.length() && "+-0123456789.eE".indexOf(s.charAt(i)) >= 0) i++;
        try {
            return Double.parseDouble(s.substring(start, i));
        } catch (NumberFormatException e) {
            throw new InvalidInputException("bad_json");
        }
    }

    private char peek() {
        return i < s.length() ? s.charAt(i) : '\0';
    }

    private void expect(char c) throws InvalidInputException {
        if (peek() != c) throw new InvalidInputException("bad_json");
        i++;
    }

    private void ws() {
        while (i < s.length() && Character.isWhitespace(s.charAt(i))) i++;
    }
}
