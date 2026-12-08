package friender;

import friender.api.ApiServer;
import friender.console.ConsoleMenu;
import friender.data.Database;
import friender.data.FileStore;
import friender.service.AIHelper;
import friender.service.AiService;
import friender.service.FrienderService;

import java.nio.file.Path;

/**
 * Starts Friender: loads every .txt file from the data folder, serves the web GUI's API on port 8080,
 * then opens the text menu in this terminal.
 * Usage: java -cp out friender.Main [dataFolder] [port]
 */
public class Main {
    public static void main(String[] args) throws Exception {
        Path dataDir = Path.of(args.length > 0 ? args[0] : "data").toAbsolutePath();
        int port = args.length > 1 ? Integer.parseInt(args[1]) : 8080;
        Path reportsDir = Path.of("reports").toAbsolutePath();

        FileStore files = new FileStore(dataDir);
        Database db = new Database(files);
        db.load();
        System.out.println("Loaded " + db.getAccountCount() + " accounts, " + db.getUniversityCount() + " universities, "
                + db.getMatchCount() + " matches from " + dataDir
                + (files.getSkipped() > 0 ? " (" + files.getSkipped() + " damaged lines skipped)" : ""));

        AIHelper helper = new AIHelper(Path.of("config.txt").toFile(), dataDir.resolve("ai_log.txt").toFile());
        System.out.println(helper.hasKey()
                ? "AI key found in config.txt (model " + helper.model() + " at " + helper.baseUrl() + ")"
                : "No AI key in config.txt: AI features will show simple fallback suggestions.");
        AiService ai = new AiService(helper);
        FrienderService service = new FrienderService(db);

        new ApiServer(service, ai, port, reportsDir).start();
        System.out.println("Web API running on http://localhost:" + port + "/api/ (open the GUI at http://localhost:3000)");

        new ConsoleMenu(service, ai, reportsDir).run();
    }
}
