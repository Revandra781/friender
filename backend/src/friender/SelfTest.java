package friender;

import friender.data.Database;
import friender.data.FileStore;
import friender.data.Text;
import friender.exception.AIServiceException;
import friender.exception.InvalidCodeException;
import friender.exception.MessageRejectedException;
import friender.exception.NotAllowedException;
import friender.model.*;
import friender.service.AIHelper;
import friender.service.AiService;
import friender.service.ChatFilter;
import friender.service.DiscoverOptions;
import friender.service.FrienderService;
import friender.service.Rules;

import java.io.IOException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;

/** Checks the business rules, file round trip and custom exceptions. Run: java -cp out friender.SelfTest */
public class SelfTest {
    private static int passed;

    public static void main(String[] args) throws Exception {
        Path tmp = copyData(Path.of(args.length > 0 ? args[0] : "data"));
        Database db = new Database(new FileStore(tmp));
        db.load();

        // Domains: exact student domains only.
        check(Rules.findUniversity("ali@siswa.um.edu.my", db).getShortName().equals("UM"), "student domain matches");
        check(Rules.findUniversity("ali@um.edu.my", db) == null, "staff domain is refused");
        check(Rules.findUniversity("not-an-email", db) == null, "non-email is refused");

        // Location privacy.
        double[] r = Rules.roundLocation(3.12345, 101.65432);
        check(Rules.distanceM(3.12345, 101.65432, r[0], r[1]) < 400, "rounding stays near the true spot");
        double[] r2 = Rules.roundLocation(3.1235, 101.6544);
        check(r[0] == r2[0] && r[1] == r2[1], "neighbours share a grid cell");
        check(Rules.roundDistanceKm(320) == 0 && Rules.roundDistanceKm(1400) == 1.5, "distance rounds to 0.5 km");

        // Visibility rules.
        Student me = student("t-me", "u-um", new String[]{"coding", "mamak"});
        Student penangOff = student("t-a", "u-usm", new String[0]);
        Student penangOn = student("t-b", "u-usm", new String[0]);
        penangOn.setUnlimitedRange(true);
        me.setUnlimitedRange(true);
        DiscoverOptions far = new DiscoverOptions(5000, true, "", "");
        check(Rules.canSee(me, penangOff, far, db) < 0, "far student without unlimited is hidden");
        check(Rules.canSee(me, penangOn, far, db) >= 0, "far student with unlimited is shown");
        check(Rules.canSee(me, penangOn, new DiscoverOptions(5000, false, "", ""), db) < 0, "slider mode hides far students");

        Student near = student("t-n", "u-um", new String[0]);
        near.setLocation(3.125, 101.655);
        DiscoverOptions twoKm = new DiscoverOptions(2000, false, "", "");
        check(Rules.canSee(me, near, twoKm, db) >= 0, "nearby student is shown");
        check(new DiscoverOptions(2000, false, "", "", "coding", "").wants(me), "interest search keeps a student who has it");
        check(!new DiscoverOptions(2000, false, "", "", "no-such-interest", "").wants(near), "interest search drops a student without it");
        check(!new DiscoverOptions(2000, false, "", "", "", "gym").wants(near), "looking-for search drops a student who is not looking for it");
        db.addAccount(me);
        db.addAccount(near);
        db.addBlock("t-n", "t-me");
        check(Rules.canSee(me, near, twoKm, db) < 0, "a block in either direction hides");
        Student own = student("t-o", "u-ukm", new String[0]);
        own.setOwnUniOnly(true);
        own.setLocation(3.125, 101.655);
        check(Rules.canSee(me, own, twoKm, db) < 0, "own-uni-only hides from other unis");

        // Polymorphism: the same call answers differently per subclass.
        Account plain = student("t-p", "u-um", new String[0]);
        Account mod = new Moderator("t-m", "m@siswa.um.edu.my", System.currentTimeMillis());
        check(!plain.canModerate() && mod.canModerate(), "only moderators can moderate");
        check(plain.connectsPerDay(System.currentTimeMillis()) == 30 && mod.connectsPerDay(System.currentTimeMillis()) == 100,
                "new students get the lower connect limit, moderators do not");

        // Chat filter: each MessageRule subclass throws its own reason.
        ChatFilter f = new ChatFilter();
        check(reason(f, "hi there", 0) == null, "normal message passes");
        check("contact".equals(reason(f, "whatsapp me 012-345 6789", 0)), "phone number blocked early");
        check("contact".equals(reason(f, "check www.example.com", 1)), "link blocked early");
        check(reason(f, "check www.example.com", 10) == null, "link allowed later");
        check("harassment".equals(reason(f, "you are bodoh", 10)), "abuse blocked");
        check("empty".equals(reason(f, "", 0)), "empty blocked");

        // File format: special characters survive a save and reload.
        String tricky = "a|b;c\\d\nnext line";
        check(Text.unescape(Text.escape(tricky)).equals(tricky), "escape round trip");

        FrienderService svc = new FrienderService(db);
        svc.sendCode("newbie@siswa.um.edu.my");
        try {
            svc.verifyCode("newbie@siswa.um.edu.my", "000000");
            check(false, "wrong code throws");
        } catch (InvalidCodeException e) {
            check("bad_code".equals(e.code()), "wrong code throws InvalidCodeException");
        }
        String token = svc.verifyCode("newbie@siswa.um.edu.my", FrienderService.DEMO_CODE);
        Student newbie = svc.requireStudent(token);
        try {
            svc.requireModerator(token);
            check(false, "students are not moderators");
        } catch (NotAllowedException e) {
            check(true, "students get NotAllowedException on admin actions");
        }

        Database again = new Database(new FileStore(tmp));
        again.load();
        check(again.findAccountByEmail("newbie@siswa.um.edu.my") != null, "new account reloads from accounts.txt");
        check(again.findSession(token) != null, "session reloads from sessions.txt");
        check(again.findAccount("demo") instanceof Moderator, "MODERATOR line reloads as a Moderator");

        svc.deleteAccount(newbie);
        Database after = new Database(new FileStore(tmp));
        after.load();
        check(after.findAccountByEmail("newbie@siswa.um.edu.my") == null, "deleted account is gone after reload");

        String reply = "{\"id\":\"msg_1\",\"content\":[{\"type\":\"text\",\"text\":\"Hi \\\"there\\\"\\nline 2\"}],\"stop_reason\":\"end_turn\"}";
        check(AIHelper.extractText(reply).equals("Hi \"there\"\nline 2"), "AI reply text is read with indexOf/substring");
        String spaced = "{\"content\": [{\"type\": \"thinking\", \"thinking\": \"x\"}, {\"type\": \"text\", \"text\": \"Hai  kawan\"}]}";
        check(AIHelper.extractText(spaced).equals("Hai  kawan"), "spaced JSON from compatible servers is read, spaces inside text kept");
        check(AIHelper.escapeJson("a\"b\\c\nd").equals("a\\\"b\\\\c\\nd"), "prompt is escaped for JSON");

        Path noConfig = tmp.resolve("missing-config.txt");
        Path aiLog = tmp.resolve("ai_log.txt");
        Files.deleteIfExists(aiLog); // the copied data may hold real replies
        AiService offline = new AiService(new AIHelper(noConfig.toFile(), aiLog.toFile()));
        String[] openers;
        try {
            openers = offline.icebreakers("card");
            check(false, "missing key throws AIServiceException");
        } catch (AIServiceException e) {
            openers = AiService.fallbackOpeners("Badminton", "en");
            check(e.getUserMessage().contains("config.txt"), "missing key throws AIServiceException with a clear message");
        }
        check(openers.length == 3 && openers[0].contains("badminton"), "fallback openers keep the feature working");
        check(!Files.exists(aiLog), "nothing is logged when no AI reply was shown");

        System.out.println("ALL " + passed + " CHECKS PASSED");
    }

    private static Student student(String id, String uni, String[] interests) {
        Student s = new Student(id, id + "@test", System.currentTimeMillis());
        s.setUniversityId(uni);
        s.setIdVerified(true);
        s.setProfile("Test", "CS", 1, new String[]{"talk"}, "Hello there friend", interests, 0);
        return s;
    }

    private static String reason(ChatFilter f, String text, int sent) {
        try {
            f.check(text, sent);
            return null;
        } catch (MessageRejectedException e) {
            return e.code();
        }
    }

    private static void check(boolean ok, String what) {
        if (!ok) throw new AssertionError("FAILED: " + what);
        passed++;
        System.out.println("ok - " + what);
    }

    /** Works on a copy so the real data files are never touched by the test. */
    private static Path copyData(Path from) throws IOException {
        Path to = Files.createTempDirectory("friender-test");
        try (DirectoryStream<Path> files = Files.newDirectoryStream(from, "*.txt")) {
            for (Path p : files) Files.copy(p, to.resolve(p.getFileName()));
        }
        return to;
    }
}
