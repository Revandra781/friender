package friender.console;

import friender.data.Database;
import friender.exception.AIServiceException;
import friender.exception.FrienderException;
import friender.exception.InvalidCodeException;
import friender.model.*;
import friender.service.AiService;
import friender.service.DiscoverOptions;
import friender.service.FrienderService;
import friender.service.Rules;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Scanner;

/**
 * Text menu in the terminal, read with Scanner. It runs beside the web GUI and uses the same
 * FrienderService, so both screens follow the same rules and save to the same .txt files.
 * Roles: students get the student menu; moderators get the moderator menu (and can open the student one).
 */
public class ConsoleMenu {
    /** Thrown when the terminal has no more input (e.g. the backend was started without a console). */
    private static class InputClosed extends RuntimeException {
    }

    private final FrienderService service;
    private final AiService ai;
    private final Path reportsDir;
    private final Scanner in = new Scanner(System.in);
    private Student me;
    private String token;

    public ConsoleMenu(FrienderService service, AiService ai, Path reportsDir) {
        this.service = service;
        this.ai = ai;
        this.reportsDir = reportsDir;
    }

    /** Main menu loop. Returns when the user quits or the input ends; the web server keeps running. */
    public void run() {
        try {
            while (true) {
                int choice = menu("FRIENDER - main menu", new String[]{
                        "Quit", "Sign in with your student email", "Ask for a university to be added", "List universities"});
                switch (choice) {
                    case 0 -> {
                        System.out.println("Bye. All data is already saved.");
                        System.exit(0);
                    }
                    case 1 -> signIn();
                    case 2 -> requestUniversity();
                    case 3 -> listUniversities();
                    default -> { }
                }
            }
        } catch (InputClosed e) {
            System.out.println("[console] No keyboard input available. The web server keeps running.");
        }
    }

    // ---- sign-in ----

    private void signIn() {
        String email = readLine("Student email: ");
        try {
            service.sendCode(email);
        } catch (FrienderException e) {
            System.out.println(explain(e));
            return;
        }
        System.out.println("A 6-digit code was sent. (Demo build: the code is " + FrienderService.DEMO_CODE + ")");
        while (token == null) {
            String code = readLine("Code (blank to cancel): ");
            if (code.isEmpty()) return;
            try {
                token = service.verifyCode(email, code);
            } catch (InvalidCodeException e) {
                System.out.println(explain(e));
                if (!"bad_code".equals(e.code())) return;
            } catch (FrienderException | IOException e) {
                System.out.println(explain(e));
                return;
            }
        }
        try {
            me = service.requireStudent(token);
            if (!me.isIdVerified()) {
                if (!readYesNo("Your student ID is not verified yet. Verify now? (y/n): ")) {
                    signOut();
                    return;
                }
                service.startIdVerification(me);
                System.out.println("ID verified.");
            }
            if (!me.hasProfile()) createProfile();
            System.out.println("Signed in as " + me.getNickname() + " (" + me.role().toLowerCase() + ").");
            // Polymorphism: the account's own class decides which menu it gets.
            if (me.canModerate()) moderatorMenu();
            else studentMenu();
        } catch (FrienderException | IOException e) {
            System.out.println(explain(e));
        }
        signOut();
    }

    private void signOut() {
        try {
            service.signOut(token);
        } catch (IOException e) {
            System.out.println("Could not save the sign-out: " + e.getMessage());
        }
        token = null;
        me = null;
        System.out.println("Signed out.");
    }

    private void createProfile() throws IOException {
        System.out.println("\nLet's make your profile card. No photos, no real name.");
        Interest[] all = interests();
        while (true) {
            String nickname = readLine("Nickname (3-30 letters, Enter for a random one): ");
            if (nickname.isEmpty()) {
                nickname = Rules.randomNickname();
                System.out.println("Nickname: " + nickname);
            }
            String faculty = readLine("Faculty: ");
            int year = readInt("Year of study (1-7): ", 1, 7);
            String[] looking = pick("Looking for", FrienderService.LOOKING_FOR, 1);
            String prompt = readLine("A sentence about you (10-200 characters): ");
            String[] labels = new String[all.length];
            for (int i = 0; i < all.length; i++) labels[i] = all[i].label("en");
            String[] chosen = pick("Interests (choose at least 3)", labels, 3);
            String[] ids = new String[chosen.length];
            for (int i = 0; i < chosen.length; i++) {
                for (Interest x : all) {
                    if (x.label("en").equals(chosen[i])) ids[i] = x.getId();
                }
            }
            int palette = readInt("Colour palette (0-6): ", 0, 6);
            try {
                service.saveProfile(me, nickname, faculty, year, looking, prompt, ids, palette);
                System.out.println("Profile saved.");
                return;
            } catch (FrienderException e) {
                System.out.println(explain(e) + " Let's try again.");
            }
        }
    }

    // ---- student menu ----

    private void studentMenu() {
        while (true) {
            int c = menu("STUDENT MENU - " + me.getNickname(), new String[]{
                    "Sign out", "View my profile card", "Discover students", "My matches and chats", "Privacy settings"});
            switch (c) {
                case 0 -> { return; }
                case 1 -> showProfile();
                case 2 -> discover();
                case 3 -> matches();
                case 4 -> settings();
                default -> { }
            }
        }
    }

    private void showProfile() {
        University u = service.db().findUniversity(me.getUniversityId());
        System.out.println("\n" + me.getNickname() + " - " + u.getShortName() + ", " + me.getFaculty() + ", year " + me.getYear());
        System.out.println("\"" + me.getPrompt() + "\"");
        System.out.println("Looking for: " + String.join(", ", me.getLookingFor()));
        System.out.println("Interests: " + String.join(", ", me.getInterests()));
        System.out.println("Blocked people: " + service.blockedCount(me));
    }

    private void discover() {
        int km = readInt("Distance in km (1-5), or 0 for unlimited range: ", 0, 5);
        String interest = "";
        String looking = "";
        if (readYesNo("Search by interest or \"looking for\"? (y/n): ")) {
            Interest[] all = interests();
            String[] labels = new String[all.length + 1];
            labels[0] = "Any interest";
            for (int i = 0; i < all.length; i++) labels[i + 1] = all[i].label("en");
            int pi = menu("Interest", labels);
            if (pi > 0) interest = all[pi - 1].getId();
            int pl = menu("Looking for", withAny(FrienderService.LOOKING_FOR));
            if (pl > 0) looking = FrienderService.LOOKING_FOR[pl - 1];
        }
        Card[] cards;
        int count;
        try {
            cards = service.discover(me, new DiscoverOptions(km * 1000.0, km == 0, "", "", interest, looking));
            count = cards.length;
        } catch (FrienderException e) {
            System.out.println(explain(e));
            return;
        }
        if (count == 0) {
            System.out.println(km == 0 && !me.isUnlimitedRange()
                    ? "Nobody here. Turn on Unlimited range in Privacy settings to see other states."
                    : "Nobody new in this range. Try a bigger distance.");
            return;
        }
        String[] reasons = new String[count];
        if (readYesNo("Ask AI to rank these " + count + " students for you? (y/n): ")) {
            rankWithAi(cards, count, reasons);
        }
        while (count > 0) {
            System.out.println();
            for (int i = 0; i < count; i++) {
                Card c = cards[i];
                System.out.printf("%2d. %-20s %-8s %s%s%n", i + 1, c.target.getNickname(), c.uni.getShortName(), distance(c),
                        reasons[i] == null ? "" : "  AI: " + reasons[i]);
            }
            int pick = readInt("Open a card (0 to go back): ", 0, count);
            if (pick == 0) return;
            Card c = cards[pick - 1];
            printCard(c);
            int action = menu("What now?", new String[]{"Back", "Connect", "Pass"});
            if (action == 0) continue;
            try {
                Match m = service.swipe(me, c.target.getId(), action == 1 ? "connect" : "pass");
                System.out.println(m != null ? "New friend! You and " + c.target.getNickname() + " both tapped Connect."
                        : action == 1 ? "Sent. If they connect too, you'll match." : "Passed.");
            } catch (FrienderException | IOException e) {
                System.out.println(explain(e));
            }
            // Remove the card from the array: shift the rest left and shrink the counter.
            for (int i = pick - 1; i < count - 1; i++) {
                cards[i] = cards[i + 1];
                reasons[i] = reasons[i + 1];
            }
            cards[count - 1] = null;
            count--;
        }
        System.out.println("That's everyone for now.");
    }

    /** Sorts cards by AI score (selection sort) and fills reasons. Falls back to the normal order. */
    private void rankWithAi(Card[] cards, int count, String[] reasons) {
        String[] ids = new String[count];
        for (int i = 0; i < count; i++) ids[i] = cards[i].target.getId();
        AiService.RankPick[] picks;
        try {
            System.out.println("Asking the AI...");
            picks = ai.rank(service.rankPrompt(me, ids, "en"));
        } catch (AIServiceException e) {
            System.out.println("AI ranking is unavailable: " + e.getUserMessage() + " Showing the normal order instead.");
            return;
        }
        int[] scores = new int[count];
        for (int i = 0; i < count; i++) {
            scores[i] = -1;
            for (AiService.RankPick p : picks) {
                if (p.id.equals(cards[i].target.getId())) {
                    scores[i] = p.score;
                    reasons[i] = p.reason + " (" + p.score + ")";
                }
            }
        }
        for (int i = 0; i < count - 1; i++) {
            int best = i;
            for (int k = i + 1; k < count; k++) {
                if (scores[k] > scores[best]) best = k;
            }
            Card tc = cards[i]; cards[i] = cards[best]; cards[best] = tc;
            String tr = reasons[i]; reasons[i] = reasons[best]; reasons[best] = tr;
            int ts = scores[i]; scores[i] = scores[best]; scores[best] = ts;
        }
    }

    private void matches() {
        while (true) {
            Match[] list = service.matches(me);
            if (list.length == 0) {
                System.out.println("No matches yet. Connect with people in Discover.");
                return;
            }
            System.out.println();
            for (int i = 0; i < list.length; i++) {
                Student other = service.db().findStudent(list[i].other(me.getId()));
                Message last = service.db().lastMessage(list[i].getId());
                System.out.printf("%2d. %-20s %s%n", i + 1, other.getNickname(), last == null ? "(no messages yet)" : shorten(last.getBody(), 50));
            }
            int pick = readInt("Open a chat (0 to go back): ", 0, list.length);
            if (pick == 0) return;
            chat(list[pick - 1]);
        }
    }

    private void chat(Match m) {
        String otherId = m.other(me.getId());
        Student other = service.db().findStudent(otherId);
        while (true) {
            System.out.println("\n--- Chat with " + other.getNickname() + " ---");
            try {
                for (Message msg : service.messages(me, m.getId())) {
                    System.out.println((msg.getSender().equals(me.getId()) ? "You" : other.getNickname()) + ": " + msg.getBody());
                }
            } catch (FrienderException e) {
                System.out.println(explain(e));
                return;
            }
            int c = menu("Chat", new String[]{"Back", "Send a message", "Suggest openers (AI)", "Agree to swap photos", "Report", "Block"});
            switch (c) {
                case 0 -> { return; }
                case 1 -> send(m, readLine("Message: "));
                case 2 -> openers(m, otherId);
                case 3 -> {
                    try {
                        service.consentReveal(me, m.getId());
                        System.out.println("Noted. Photos show in the web app once you both agree.");
                    } catch (FrienderException | IOException e) {
                        System.out.println(explain(e));
                    }
                }
                case 4 -> {
                    report(otherId);
                    return;
                }
                case 5 -> {
                    try {
                        service.block(me, otherId);
                        System.out.println(other.getNickname() + " is blocked. You won't see each other again.");
                        return;
                    } catch (FrienderException | IOException e) {
                        System.out.println(explain(e));
                    }
                }
                default -> { }
            }
        }
    }

    private void send(Match m, String text) {
        try {
            service.sendMessage(me, m.getId(), text);
            System.out.println("Sent.");
        } catch (FrienderException | IOException e) {
            System.out.println(explain(e));
        }
    }

    /** AI openers, or simple ones when AIServiceException is caught. */
    private void openers(Match m, String otherId) {
        String[] lines;
        try {
            System.out.println("Asking the AI...");
            lines = ai.icebreakers(service.icebreakerPrompt(me, otherId, "en"));
        } catch (AIServiceException e) {
            System.out.println("AI suggestions are unavailable: " + e.getUserMessage());
            System.out.println("Here are some simple openers instead.");
            lines = AiService.fallbackOpeners(service.firstSharedLabel(me, otherId, "en"), "en");
        } catch (FrienderException e) {
            System.out.println(explain(e));
            return;
        }
        for (int i = 0; i < lines.length; i++) System.out.println("  " + (i + 1) + ". " + lines[i]);
        int pick = readInt("Send one (0 for none): ", 0, lines.length);
        if (pick > 0) send(m, lines[pick - 1]);
    }

    private void report(String otherId) {
        int r = menu("Why are you reporting?", withBack(Report.REASONS));
        if (r == 0) return;
        String details = readLine("Anything else we should know (optional): ");
        try {
            service.report(me, otherId, Report.REASONS[r - 1], details);
            System.out.println("Thanks. A moderator will review it. They are also blocked for you.");
        } catch (FrienderException | IOException e) {
            System.out.println(explain(e));
        }
    }

    private void settings() {
        while (true) {
            boolean[] values = {me.isUnlimitedRange(), me.isOwnUniOnly(), me.isAllowPhotoReveal(), me.isHideFaculty()};
            String[] names = {"Unlimited range", "Only my university can see me", "Allow photo swaps", "Hide my faculty"};
            String[] options = new String[names.length + 1];
            options[0] = "Back";
            for (int i = 0; i < names.length; i++) options[i + 1] = names[i] + ": " + (values[i] ? "ON" : "off");
            int c = menu("PRIVACY SETTINGS (choose one to switch it)", options);
            if (c == 0) return;
            try {
                service.setSetting(me, FrienderService.SETTINGS[c - 1], !values[c - 1]);
            } catch (FrienderException | IOException e) {
                System.out.println(explain(e));
            }
        }
    }

    // ---- moderator menu ----

    private void moderatorMenu() {
        while (true) {
            int c = menu("MODERATOR MENU - " + me.getNickname(), new String[]{
                    "Sign out", "Open reports", "Accounts and status", "University requests",
                    "Add an email domain to a university", "Save moderation report to file", "Use the student menu"});
            switch (c) {
                case 0 -> { return; }
                case 1 -> reviewReports();
                case 2 -> accounts();
                case 3 -> uniRequests();
                case 4 -> addDomain();
                case 5 -> saveReport();
                case 6 -> studentMenu();
                default -> { }
            }
        }
    }

    private void reviewReports() {
        Database db = service.db();
        Report[] open;
        int n = 0;
        synchronized (service) { // the web server may change the arrays at the same time
            open = new Report[db.getReportCount()];
            for (int i = 0; i < db.getReportCount(); i++) {
                if ("open".equals(db.getReports()[i].getStatus())) open[n++] = db.getReports()[i];
            }
        }
        if (n == 0) {
            System.out.println("No open reports.");
            return;
        }
        for (int i = 0; i < n; i++) {
            System.out.printf("%2d. %-20s reported by %-20s for %s%n", i + 1, nameOf(open[i].getReported()), nameOf(open[i].getReporter()), open[i].getReason());
        }
        int pick = readInt("Review which (0 to go back): ", 0, n);
        if (pick == 0) return;
        Report r = open[pick - 1];
        if (!r.getDetails().isEmpty()) System.out.println("Details: " + r.getDetails());
        int c = menu("Decision", new String[]{"Back", "Mark reviewed, no action", "Suspend and mark reviewed", "Ban and mark reviewed"});
        try {
            if (c == 2) service.setStatus(r.getReported(), "suspended");
            if (c == 3) service.setStatus(r.getReported(), "banned");
            if (c > 0) {
                service.resolveReport(r.getId());
                System.out.println("Done.");
            }
        } catch (FrienderException | IOException e) {
            System.out.println(explain(e));
        }
    }

    private void accounts() {
        Database db = service.db();
        int n;
        Account[] list;
        synchronized (service) {
            n = db.getAccountCount();
            list = new Account[n];
            System.arraycopy(db.getAccounts(), 0, list, 0, n);
        }
        for (int i = 0; i < n; i++) {
            System.out.printf("%2d. %-22s %-10s %-9s %d reports%n", i + 1, nameOf(list[i].getId()), list[i].role(),
                    list[i].getStatus(), db.countReportsAgainst(list[i].getId()));
        }
        int pick = readInt("Change whose status (0 to go back): ", 0, n);
        if (pick == 0) return;
        int s = menu("New status", withBack(FrienderService.STATUSES));
        if (s == 0) return;
        try {
            service.setStatus(list[pick - 1].getId(), FrienderService.STATUSES[s - 1]);
            System.out.println("Saved.");
        } catch (FrienderException | IOException e) {
            System.out.println(explain(e));
        }
    }

    private void uniRequests() {
        Database db = service.db();
        UniRequest[] pending;
        int n = 0;
        synchronized (service) {
            pending = new UniRequest[db.getRequestCount()];
            for (int i = 0; i < db.getRequestCount(); i++) {
                if ("pending".equals(db.getRequests()[i].getStatus())) pending[n++] = db.getRequests()[i];
            }
        }
        if (n == 0) {
            System.out.println("No requests waiting.");
            return;
        }
        for (int i = 0; i < n; i++) System.out.printf("%2d. %s (%s)%n", i + 1, pending[i].getUniName(), pending[i].getDomain());
        int pick = readInt("Handle which (0 to go back): ", 0, n);
        if (pick == 0) return;
        UniRequest r = pending[pick - 1];
        int c = menu("Decision", new String[]{"Back", "Approve", "Reject"});
        try {
            if (c == 1) {
                service.approveRequest(r.getId(), readLineDefault("Full name", r.getUniName()), readLine("Short name: "),
                        readLine("State: "), readLine("City: "), readDouble("Campus latitude: "), readDouble("Campus longitude: "));
                System.out.println("Approved. Students with @" + r.getDomain() + " can sign up now.");
            } else if (c == 2) {
                service.rejectRequest(r.getId());
                System.out.println("Rejected.");
            }
        } catch (FrienderException | IOException e) {
            System.out.println(explain(e));
        }
    }

    private void addDomain() {
        University[] unis = universities();
        for (int i = 0; i < unis.length; i++) {
            System.out.printf("%2d. %-9s %s%n", i + 1, unis[i].getShortName(), String.join(", ", unis[i].getDomains()));
        }
        int pick = readInt("University (0 to go back): ", 0, unis.length);
        if (pick == 0) return;
        try {
            service.addDomain(unis[pick - 1].getId(), readLine("New student domain, e.g. student.x.edu.my: "));
            System.out.println("Domain added.");
        } catch (FrienderException | IOException e) {
            System.out.println(explain(e));
        }
    }

    private void saveReport() {
        try {
            Path file = service.writeSummaryReport(reportsDir);
            System.out.println("Report saved to " + file.toAbsolutePath());
        } catch (IOException e) {
            System.out.println("Could not write the report: " + e.getMessage());
        }
    }

    // ---- other main-menu items ----

    private void requestUniversity() {
        try {
            service.requestUniversity(readLine("University name: "), readLine("Student email domain: "));
            System.out.println("Thanks. A moderator will check it.");
        } catch (FrienderException | IOException e) {
            System.out.println(explain(e));
        }
    }

    private void listUniversities() {
        for (University u : universities()) {
            System.out.printf("  %-9s %-35s %s%n", u.getShortName(), u.getName(), String.join(", ", u.getDomains()));
        }
    }

    // ---- input helpers: all invalid input is caught here, so the menu never crashes ----

    private String readLine(String label) {
        System.out.print(label);
        if (!in.hasNextLine()) throw new InputClosed();
        return in.nextLine().trim();
    }

    private String readLineDefault(String label, String fallback) {
        String s = readLine(label + " [" + fallback + "]: ");
        return s.isEmpty() ? fallback : s;
    }

    private int readInt(String label, int min, int max) {
        while (true) {
            String s = readLine(label);
            try {
                int v = Integer.parseInt(s);
                if (v >= min && v <= max) return v;
            } catch (NumberFormatException e) {
                // fall through to the hint below
            }
            System.out.println("Please type a whole number from " + min + " to " + max + ".");
        }
    }

    private double readDouble(String label) {
        while (true) {
            try {
                return Double.parseDouble(readLine(label));
            } catch (NumberFormatException e) {
                System.out.println("Please type a number, e.g. 3.1209.");
            }
        }
    }

    private boolean readYesNo(String label) {
        while (true) {
            String s = readLine(label).toLowerCase();
            if (s.equals("y") || s.equals("yes")) return true;
            if (s.equals("n") || s.equals("no")) return false;
            System.out.println("Please type y or n.");
        }
    }

    /** Prints options[1..] as 1, 2, 3 ... and options[0] as 0, then reads a valid choice. */
    private int menu(String title, String[] options) {
        System.out.println("\n== " + title + " ==");
        for (int i = 1; i < options.length; i++) System.out.println(i + ". " + options[i]);
        System.out.println("0. " + options[0]);
        return readInt("Choose: ", 0, options.length - 1);
    }

    /** Reads comma-separated numbers like "1,3,4" and returns the chosen options. */
    private String[] pick(String label, String[] options, int atLeast) {
        for (int i = 0; i < options.length; i++) System.out.printf("%2d. %s%n", i + 1, options[i]);
        while (true) {
            String[] parts = readLine(label + " - numbers separated by commas: ").split(",");
            String[] chosen = new String[parts.length];
            int n = 0;
            boolean ok = true;
            for (String p : parts) {
                try {
                    int k = Integer.parseInt(p.trim());
                    if (k < 1 || k > options.length) ok = false;
                    else {
                        boolean dup = false;
                        for (int j = 0; j < n; j++) {
                            if (chosen[j].equals(options[k - 1])) dup = true;
                        }
                        if (!dup) chosen[n++] = options[k - 1];
                    }
                } catch (NumberFormatException e) {
                    ok = false;
                }
            }
            if (ok && n >= atLeast) {
                String[] exact = new String[n];
                System.arraycopy(chosen, 0, exact, 0, n);
                return exact;
            }
            System.out.println("Choose at least " + atLeast + ", using numbers from 1 to " + options.length + ".");
        }
    }

    private static String[] withBack(String[] items) {
        String[] out = new String[items.length + 1];
        out[0] = "Back";
        System.arraycopy(items, 0, out, 1, items.length);
        return out;
    }

    private static String[] withAny(String[] items) {
        String[] out = withBack(items);
        out[0] = "Any";
        return out;
    }

    // ---- small helpers ----

    private Interest[] interests() {
        Database db = service.db();
        synchronized (service) {
            Interest[] out = new Interest[db.getInterestCount()];
            System.arraycopy(db.getInterests(), 0, out, 0, out.length);
            return out;
        }
    }

    private University[] universities() {
        Database db = service.db();
        synchronized (service) {
            University[] out = new University[db.getUniversityCount()];
            System.arraycopy(db.getUniversities(), 0, out, 0, out.length);
            return out;
        }
    }

    private String nameOf(String id) {
        Student s = service.db().findStudent(id);
        if (s == null) return "(deleted)";
        return s.hasProfile() ? s.getNickname() : s.getEmail();
    }

    private void printCard(Card c) {
        Student t = c.target;
        System.out.println("\n" + t.getNickname() + " - " + c.uni.getShortName() + ", year " + t.getYear()
                + (t.isHideFaculty() ? "" : ", " + t.getFaculty()) + ", " + distance(c));
        System.out.println("\"" + t.getPrompt() + "\"");
        System.out.println("Looking for: " + String.join(", ", t.getLookingFor()));
        System.out.println("Interests: " + String.join(", ", t.getInterests())
                + (c.shared.length > 0 ? "  (shared: " + String.join(", ", c.shared) + ")" : ""));
    }

    private static String distance(Card c) {
        if (Double.isNaN(c.distanceKm)) return c.uni.getState();
        return c.distanceKm == 0 ? "under 500 m" : "~" + c.distanceKm + " km";
    }

    private static String shorten(String s, int max) {
        return s.length() <= max ? s : s.substring(0, max - 3) + "...";
    }

    /** Turns each custom exception into a sentence for the user. */
    static String explain(Exception e) {
        if (!(e instanceof FrienderException fe)) return "Something went wrong saving your data: " + e.getMessage();
        return switch (fe.code()) {
            case "domain_not_allowed" -> "That is not a listed student email. Use your university student email, or ask for your university to be added.";
            case "banned" -> "This account is banned.";
            case "bad_code" -> "Wrong code. Try again.";
            case "code_expired" -> "The code expired. Sign in again for a new one.";
            case "too_many_tries" -> "Too many wrong codes. Sign in again for a new one.";
            case "no_code" -> "Ask for a code first.";
            case "rate_limited" -> "You've reached today's connect limit. Try again tomorrow.";
            case "not_visible" -> "That student is no longer available.";
            case "already_swiped" -> "You already decided on this student.";
            case "empty" -> "The message is empty.";
            case "harassment" -> "That message was blocked: it contains abusive words.";
            case "contact" -> "Links and phone numbers unlock after you've each sent a few messages.";
            case "rate" -> "Slow down a little before sending more.";
            case "blocked" -> "You can't message this student.";
            case "reveal_disabled" -> "Turn on 'Allow photo swaps' in Privacy settings first.";
            case "admin_only" -> "Only moderators can do that.";
            case "bad_nickname" -> "The nickname must be 3 to 30 characters.";
            case "bad_faculty" -> "The faculty must be 2 to 80 characters.";
            case "bad_prompt" -> "The sentence about you must be 10 to 200 characters.";
            case "bad_interests" -> "Choose 3 to 15 interests.";
            case "bad_domain" -> "That is not a valid email domain.";
            case "domain_taken" -> "That domain already belongs to a university.";
            case "bad_location" -> "That location is not valid.";
            case "missing_field" -> "Every field is needed.";
            default -> "Not possible: " + fe.code() + ".";
        };
    }
}
