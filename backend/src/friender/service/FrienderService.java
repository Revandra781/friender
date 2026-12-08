package friender.service;

import friender.data.ArrayUtil;
import friender.data.Database;
import friender.exception.*;
import friender.model.*;

import java.io.IOException;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Every feature of Friender as one method, with its business rules. The HTTP layer only parses
 * requests and calls these. Methods are synchronized so two requests never change the arrays at once.
 */
public class FrienderService {
    /** Demo build: no email is sent, every verification code is this one. */
    public static final String DEMO_CODE = "246810";
    public static final long CODE_TTL_MS = 10 * 60 * 1000;
    public static final int CODE_MAX_TRIES = 5;
    public static final int AUTO_SUSPEND_REPORTERS = 3;
    public static final long REPORT_WINDOW_MS = 30 * Account.DAY_MS;
    public static final long REVERIFY_EVERY_MS = 365 * Account.DAY_MS;
    public static final String[] LOOKING_FOR = {"study", "sports", "hackathon", "talk", "explore", "gym", "music"};
    public static final String[] STATUSES = {"active", "suspended", "banned"};

    /** A code waiting to be typed in. Kept in memory only: a restart simply asks for a new code. */
    private static class PendingCode {
        final String email;
        final String code;
        final long expiresAt;
        int tries;

        PendingCode(String email, String code, long expiresAt) {
            this.email = email;
            this.code = code;
            this.expiresAt = expiresAt;
        }
    }

    private final Database db;
    private final ChatFilter filter = new ChatFilter();
    private PendingCode[] codes = new PendingCode[8];
    private int codeCount;

    public FrienderService(Database db) {
        this.db = db;
    }

    public Database db() {
        return db;
    }

    private void persist() throws IOException {
        db.save();
    }

    private static long now() {
        return System.currentTimeMillis();
    }

    // ---- sign-in ----

    public synchronized Account accountFor(String token) {
        if (token == null) return null;
        Session s = db.findSession(token);
        return s == null ? null : db.findAccount(s.getAccountId());
    }

    public synchronized Student requireStudent(String token) throws NotSignedInException {
        if (accountFor(token) instanceof Student s) return s;
        throw new NotSignedInException();
    }

    /** Polymorphic check: only subclasses that answer canModerate() == true get through. */
    public synchronized Student requireModerator(String token) throws FrienderException {
        Student s = requireStudent(token);
        if (!s.canModerate()) throw new NotAllowedException("admin_only");
        return s;
    }

    public synchronized University matchUniversity(String email) {
        return Rules.findUniversity(email, db);
    }

    public synchronized void requestUniversity(String uniName, String domain) throws FrienderException, IOException {
        String name = uniName == null ? "" : uniName.trim();
        if (name.length() < 3 || name.length() > 100) throw new InvalidInputException("bad_name");
        String d = Rules.emailDomain("x@" + (domain == null ? "" : domain.trim()));
        if (d == null) throw new InvalidInputException("bad_domain");
        db.addRequest(new UniRequest(Ids.newId(), name, d, now(), "pending"));
        persist();
    }

    public synchronized void sendCode(String email) throws FrienderException {
        if (Rules.findUniversity(email, db) == null) throw new InvalidEmailException();
        String e = email.trim().toLowerCase();
        Account existing = db.findAccountByEmail(e);
        if (existing != null && "banned".equals(existing.getStatus())) throw new NotAllowedException("banned");
        removeCode(e);
        if (codeCount == codes.length) codes = ArrayUtil.grow(codes);
        codes[codeCount++] = new PendingCode(e, DEMO_CODE, now() + CODE_TTL_MS);
        System.out.println("[mail] verification code for " + e + ": " + DEMO_CODE);
    }

    /** Checks the code and returns a new session token. Creates the account on first sign-in. */
    public synchronized String verifyCode(String email, String code) throws FrienderException, IOException {
        String e = email == null ? "" : email.trim().toLowerCase();
        PendingCode p = findCode(e);
        if (p == null) throw new InvalidCodeException("no_code");
        if (now() > p.expiresAt) {
            removeCode(e);
            throw new InvalidCodeException("code_expired");
        }
        if (p.tries >= CODE_MAX_TRIES) throw new InvalidCodeException("too_many_tries");
        if (!p.code.equals(code == null ? "" : code.trim())) {
            p.tries++;
            throw new InvalidCodeException("bad_code");
        }
        removeCode(e);

        Account a = db.findAccountByEmail(e);
        if (a == null) {
            Student s = new Student(Ids.newId(), e, now());
            s.setUniversityId(Rules.findUniversity(e, db).getId());
            db.addAccount(s);
            a = s;
        }
        if (a instanceof Student s) s.setReverifyDue(now() + REVERIFY_EVERY_MS);
        String token = Ids.newToken();
        db.addSession(new Session(token, a.getId(), now()));
        persist();
        return token;
    }

    private PendingCode findCode(String email) {
        for (int i = 0; i < codeCount; i++) {
            if (codes[i].email.equals(email)) return codes[i];
        }
        return null;
    }

    private void removeCode(String email) {
        for (int i = 0; i < codeCount; i++) {
            if (codes[i].email.equals(email)) {
                ArrayUtil.removeAt(codes, codeCount, i);
                codeCount--;
                return;
            }
        }
    }

    /** Demo build: the ID check passes at once. A real build would wait for the provider's webhook. */
    public synchronized void startIdVerification(Student s) throws IOException {
        s.setIdVerified(true);
        persist();
    }

    public synchronized void signOut(String token) throws IOException {
        if (token == null) return;
        db.removeSession(token);
        persist();
    }

    public synchronized void deleteAccount(Student s) throws IOException {
        db.deleteAccount(s.getId());
        persist();
    }

    // ---- profile and settings ----

    /** Checks every field, then saves the profile card. */
    public synchronized void saveProfile(Student s, String nickname, String faculty, int year, String[] looking,
                                         String prompt, String[] interests, int palette) throws FrienderException, IOException {
        if (!s.isIdVerified()) throw new NotAllowedException("id_not_verified");
        nickname = nickname == null ? "" : nickname.trim();
        if (nickname.length() < 3 || nickname.length() > 30) throw new InvalidInputException("bad_nickname");
        faculty = faculty == null ? "" : faculty.trim();
        if (faculty.length() < 2 || faculty.length() > 80) throw new InvalidInputException("bad_faculty");
        if (year < 1 || year > 7) throw new InvalidInputException("bad_year");
        if (looking.length == 0) throw new InvalidInputException("bad_looking_for");
        for (String l : looking) {
            if (!ArrayUtil.contains(LOOKING_FOR, l)) throw new InvalidInputException("bad_looking_for");
        }
        prompt = prompt == null ? "" : prompt.trim();
        if (prompt.length() < 10 || prompt.length() > 200) throw new InvalidInputException("bad_prompt");
        if (interests.length < 3 || interests.length > 15) throw new InvalidInputException("bad_interests");
        for (String i : interests) {
            if (db.findInterest(i) == null) throw new InvalidInputException("bad_interests");
        }
        if (palette < 0 || palette > 6) throw new InvalidInputException("bad_palette");
        s.setProfile(nickname, faculty, year, looking, prompt, interests, palette);
        persist();
    }

    public static final String[] SETTINGS = {"unlimitedRange", "ownUniOnly", "allowPhotoReveal", "hideFaculty"};

    /** Turns one privacy switch on or off. */
    public synchronized void setSetting(Student s, String name, boolean on) throws FrienderException, IOException {
        switch (name) {
            case "unlimitedRange" -> s.setUnlimitedRange(on);
            case "ownUniOnly" -> s.setOwnUniOnly(on);
            case "allowPhotoReveal" -> s.setAllowPhotoReveal(on);
            case "hideFaculty" -> s.setHideFaculty(on);
            default -> throw new InvalidInputException("bad_setting");
        }
        persist();
    }

    /** The exact point is snapped to the ~500 m grid here, before it is stored. */
    public synchronized void setLocation(Student s, double lat, double lng) throws FrienderException, IOException {
        if (Double.isNaN(lat) || Double.isNaN(lng) || lat < -90 || lat > 90 || lng < -180 || lng > 180) {
            throw new InvalidInputException("bad_location");
        }
        double[] r = Rules.roundLocation(lat, lng);
        s.setLocation(r[0], r[1]);
        persist();
    }

    // ---- discover and matching ----

    public synchronized Card[] discover(Student s, DiscoverOptions o) throws FrienderException {
        if (!s.hasProfile()) throw new NotAllowedException("no_profile");
        return Rules.discover(s, o, db);
    }

    /** Records a swipe. Returns the new match when both sides pressed Connect, otherwise null. */
    public synchronized Match swipe(Student s, String targetId, String action) throws FrienderException, IOException {
        if (!"connect".equals(action) && !"pass".equals(action)) throw new InvalidInputException("bad_action");
        if ("connect".equals(action) && db.connectsSince(s.getId(), now() - Account.DAY_MS) >= s.connectsPerDay(now())) {
            throw new RateLimitException();
        }
        Student target = db.findStudent(targetId);
        if (target == null) throw new NotVisibleException();
        if (Rules.canSee(s, target, new DiscoverOptions(Rules.NEARBY_MAX_M, s.isUnlimitedRange(), "", ""), db) < 0) {
            throw new NotVisibleException();
        }
        if (db.hasSwiped(s.getId(), targetId)) throw new InvalidInputException("already_swiped");
        db.addSwipe(new Swipe(s.getId(), targetId, action, now()));
        Match created = null;
        if ("connect".equals(action) && db.hasConnected(targetId, s.getId()) && db.matchBetween(s.getId(), targetId) == null) {
            created = new Match(Ids.newId(), s.getId(), targetId, now());
            db.addMatch(created);
        }
        persist();
        return created;
    }

    /** Your matches, most recent activity first. Blocked people drop out. */
    public synchronized Match[] matches(Student s) {
        Match[] out = new Match[db.getMatchCount()];
        long[] activity = new long[db.getMatchCount()];
        int n = 0;
        for (int i = 0; i < db.getMatchCount(); i++) {
            Match m = db.getMatches()[i];
            if (!m.includes(s.getId()) || db.isBlocked(s.getId(), m.other(s.getId()))) continue;
            if (db.findStudent(m.other(s.getId())) == null) continue;
            Message last = db.lastMessage(m.getId());
            long t = last == null ? m.getCreatedAt() : last.getCreatedAt();
            int j = n - 1;
            while (j >= 0 && activity[j] < t) {
                out[j + 1] = out[j];
                activity[j + 1] = activity[j];
                j--;
            }
            out[j + 1] = m;
            activity[j + 1] = t;
            n++;
        }
        Match[] exact = new Match[n];
        System.arraycopy(out, 0, exact, 0, n);
        return exact;
    }

    /** The match, if s is in it; otherwise NotFound, so ids of other people's chats reveal nothing. */
    private Match ownMatch(Student s, String matchId) throws NotFoundException {
        Match m = db.findMatch(matchId);
        if (m == null || !m.includes(s.getId())) throw new NotFoundException("match");
        return m;
    }

    public synchronized Message[] messages(Student s, String matchId) throws FrienderException {
        Match m = ownMatch(s, matchId);
        if (db.isBlocked(s.getId(), m.other(s.getId()))) return new Message[0];
        return db.messagesIn(matchId);
    }

    public synchronized Message sendMessage(Student s, String matchId, String body) throws FrienderException, IOException {
        Match m = ownMatch(s, matchId);
        if (db.isBlocked(s.getId(), m.other(s.getId()))) throw new MessageRejectedException("blocked");
        if (db.countSentSince(s.getId(), now() - 60_000) >= s.messagesPerMinute(now())) throw new MessageRejectedException("rate");
        String text = body == null ? "" : body.trim();
        if (text.length() > 1000) throw new InvalidInputException("too_long");
        filter.check(text, db.countSentIn(matchId, s.getId()));
        Message msg = new Message(Ids.newId(), matchId, s.getId(), now(), text);
        db.addMessage(msg);
        persist();
        return msg;
    }

    // ---- photo reveal ----

    public synchronized void consentReveal(Student s, String matchId) throws FrienderException, IOException {
        ownMatch(s, matchId);
        if (!s.isAllowPhotoReveal()) throw new NotAllowedException("reveal_disabled");
        db.addConsent(matchId, s.getId());
        persist();
    }

    /** Your own photo always; someone else's only after both of you agreed in a shared match. */
    public synchronized String photo(Student s, String userId) {
        Photo p = db.findPhoto(userId);
        if (p == null) return null;
        if (userId.equals(s.getId())) return p.getDataUrl();
        Student other = db.findStudent(userId);
        Match m = db.matchBetween(s.getId(), userId);
        if (other == null || m == null || !other.isAllowPhotoReveal() || db.isBlocked(s.getId(), userId)) return null;
        boolean both = db.hasConsent(m.getId(), s.getId()) && db.hasConsent(m.getId(), userId);
        return both ? p.getDataUrl() : null;
    }

    public synchronized void uploadPhoto(Student s, String dataUrl) throws FrienderException, IOException {
        if (dataUrl == null || !dataUrl.startsWith("data:image/jpeg;base64,") || dataUrl.length() > 1_500_000) {
            throw new InvalidInputException("bad_photo");
        }
        db.setPhoto(new Photo(s.getId(), dataUrl));
        persist();
    }

    public synchronized void removePhoto(Student s) throws IOException {
        db.removePhoto(s.getId());
        persist();
    }

    // ---- safety ----

    /** Reporting also blocks. Three different reporters within 30 days suspend the account until a moderator looks. */
    public synchronized void report(Student s, String userId, String reason, String details) throws FrienderException, IOException {
        if (!ArrayUtil.contains(Report.REASONS, reason)) throw new InvalidInputException("bad_reason");
        String d = details == null ? "" : details.trim();
        if (d.length() > 500) throw new InvalidInputException("too_long");
        Account target = db.findAccount(userId);
        if (target == null || userId.equals(s.getId())) throw new NotFoundException("user");
        db.addReport(new Report(Ids.newId(), s.getId(), userId, reason, now(), "open", d));
        db.addBlock(s.getId(), userId);
        if (db.distinctReportersSince(userId, now() - REPORT_WINDOW_MS) >= AUTO_SUSPEND_REPORTERS && "active".equals(target.getStatus())) {
            target.setStatus("suspended");
        }
        persist();
    }

    public synchronized void block(Student s, String userId) throws FrienderException, IOException {
        if (db.findAccount(userId) == null || userId.equals(s.getId())) throw new NotFoundException("user");
        db.addBlock(s.getId(), userId);
        persist();
    }

    public synchronized int blockedCount(Student s) {
        return db.countBlockedBy(s.getId());
    }

    // ---- moderation ----

    public synchronized void setStatus(String userId, String status) throws FrienderException, IOException {
        if (!ArrayUtil.contains(STATUSES, status)) throw new InvalidInputException("bad_status");
        Account a = db.findAccount(userId);
        if (a == null) throw new NotFoundException("user");
        a.setStatus(status);
        persist();
    }

    public synchronized void resolveReport(String id) throws FrienderException, IOException {
        Report r = db.findReport(id);
        if (r == null) throw new NotFoundException("report");
        r.resolve();
        persist();
    }

    public synchronized void addDomain(String universityId, String domain) throws FrienderException, IOException {
        University u = db.findUniversity(universityId);
        if (u == null) throw new NotFoundException("university");
        String d = Rules.emailDomain("x@" + (domain == null ? "" : domain.trim()));
        if (d == null) throw new InvalidInputException("bad_domain");
        University owner = db.universityForDomain(d);
        if (owner != null && owner != u) throw new InvalidInputException("domain_taken");
        u.addDomain(d);
        persist();
    }

    public synchronized void approveRequest(String id, String name, String shortName, String state, String city,
                                            double lat, double lng) throws FrienderException, IOException {
        UniRequest r = db.findRequest(id);
        if (r == null || !"pending".equals(r.getStatus())) throw new NotFoundException("request");
        name = name == null ? "" : name.trim();
        shortName = shortName == null ? "" : shortName.trim();
        state = state == null ? "" : state.trim();
        city = city == null ? "" : city.trim();
        if (name.isEmpty() || shortName.isEmpty() || state.isEmpty() || city.isEmpty()) throw new InvalidInputException("missing_field");
        if (Double.isNaN(lat) || Double.isNaN(lng) || lat < -90 || lat > 90 || lng < -180 || lng > 180) {
            throw new InvalidInputException("bad_location");
        }
        if (db.universityForDomain(r.getDomain()) != null) throw new InvalidInputException("domain_taken");
        db.addUniversity(new University("u-" + Ids.newId(), name, shortName, state, city, lat, lng, new String[]{r.getDomain()}));
        r.setStatus("approved");
        persist();
    }

    public synchronized void rejectRequest(String id) throws FrienderException, IOException {
        UniRequest r = db.findRequest(id);
        if (r == null) throw new NotFoundException("request");
        r.setStatus("rejected");
        persist();
    }

    // ---- AI inputs (the slow model call itself runs outside this lock) ----

    /** Builds the icebreaker prompt from the other student's public card. Only for an open match. */
    public synchronized String icebreakerPrompt(Student s, String otherId, String lang) throws FrienderException {
        Student other = db.findStudent(otherId);
        if (other == null || db.matchBetween(s.getId(), otherId) == null || db.isBlocked(s.getId(), otherId)) {
            throw new NotFoundException("match");
        }
        Card c = Rules.toCard(s, other, Rules.distanceBetween(s, other, db), db);
        return "<card>\n" + AiService.cardXml(other, lang, db) + "\n<shared_interests>" + labels(c.shared, lang) + "</shared_interests>\n</card>\n<lang>" + lang + "</lang>";
    }

    /** Builds the ranking prompt. Ids the viewer cannot see are dropped, so ranking never leaks hidden people. */
    public synchronized AiService.RankInput rankPrompt(Student s, String[] ids, String lang) {
        int max = Math.min(ids.length, 20);
        String[] kept = new String[max];
        int n = 0;
        StringBuilder b = new StringBuilder("<viewer>\n").append(AiService.cardXml(s, lang, db)).append("\n</viewer>\n");
        DiscoverOptions any = new DiscoverOptions(Rules.NEARBY_MAX_M, true, "", "");
        for (int i = 0; i < max; i++) {
            Student t = db.findStudent(ids[i]);
            if (t == null || ArrayUtil.contains(kept, ids[i])) continue;
            double m = Rules.canSee(s, t, any, db);
            if (m < 0) m = Rules.canSee(s, t, new DiscoverOptions(Rules.NEARBY_MAX_M, false, "", ""), db);
            if (m < 0) continue;
            Card c = Rules.toCard(s, t, m, db);
            kept[n++] = t.getId();
            b.append("<candidate id=\"").append(t.getId()).append("\">\n").append(AiService.cardXml(t, lang, db))
                    .append("\n<shared_with_viewer>").append(labels(c.shared, lang)).append("</shared_with_viewer>\n</candidate>\n");
        }
        b.append("<lang>").append(lang).append("</lang>");
        String[] exact = new String[n];
        System.arraycopy(kept, 0, exact, 0, n);
        return new AiService.RankInput(b.toString(), exact);
    }

    /** Label of the first interest both students share, or null. Used by the no-AI fallback openers. */
    public synchronized String firstSharedLabel(Student s, String otherId, String lang) {
        Student other = db.findStudent(otherId);
        if (other == null) return null;
        String[] shared = Rules.toCard(s, other, 0, db).shared;
        if (shared.length == 0) return null;
        Interest in = db.findInterest(shared[0]);
        return in == null ? shared[0] : in.label(lang);
    }

    // ---- reports saved to file ----

    /**
     * Writes a moderation summary to reports/friender_report_<date-time>.txt and returns its path.
     * Uses a 2D array to count reports by reason (rows) and status (columns).
     */
    public synchronized Path writeSummaryReport(Path reportsDir) throws IOException {
        Files.createDirectories(reportsDir);
        String stamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd_HHmmss"));
        Path file = reportsDir.resolve("friender_report_" + stamp + ".txt");

        int[] byStatus = new int[STATUSES.length];
        int moderators = 0;
        int verified = 0;
        for (int i = 0; i < db.getAccountCount(); i++) {
            Account a = db.getAccounts()[i];
            for (int k = 0; k < STATUSES.length; k++) {
                if (STATUSES[k].equals(a.getStatus())) byStatus[k]++;
            }
            if (a.canModerate()) moderators++;
            if (a instanceof Student st && st.isIdVerified()) verified++;
        }

        String[] reportStatus = {"open", "resolved"};
        int[][] reasonTable = new int[Report.REASONS.length][reportStatus.length];
        for (int i = 0; i < db.getReportCount(); i++) {
            Report r = db.getReports()[i];
            for (int row = 0; row < Report.REASONS.length; row++) {
                for (int col = 0; col < reportStatus.length; col++) {
                    if (Report.REASONS[row].equals(r.getReason()) && reportStatus[col].equals(r.getStatus())) reasonTable[row][col]++;
                }
            }
        }

        try (PrintWriter out = new PrintWriter(Files.newBufferedWriter(file, StandardCharsets.UTF_8))) {
            out.println("FRIENDER MODERATION REPORT");
            out.println("Generated: " + LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")));
            out.println();
            out.println("ACCOUNTS");
            out.printf("  Total: %d (moderators: %d, ID verified: %d)%n", db.getAccountCount(), moderators, verified);
            for (int k = 0; k < STATUSES.length; k++) out.printf("  %-10s %d%n", STATUSES[k], byStatus[k]);
            out.println();
            out.println("STUDENTS PER UNIVERSITY");
            for (int u = 0; u < db.getUniversityCount(); u++) {
                University uni = db.getUniversities()[u];
                int count = 0;
                for (int i = 0; i < db.getAccountCount(); i++) {
                    if (db.getAccounts()[i] instanceof Student st && st.getUniversityId().equals(uni.getId())) count++;
                }
                out.printf("  %-10s %3d  %s%n", uni.getShortName(), count, uni.getName());
            }
            out.println();
            out.println("REPORTS BY REASON");
            out.printf("  %-12s %6s %9s%n", "reason", "open", "resolved");
            for (int row = 0; row < Report.REASONS.length; row++) {
                out.printf("  %-12s %6d %9d%n", Report.REASONS[row], reasonTable[row][0], reasonTable[row][1]);
            }
            out.println();
            out.println("ACTIVITY");
            out.printf("  Matches: %d%n", db.getMatchCount());
            int pending = 0;
            for (int i = 0; i < db.getRequestCount(); i++) {
                if ("pending".equals(db.getRequests()[i].getStatus())) pending++;
            }
            out.printf("  University requests waiting: %d%n", pending);
        }
        return file;
    }

    String labels(String[] interestIds, String lang) {
        if (interestIds.length == 0) return "none";
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < interestIds.length; i++) {
            Interest in = db.findInterest(interestIds[i]);
            if (i > 0) b.append(", ");
            b.append(in == null ? interestIds[i] : in.label(lang));
        }
        return b.toString();
    }
}
