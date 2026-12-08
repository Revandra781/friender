package friender.service;

import java.security.SecureRandom;

public final class Ids {
    private static final SecureRandom RNG = new SecureRandom();
    private static final String ALPHABET = "abcdefghijklmnopqrstuvwxyz0123456789";

    private Ids() {
    }

    /** Short random id for records, e.g. "k3x9q2ma". */
    public static String newId() {
        return random(8);
    }

    /** Long random session token; guessing one is not practical. */
    public static String newToken() {
        return random(32);
    }

    private static String random(int n) {
        StringBuilder b = new StringBuilder(n);
        for (int i = 0; i < n; i++) b.append(ALPHABET.charAt(RNG.nextInt(ALPHABET.length())));
        return b.toString();
    }
}
