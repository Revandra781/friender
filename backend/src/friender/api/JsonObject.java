package friender.api;

/** A parsed JSON object, stored as two parallel arrays with a counter. */
public class JsonObject {
    private String[] keys = new String[8];
    private Object[] values = new Object[8];
    private int size;

    void put(String k, Object v) {
        if (size == keys.length) {
            String[] k2 = new String[size * 2];
            Object[] v2 = new Object[size * 2];
            System.arraycopy(keys, 0, k2, 0, size);
            System.arraycopy(values, 0, v2, 0, size);
            keys = k2;
            values = v2;
        }
        keys[size] = k;
        values[size++] = v;
    }

    public Object get(String k) {
        for (int i = 0; i < size; i++) {
            if (keys[i].equals(k)) return values[i];
        }
        return null;
    }

    public boolean has(String k) {
        for (int i = 0; i < size; i++) {
            if (keys[i].equals(k)) return true;
        }
        return false;
    }

    public String str(String k) {
        Object v = get(k);
        return v instanceof String s ? s : "";
    }

    public double num(String k, double fallback) {
        Object v = get(k);
        return v instanceof Double d ? d : fallback;
    }

    public boolean bool(String k) {
        return Boolean.TRUE.equals(get(k));
    }

    public JsonObject obj(String k) {
        Object v = get(k);
        return v instanceof JsonObject o ? o : new JsonObject();
    }

    public JsonArray arr(String k) {
        Object v = get(k);
        return v instanceof JsonArray a ? a : new JsonArray();
    }

    /** The string items of an array field; anything else in it is dropped. */
    public String[] strings(String k) {
        JsonArray a = arr(k);
        int n = 0;
        for (int i = 0; i < a.size(); i++) {
            if (a.get(i) instanceof String) n++;
        }
        String[] out = new String[n];
        n = 0;
        for (int i = 0; i < a.size(); i++) {
            if (a.get(i) instanceof String s) out[n++] = s;
        }
        return out;
    }
}
