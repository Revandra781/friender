package friender.model;

import friender.data.Text;
import friender.exception.DataFileException;

/** A verified university student with a profile card. */
public class Student extends Account {
    public static final int NEW_ACCOUNT_DAYS = 7;

    // Fields are package-private so the line parser can fill them; services use the getters and setters.
    String universityId = "";
    boolean idVerified;
    long reverifyDue;
    boolean hasProfile;
    String nickname = "";
    String faculty = "";
    int year = 1;
    String[] lookingFor = new String[0];
    String prompt = "";
    String[] interests = new String[0];
    int palette;
    boolean unlimitedRange;
    boolean ownUniOnly;
    boolean allowPhotoReveal = true;
    boolean hideFaculty;
    // Already snapped to the ~500 m grid; NaN when the student never shared a location.
    double lat = Double.NaN;
    double lng = Double.NaN;

    public Student(String id, String email, long createdAt) {
        super(id, email, createdAt);
    }

    @Override
    public String role() {
        return "STUDENT";
    }

    @Override
    public boolean canModerate() {
        return false;
    }

    /** Stricter limits in the first week, when spam accounts do their damage. */
    public boolean isNew(long now) {
        return now - createdAt < NEW_ACCOUNT_DAYS * DAY_MS;
    }

    @Override
    public int connectsPerDay(long now) {
        return isNew(now) ? 30 : 100;
    }

    @Override
    public int messagesPerMinute(long now) {
        return isNew(now) ? 8 : 20;
    }

    /** Shown in discover only once verified, with a profile, and not suspended or banned. */
    public boolean isDiscoverable() {
        return idVerified && hasProfile && "active".equals(status);
    }

    public void setProfile(String nickname, String faculty, int year, String[] lookingFor, String prompt, String[] interests, int palette) {
        this.nickname = nickname;
        this.faculty = faculty;
        this.year = year;
        this.lookingFor = lookingFor;
        this.prompt = prompt;
        this.interests = interests;
        this.palette = palette;
        this.hasProfile = true;
    }

    public String getUniversityId() { return universityId; }
    public void setUniversityId(String v) { universityId = v; }
    public boolean isIdVerified() { return idVerified; }
    public void setIdVerified(boolean v) { idVerified = v; }
    public long getReverifyDue() { return reverifyDue; }
    public void setReverifyDue(long v) { reverifyDue = v; }
    public boolean hasProfile() { return hasProfile; }
    public String getNickname() { return nickname; }
    public String getFaculty() { return faculty; }
    public int getYear() { return year; }
    public String[] getLookingFor() { return lookingFor; }
    public String getPrompt() { return prompt; }
    public String[] getInterests() { return interests; }
    public int getPalette() { return palette; }
    public void setPalette(int v) { palette = v; }
    public boolean isUnlimitedRange() { return unlimitedRange; }
    public void setUnlimitedRange(boolean v) { unlimitedRange = v; }
    public boolean isOwnUniOnly() { return ownUniOnly; }
    public void setOwnUniOnly(boolean v) { ownUniOnly = v; }
    public boolean isAllowPhotoReveal() { return allowPhotoReveal; }
    public void setAllowPhotoReveal(boolean v) { allowPhotoReveal = v; }
    public boolean isHideFaculty() { return hideFaculty; }
    public void setHideFaculty(boolean v) { hideFaculty = v; }
    public double getLat() { return lat; }
    public double getLng() { return lng; }

    public void setLocation(double lat, double lng) {
        this.lat = lat;
        this.lng = lng;
    }

    @Override
    public String toLine() {
        return String.join("|",
                role(), id, Text.escape(email), Long.toString(createdAt), status, Boolean.toString(idVerified),
                Long.toString(reverifyDue), Boolean.toString(hasProfile), universityId, Text.escape(nickname),
                Text.escape(faculty), Integer.toString(year), Text.joinList(lookingFor), Text.escape(prompt),
                Text.joinList(interests), Integer.toString(palette), Boolean.toString(unlimitedRange),
                Boolean.toString(ownUniOnly), Boolean.toString(allowPhotoReveal), Boolean.toString(hideFaculty),
                Text.num(lat), Text.num(lng));
    }

    /** Fills a blank Student or Moderator from one accounts.txt line. */
    static Student parse(boolean moderator, String line, int lineNo) throws DataFileException {
        String[] f = Text.fields(line);
        if (f.length != 22) throw new DataFileException("accounts.txt", lineNo, "expected 22 fields, found " + f.length);
        try {
            Student s = moderator
                    ? new Moderator(f[1], Text.unescape(f[2]), Long.parseLong(f[3]))
                    : new Student(f[1], Text.unescape(f[2]), Long.parseLong(f[3]));
            s.status = f[4];
            s.idVerified = Boolean.parseBoolean(f[5]);
            s.reverifyDue = Long.parseLong(f[6]);
            s.hasProfile = Boolean.parseBoolean(f[7]);
            s.universityId = f[8];
            s.nickname = Text.unescape(f[9]);
            s.faculty = Text.unescape(f[10]);
            s.year = Integer.parseInt(f[11]);
            s.lookingFor = Text.splitList(f[12]);
            s.prompt = Text.unescape(f[13]);
            s.interests = Text.splitList(f[14]);
            s.palette = Integer.parseInt(f[15]);
            s.unlimitedRange = Boolean.parseBoolean(f[16]);
            s.ownUniOnly = Boolean.parseBoolean(f[17]);
            s.allowPhotoReveal = Boolean.parseBoolean(f[18]);
            s.hideFaculty = Boolean.parseBoolean(f[19]);
            s.lat = Text.parseNum(f[20]);
            s.lng = Text.parseNum(f[21]);
            return s;
        } catch (NumberFormatException e) {
            throw new DataFileException("accounts.txt", lineNo, "bad number: " + e.getMessage());
        }
    }
}
