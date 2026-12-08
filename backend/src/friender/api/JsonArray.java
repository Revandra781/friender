package friender.api;

/** A parsed JSON array: a plain Object[] and a counter. */
public class JsonArray {
    private Object[] items = new Object[8];
    private int size;

    void add(Object v) {
        if (size == items.length) {
            Object[] bigger = new Object[size * 2];
            System.arraycopy(items, 0, bigger, 0, size);
            items = bigger;
        }
        items[size++] = v;
    }

    public int size() {
        return size;
    }

    public Object get(int i) {
        return items[i];
    }
}
