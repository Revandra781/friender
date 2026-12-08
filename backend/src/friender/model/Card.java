package friender.model;

/**
 * What one student may see about another. Built fresh for each viewer:
 * no email, no exact location, faculty only if not hidden.
 */
public class Card {
    public final Student target;
    public final University uni;
    public final String[] shared;   // interests the viewer also has
    public final double meters;     // used for sorting only, never sent
    public final double distanceKm; // NaN when shown by university and state only
    public final boolean sameUni;

    public Card(Student target, University uni, String[] shared, double meters, double distanceKm, boolean sameUni) {
        this.target = target;
        this.uni = uni;
        this.shared = shared;
        this.meters = meters;
        this.distanceKm = distanceKm;
        this.sameUni = sameUni;
    }
}
