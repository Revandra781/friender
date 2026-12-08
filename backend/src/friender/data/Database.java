package friender.data;

import friender.model.*;

import java.io.IOException;

/**
 * Every record Friender keeps, held in plain arrays with a counter each (no Java Collections).
 * Arrays double in size when full. save() writes all of them to the .txt files; load() reads them back.
 */
public class Database {
    private final FileStore files;

    private Account[] accounts = new Account[16];
    private int accountCount;
    private University[] universities = new University[16];
    private int universityCount;
    private Interest[] interests = new Interest[16];
    private int interestCount;
    private Swipe[] swipes = new Swipe[16];
    private int swipeCount;
    private Match[] matches = new Match[16];
    private int matchCount;
    private Message[] messages = new Message[16];
    private int messageCount;
    private Block[] blocks = new Block[16];
    private int blockCount;
    private Report[] reports = new Report[16];
    private int reportCount;
    private Consent[] consents = new Consent[16];
    private int consentCount;
    private UniRequest[] requests = new UniRequest[16];
    private int requestCount;
    private Session[] sessions = new Session[16];
    private int sessionCount;
    private Photo[] photos = new Photo[16];
    private int photoCount;

    public Database(FileStore files) {
        this.files = files;
    }

    // ---- file I/O ----

    public void load() throws IOException {
        accounts = files.read("accounts.txt", Account::fromLine, Account.class);
        accountCount = accounts.length;
        universities = files.read("universities.txt", University::fromLine, University.class);
        universityCount = universities.length;
        interests = files.read("interests.txt", Interest::fromLine, Interest.class);
        interestCount = interests.length;
        swipes = files.read("swipes.txt", Swipe::fromLine, Swipe.class);
        swipeCount = swipes.length;
        matches = files.read("matches.txt", Match::fromLine, Match.class);
        matchCount = matches.length;
        messages = files.read("messages.txt", Message::fromLine, Message.class);
        messageCount = messages.length;
        blocks = files.read("blocks.txt", Block::fromLine, Block.class);
        blockCount = blocks.length;
        reports = files.read("reports.txt", Report::fromLine, Report.class);
        reportCount = reports.length;
        consents = files.read("consents.txt", Consent::fromLine, Consent.class);
        consentCount = consents.length;
        requests = files.read("requests.txt", UniRequest::fromLine, UniRequest.class);
        requestCount = requests.length;
        sessions = files.read("sessions.txt", Session::fromLine, Session.class);
        sessionCount = sessions.length;
        photos = files.read("photos.txt", Photo::fromLine, Photo.class);
        photoCount = photos.length;
    }

    public void save() throws IOException {
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < accountCount; i++) b.append(accounts[i].toLine()).append('\n');
        files.write("accounts.txt", b.toString());

        b.setLength(0);
        for (int i = 0; i < universityCount; i++) b.append(universities[i].toLine()).append('\n');
        files.write("universities.txt", b.toString());

        b.setLength(0);
        for (int i = 0; i < interestCount; i++) b.append(interests[i].toLine()).append('\n');
        files.write("interests.txt", b.toString());

        b.setLength(0);
        for (int i = 0; i < swipeCount; i++) b.append(swipes[i].toLine()).append('\n');
        files.write("swipes.txt", b.toString());

        b.setLength(0);
        for (int i = 0; i < matchCount; i++) b.append(matches[i].toLine()).append('\n');
        files.write("matches.txt", b.toString());

        b.setLength(0);
        for (int i = 0; i < messageCount; i++) b.append(messages[i].toLine()).append('\n');
        files.write("messages.txt", b.toString());

        b.setLength(0);
        for (int i = 0; i < blockCount; i++) b.append(blocks[i].toLine()).append('\n');
        files.write("blocks.txt", b.toString());

        b.setLength(0);
        for (int i = 0; i < reportCount; i++) b.append(reports[i].toLine()).append('\n');
        files.write("reports.txt", b.toString());

        b.setLength(0);
        for (int i = 0; i < consentCount; i++) b.append(consents[i].toLine()).append('\n');
        files.write("consents.txt", b.toString());

        b.setLength(0);
        for (int i = 0; i < requestCount; i++) b.append(requests[i].toLine()).append('\n');
        files.write("requests.txt", b.toString());

        b.setLength(0);
        for (int i = 0; i < sessionCount; i++) b.append(sessions[i].toLine()).append('\n');
        files.write("sessions.txt", b.toString());

        b.setLength(0);
        for (int i = 0; i < photoCount; i++) b.append(photos[i].toLine()).append('\n');
        files.write("photos.txt", b.toString());
    }

    // ---- accounts ----

    public Account[] getAccounts() { return accounts; }
    public int getAccountCount() { return accountCount; }

    public void addAccount(Account a) {
        if (accountCount == accounts.length) accounts = ArrayUtil.grow(accounts);
        accounts[accountCount++] = a;
    }

    public Account findAccount(String id) {
        for (int i = 0; i < accountCount; i++) {
            if (accounts[i].getId().equals(id)) return accounts[i];
        }
        return null;
    }

    public Student findStudent(String id) {
        return findAccount(id) instanceof Student s ? s : null;
    }

    public Account findAccountByEmail(String email) {
        for (int i = 0; i < accountCount; i++) {
            if (accounts[i].getEmail().equalsIgnoreCase(email)) return accounts[i];
        }
        return null;
    }

    // ---- universities and interests ----

    public University[] getUniversities() { return universities; }
    public int getUniversityCount() { return universityCount; }

    public void addUniversity(University u) {
        if (universityCount == universities.length) universities = ArrayUtil.grow(universities);
        universities[universityCount++] = u;
    }

    public University findUniversity(String id) {
        for (int i = 0; i < universityCount; i++) {
            if (universities[i].getId().equals(id)) return universities[i];
        }
        return null;
    }

    public University universityForDomain(String domain) {
        for (int i = 0; i < universityCount; i++) {
            if (universities[i].hasDomain(domain)) return universities[i];
        }
        return null;
    }

    public Interest[] getInterests() { return interests; }
    public int getInterestCount() { return interestCount; }

    public Interest findInterest(String id) {
        for (int i = 0; i < interestCount; i++) {
            if (interests[i].getId().equals(id)) return interests[i];
        }
        return null;
    }

    // ---- swipes ----

    public void addSwipe(Swipe s) {
        if (swipeCount == swipes.length) swipes = ArrayUtil.grow(swipes);
        swipes[swipeCount++] = s;
    }

    public boolean hasSwiped(String from, String to) {
        for (int i = 0; i < swipeCount; i++) {
            if (swipes[i].getFrom().equals(from) && swipes[i].getTo().equals(to)) return true;
        }
        return false;
    }

    public boolean hasConnected(String from, String to) {
        for (int i = 0; i < swipeCount; i++) {
            Swipe s = swipes[i];
            if (s.isConnect() && s.getFrom().equals(from) && s.getTo().equals(to)) return true;
        }
        return false;
    }

    public int connectsSince(String from, long since) {
        int n = 0;
        for (int i = 0; i < swipeCount; i++) {
            Swipe s = swipes[i];
            if (s.isConnect() && s.getFrom().equals(from) && s.getAt() >= since) n++;
        }
        return n;
    }

    // ---- matches and messages ----

    public Match[] getMatches() { return matches; }
    public int getMatchCount() { return matchCount; }

    public void addMatch(Match m) {
        if (matchCount == matches.length) matches = ArrayUtil.grow(matches);
        matches[matchCount++] = m;
    }

    public Match findMatch(String id) {
        for (int i = 0; i < matchCount; i++) {
            if (matches[i].getId().equals(id)) return matches[i];
        }
        return null;
    }

    public Match matchBetween(String a, String b) {
        for (int i = 0; i < matchCount; i++) {
            if (matches[i].includes(a) && matches[i].includes(b)) return matches[i];
        }
        return null;
    }

    public void addMessage(Message m) {
        if (messageCount == messages.length) messages = ArrayUtil.grow(messages);
        messages[messageCount++] = m;
    }

    /** Messages of one match, oldest first (the array is already in send order). */
    public Message[] messagesIn(String matchId) {
        int n = 0;
        for (int i = 0; i < messageCount; i++) {
            if (messages[i].getMatchId().equals(matchId)) n++;
        }
        Message[] out = new Message[n];
        n = 0;
        for (int i = 0; i < messageCount; i++) {
            if (messages[i].getMatchId().equals(matchId)) out[n++] = messages[i];
        }
        return out;
    }

    public Message lastMessage(String matchId) {
        for (int i = messageCount - 1; i >= 0; i--) {
            if (messages[i].getMatchId().equals(matchId)) return messages[i];
        }
        return null;
    }

    public int countSentIn(String matchId, String sender) {
        int n = 0;
        for (int i = 0; i < messageCount; i++) {
            if (messages[i].getMatchId().equals(matchId) && messages[i].getSender().equals(sender)) n++;
        }
        return n;
    }

    public int countSentSince(String sender, long since) {
        int n = 0;
        for (int i = 0; i < messageCount; i++) {
            if (messages[i].getSender().equals(sender) && messages[i].getCreatedAt() >= since) n++;
        }
        return n;
    }

    // ---- blocks ----

    public void addBlock(String from, String to) {
        for (int i = 0; i < blockCount; i++) {
            if (blocks[i].getFrom().equals(from) && blocks[i].getTo().equals(to)) return;
        }
        if (blockCount == blocks.length) blocks = ArrayUtil.grow(blocks);
        blocks[blockCount++] = new Block(from, to);
    }

    public boolean isBlocked(String a, String b) {
        for (int i = 0; i < blockCount; i++) {
            if (blocks[i].between(a, b)) return true;
        }
        return false;
    }

    public int countBlockedBy(String from) {
        int n = 0;
        for (int i = 0; i < blockCount; i++) {
            if (blocks[i].getFrom().equals(from)) n++;
        }
        return n;
    }

    // ---- reports ----

    public Report[] getReports() { return reports; }
    public int getReportCount() { return reportCount; }

    public void addReport(Report r) {
        if (reportCount == reports.length) reports = ArrayUtil.grow(reports);
        reports[reportCount++] = r;
    }

    public Report findReport(String id) {
        for (int i = 0; i < reportCount; i++) {
            if (reports[i].getId().equals(id)) return reports[i];
        }
        return null;
    }

    public int countReportsAgainst(String userId) {
        int n = 0;
        for (int i = 0; i < reportCount; i++) {
            if (reports[i].getReported().equals(userId)) n++;
        }
        return n;
    }

    /** Different people who reported userId since the given time. One person reporting twice counts once. */
    public int distinctReportersSince(String userId, long since) {
        String[] seen = new String[reportCount];
        int n = 0;
        for (int i = 0; i < reportCount; i++) {
            Report r = reports[i];
            if (!r.getReported().equals(userId) || r.getCreatedAt() < since) continue;
            boolean dup = false;
            for (int j = 0; j < n; j++) {
                if (seen[j].equals(r.getReporter())) dup = true;
            }
            if (!dup) seen[n++] = r.getReporter();
        }
        return n;
    }

    // ---- photo consent and photos ----

    public void addConsent(String matchId, String userId) {
        if (hasConsent(matchId, userId)) return;
        if (consentCount == consents.length) consents = ArrayUtil.grow(consents);
        consents[consentCount++] = new Consent(matchId, userId);
    }

    public boolean hasConsent(String matchId, String userId) {
        for (int i = 0; i < consentCount; i++) {
            if (consents[i].getMatchId().equals(matchId) && consents[i].getUserId().equals(userId)) return true;
        }
        return false;
    }

    public Photo findPhoto(String userId) {
        for (int i = 0; i < photoCount; i++) {
            if (photos[i].getUserId().equals(userId)) return photos[i];
        }
        return null;
    }

    public void setPhoto(Photo p) {
        removePhoto(p.getUserId());
        if (photoCount == photos.length) photos = ArrayUtil.grow(photos);
        photos[photoCount++] = p;
    }

    public void removePhoto(String userId) {
        for (int i = 0; i < photoCount; i++) {
            if (photos[i].getUserId().equals(userId)) {
                ArrayUtil.removeAt(photos, photoCount, i);
                photoCount--;
                return;
            }
        }
    }

    // ---- university requests ----

    public UniRequest[] getRequests() { return requests; }
    public int getRequestCount() { return requestCount; }

    public void addRequest(UniRequest r) {
        if (requestCount == requests.length) requests = ArrayUtil.grow(requests);
        requests[requestCount++] = r;
    }

    public UniRequest findRequest(String id) {
        for (int i = 0; i < requestCount; i++) {
            if (requests[i].getId().equals(id)) return requests[i];
        }
        return null;
    }

    // ---- sessions ----

    public void addSession(Session s) {
        if (sessionCount == sessions.length) sessions = ArrayUtil.grow(sessions);
        sessions[sessionCount++] = s;
    }

    public Session findSession(String token) {
        for (int i = 0; i < sessionCount; i++) {
            if (sessions[i].getToken().equals(token)) return sessions[i];
        }
        return null;
    }

    public void removeSession(String token) {
        for (int i = 0; i < sessionCount; i++) {
            if (sessions[i].getToken().equals(token)) {
                ArrayUtil.removeAt(sessions, sessionCount, i);
                sessionCount--;
                return;
            }
        }
    }

    // ---- account deletion ----

    /**
     * Removes the account and everything tied to it: swipes, matches with their messages and consents,
     * blocks, sessions and photo. Reports stay so moderators keep the safety history.
     */
    public void deleteAccount(String id) {
        int keep = 0;
        for (int i = 0; i < swipeCount; i++) {
            if (!swipes[i].getFrom().equals(id) && !swipes[i].getTo().equals(id)) swipes[keep++] = swipes[i];
        }
        for (int i = keep; i < swipeCount; i++) swipes[i] = null;
        swipeCount = keep;

        keep = 0;
        for (int i = 0; i < matchCount; i++) {
            Match m = matches[i];
            if (!m.includes(id)) {
                matches[keep++] = m;
                continue;
            }
            removeMatchChildren(m.getId());
        }
        for (int i = keep; i < matchCount; i++) matches[i] = null;
        matchCount = keep;

        keep = 0;
        for (int i = 0; i < blockCount; i++) {
            if (!blocks[i].getFrom().equals(id) && !blocks[i].getTo().equals(id)) blocks[keep++] = blocks[i];
        }
        for (int i = keep; i < blockCount; i++) blocks[i] = null;
        blockCount = keep;

        keep = 0;
        for (int i = 0; i < sessionCount; i++) {
            if (!sessions[i].getAccountId().equals(id)) sessions[keep++] = sessions[i];
        }
        for (int i = keep; i < sessionCount; i++) sessions[i] = null;
        sessionCount = keep;

        removePhoto(id);
        for (int i = 0; i < accountCount; i++) {
            if (accounts[i].getId().equals(id)) {
                ArrayUtil.removeAt(accounts, accountCount, i);
                accountCount--;
                break;
            }
        }
    }

    private void removeMatchChildren(String matchId) {
        int keep = 0;
        for (int i = 0; i < messageCount; i++) {
            if (!messages[i].getMatchId().equals(matchId)) messages[keep++] = messages[i];
        }
        for (int i = keep; i < messageCount; i++) messages[i] = null;
        messageCount = keep;

        keep = 0;
        for (int i = 0; i < consentCount; i++) {
            if (!consents[i].getMatchId().equals(matchId)) consents[keep++] = consents[i];
        }
        for (int i = keep; i < consentCount; i++) consents[i] = null;
        consentCount = keep;
    }
}
