package friender.api;

/** Writes JSON into a StringBuilder. Commas are tracked per nesting level in a plain boolean[]. */
public class JsonBuilder {
    private final StringBuilder b = new StringBuilder();
    private final boolean[] needComma = new boolean[64];
    private int depth;

    public JsonBuilder beginObject() {
        sep();
        b.append('{');
        needComma[++depth] = false;
        return this;
    }

    public JsonBuilder endObject() {
        depth--;
        b.append('}');
        return this;
    }

    public JsonBuilder beginArray() {
        sep();
        b.append('[');
        needComma[++depth] = false;
        return this;
    }

    public JsonBuilder endArray() {
        depth--;
        b.append(']');
        return this;
    }

    /** Writes "k": and leaves the next value to follow it. */
    public JsonBuilder key(String k) {
        sep();
        quote(k);
        b.append(':');
        needComma[depth] = false;
        return this;
    }

    public JsonBuilder value(String v) {
        sep();
        if (v == null) b.append("null");
        else quote(v);
        return this;
    }

    public JsonBuilder value(double v) {
        sep();
        if (Double.isNaN(v) || Double.isInfinite(v)) b.append("null");
        else if (v == Math.rint(v) && Math.abs(v) < 1e15) b.append((long) v);
        else b.append(v);
        return this;
    }

    public JsonBuilder value(boolean v) {
        sep();
        b.append(v);
        return this;
    }

    /** Inserts JSON that is already written, e.g. a schema constant or another builder's output. */
    public JsonBuilder raw(String json) {
        sep();
        b.append(json);
        return this;
    }

    public JsonBuilder field(String k, String v) { return key(k).value(v); }

    public JsonBuilder field(String k, double v) { return key(k).value(v); }

    public JsonBuilder field(String k, boolean v) { return key(k).value(v); }

    public JsonBuilder field(String k, String[] list) {
        key(k).beginArray();
        for (String s : list) value(s);
        return endArray();
    }

    private void sep() {
        if (depth > 0 && needComma[depth]) b.append(',');
        if (depth > 0) needComma[depth] = true;
    }

    private void quote(String s) {
        b.append('"');
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '"' -> b.append("\\\"");
                case '\\' -> b.append("\\\\");
                case '\n' -> b.append("\\n");
                case '\r' -> b.append("\\r");
                case '\t' -> b.append("\\t");
                default -> {
                    if (c < 0x20) b.append(String.format("\\u%04x", (int) c));
                    else b.append(c);
                }
            }
        }
        b.append('"');
    }

    @Override
    public String toString() {
        return b.toString();
    }
}
