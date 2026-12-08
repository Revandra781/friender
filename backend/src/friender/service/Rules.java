package friender.service;

import friender.data.Database;
import friender.model.Card;
import friender.model.Student;
import friender.model.University;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Pure rules with no saving: email domains, location privacy, who may see whom, and discover order. */
public final class Rules {
    public static final double NEARBY_MAX_M = 5000;
    public static final double GRID_DEG = 0.0045; // ~500 m of latitude

    private static final Pattern EMAIL = Pattern.compile("^[^\\s@]+@([a-z0-9.-]+\\.[a-z]{2,})$", Pattern.CASE_INSENSITIVE);

    private Rules() {
    }

    /** The part after @, lower-cased, or null when the text is not an email. */
    public static String emailDomain(String email) {
        if (email == null) return null;
        Matcher m = EMAIL.matcher(email.trim());
        return m.matches() ? m.group(1).toLowerCase() : null;
    }

    public static University findUniversity(String email, Database db) {
        String d = emailDomain(email);
        return d == null ? null : db.universityForDomain(d);
    }

    /** Snaps a coordinate to the centre of its ~500 m grid cell, so the exact spot is never stored. */
    public static double[] roundLocation(double lat, double lng) {
        double rLat = (Math.floor(lat / GRID_DEG) + 0.5) * GRID_DEG;
        double lngStep = GRID_DEG / Math.cos(Math.toRadians(rLat));
        double rLng = (Math.floor(lng / lngStep) + 0.5) * lngStep;
        return new double[]{round5(rLat), round5(rLng)};
    }

    private static double round5(double v) {
        return Math.round(v * 100000) / 100000.0;
    }

    /** Great-circle distance in metres. */
    public static double distanceM(double aLat, double aLng, double bLat, double bLng) {
        double r = 6371000;
        double dLat = Math.toRadians(bLat - aLat);
        double dLng = Math.toRadians(bLng - aLng);
        double h = Math.pow(Math.sin(dLat / 2), 2)
                + Math.cos(Math.toRadians(aLat)) * Math.cos(Math.toRadians(bLat)) * Math.pow(Math.sin(dLng / 2), 2);
        return 2 * r * Math.asin(Math.sqrt(h));
    }

    /** 0 means "under 500 m"; otherwise the distance to the nearest 0.5 km. */
    public static double roundDistanceKm(double m) {
        if (m < 500) return 0;
        return Math.max(0.5, Math.round(m / 500) / 2.0);
    }

    /** A student's shared location, or their campus snapped to the grid if they never shared one. */
    public static double[] whereIs(Student s, Database db) {
        if (!Double.isNaN(s.getLat()) && !Double.isNaN(s.getLng())) return new double[]{s.getLat(), s.getLng()};
        University u = db.findUniversity(s.getUniversityId());
        return roundLocation(u.getLat(), u.getLng());
    }

    public static double distanceBetween(Student a, Student b, Database db) {
        double[] p = whereIs(a, db);
        double[] q = whereIs(b, db);
        return distanceM(p[0], p[1], q[0], q[1]);
    }

    /**
     * Distance in metres when viewer may see target, or -1 when not. Encodes every visibility rule:
     * blocks, suspension, own-uni-only, the distance slider, and the unlimited-range handshake.
     */
    public static double canSee(Student viewer, Student target, DiscoverOptions o, Database db) {
        if (viewer.getId().equals(target.getId())) return -1;
        if (!target.isDiscoverable()) return -1;
        if (db.isBlocked(viewer.getId(), target.getId())) return -1;
        if (target.isOwnUniOnly() && !target.getUniversityId().equals(viewer.getUniversityId())) return -1;
        double meters = distanceBetween(viewer, target, db);
        if (!o.unlimited) return meters <= Math.min(o.radiusM, NEARBY_MAX_M) ? meters : -1;
        // Far away only works when both sides opted in.
        if (meters > NEARBY_MAX_M && !target.isUnlimitedRange()) return -1;
        University tu = db.findUniversity(target.getUniversityId());
        if (!o.state.isEmpty() && !tu.getState().equals(o.state)) return -1;
        if (!o.universityId.isEmpty() && !target.getUniversityId().equals(o.universityId)) return -1;
        return meters;
    }

    public static Card toCard(Student viewer, Student target, double meters, Database db) {
        String[] mine = viewer.getInterests();
        String[] theirs = target.getInterests();
        int n = 0;
        String[] shared = new String[theirs.length];
        for (String t : theirs) {
            for (String m : mine) {
                if (t.equals(m)) {
                    shared[n++] = t;
                    break;
                }
            }
        }
        String[] exact = new String[n];
        System.arraycopy(shared, 0, exact, 0, n);
        return new Card(target, db.findUniversity(target.getUniversityId()), exact, meters,
                meters <= NEARBY_MAX_M ? roundDistanceKm(meters) : Double.NaN,
                target.getUniversityId().equals(viewer.getUniversityId()));
    }

    /** Everyone viewer may see and has not swiped on yet, best first. */
    public static Card[] discover(Student viewer, DiscoverOptions o, Database db) {
        Card[] cards = new Card[db.getAccountCount()];
        int count = 0;
        for (int i = 0; i < db.getAccountCount(); i++) {
            if (!(db.getAccounts()[i] instanceof Student t)) continue;
            if (db.hasSwiped(viewer.getId(), t.getId())) continue;
            double m = canSee(viewer, t, o, db);
            if (m >= 0 && o.wants(t)) cards[count++] = toCard(viewer, t, m, db);
        }
        String myState = db.findUniversity(viewer.getUniversityId()).getState();
        // Insertion sort: the list is small and this keeps the order rule in one readable place.
        for (int i = 1; i < count; i++) {
            Card c = cards[i];
            int j = i - 1;
            while (j >= 0 && before(c, cards[j], o.unlimited, myState)) {
                cards[j + 1] = cards[j];
                j--;
            }
            cards[j + 1] = c;
        }
        Card[] exact = new Card[count];
        System.arraycopy(cards, 0, exact, 0, count);
        return exact;
    }

    /** More shared interests first; with unlimited range, your own state next; then nearest. */
    static boolean before(Card x, Card y, boolean unlimited, String myState) {
        if (x.shared.length != y.shared.length) return x.shared.length > y.shared.length;
        if (unlimited) {
            boolean xs = x.uni.getState().equals(myState);
            boolean ys = y.uni.getState().equals(myState);
            if (xs != ys) return xs;
        }
        return x.meters < y.meters;
    }

    private static final String[] ADJ = {"Quiet", "Sunny", "Lazy", "Brave", "Curious", "Sleepy", "Mellow", "Swift", "Gentle",
            "Wandering", "Cosmic", "Spicy", "Humble", "Clever", "Breezy", "Lucky"};
    private static final String[] NOUN = {"Comet", "Durian", "Kopi", "Hornbill", "Monsoon", "Lantern", "Pebble", "Otter",
            "Rambutan", "Firefly", "Teh Tarik", "Orbit", "Mango", "Tapir", "Cloud", "Satay"};

    public static String randomNickname() {
        return ADJ[(int) (Math.random() * ADJ.length)] + " " + NOUN[(int) (Math.random() * NOUN.length)];
    }
}
