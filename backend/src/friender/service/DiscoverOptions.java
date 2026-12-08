package friender.service;

import friender.data.ArrayUtil;
import friender.model.Student;

/** The filters on the Discover screen. An empty state, universityId, interest or lookingFor means "any". */
public class DiscoverOptions {
    public final double radiusM;
    public final boolean unlimited;
    public final String state;
    public final String universityId;
    public final String interest;
    public final String lookingFor;

    public DiscoverOptions(double radiusM, boolean unlimited, String state, String universityId) {
        this(radiusM, unlimited, state, universityId, "", "");
    }

    public DiscoverOptions(double radiusM, boolean unlimited, String state, String universityId, String interest, String lookingFor) {
        this.radiusM = radiusM;
        this.unlimited = unlimited;
        this.state = state == null ? "" : state;
        this.universityId = universityId == null ? "" : universityId;
        this.interest = interest == null ? "" : interest;
        this.lookingFor = lookingFor == null ? "" : lookingFor;
    }

    /** True when the student has the chosen interest and "looking for" (each one only if chosen). */
    public boolean wants(Student s) {
        return (interest.isEmpty() || ArrayUtil.contains(s.getInterests(), interest))
                && (lookingFor.isEmpty() || ArrayUtil.contains(s.getLookingFor(), lookingFor));
    }
}
