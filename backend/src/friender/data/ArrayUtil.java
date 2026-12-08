package friender.data;

import java.lang.reflect.Array;

/** Plain-array helpers. Every list in Friender is a T[] plus an int counter; these grow and shrink them. */
public final class ArrayUtil {
    private ArrayUtil() {
    }

    /** Returns a copy twice as long, so one more element fits. */
    @SuppressWarnings("unchecked")
    public static <T> T[] grow(T[] a) {
        T[] bigger = (T[]) Array.newInstance(a.getClass().getComponentType(), Math.max(4, a.length * 2));
        System.arraycopy(a, 0, bigger, 0, a.length);
        return bigger;
    }

    /** Removes index i by shifting the rest left. The caller decrements its counter. */
    public static <T> void removeAt(T[] a, int count, int i) {
        System.arraycopy(a, i + 1, a, i, count - i - 1);
        a[count - 1] = null;
    }

    /** Copies a String[] with one more slot at the end holding s. */
    public static String[] append(String[] a, String s) {
        String[] out = new String[a.length + 1];
        System.arraycopy(a, 0, out, 0, a.length);
        out[a.length] = s;
        return out;
    }

    public static boolean contains(String[] a, String s) {
        for (String x : a) {
            if (s.equals(x)) return true;
        }
        return false;
    }
}
