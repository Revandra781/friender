package friender.api;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import friender.data.Database;
import friender.exception.AIServiceException;
import friender.exception.FrienderException;
import friender.exception.MessageRejectedException;
import friender.exception.InvalidCodeException;
import friender.exception.InvalidInputException;
import friender.model.*;
import friender.service.AiService;
import friender.service.DiscoverOptions;
import friender.service.FrienderService;
import friender.service.Rules;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.concurrent.Executors;

/**
 * The bridge between the web frontend and the Java backend. Every screen sends
 * POST /api/<action> with a JSON body; the answer is JSON. Sign-in travels in an HttpOnly cookie.
 */
public class ApiServer {
    public static final String COOKIE = "friender_session";
    private static final int MAX_BODY = 2_000_000; // a 720 px JPEG as a data URL fits well under this

    private final FrienderService service;
    private final AiService ai;
    private final Path reportsDir;
    private final HttpServer server;

    public ApiServer(FrienderService service, AiService ai, int port, Path reportsDir) throws IOException {
        this.service = service;
        this.ai = ai;
        this.reportsDir = reportsDir;
        this.server = HttpServer.create(new InetSocketAddress("127.0.0.1", port), 0);
        server.createContext("/api/", this::handle);
        // AI calls take seconds; a small pool keeps other requests moving meanwhile.
        server.setExecutor(Executors.newFixedThreadPool(8));
    }

    public void start() {
        server.start();
    }

    /** What a handler sends back: a status, a JSON body and an optional Set-Cookie value. */
    private static class Reply {
        int status = 200;
        String json = "{}";
        String cookie;
    }

    private void handle(HttpExchange ex) throws IOException {
        Reply r = new Reply();
        try {
            if (!"POST".equals(ex.getRequestMethod())) {
                r.status = 405;
                r.json = "{\"error\":\"method_not_allowed\"}";
            } else {
                String action = ex.getRequestURI().getPath().substring("/api/".length());
                JsonObject body = JsonParser.object(readBody(ex));
                route(action, body, token(ex), r);
            }
        } catch (FrienderException e) {
            // Every custom exception ends here and becomes {"error": code} with its own status.
            r.status = e.status();
            r.json = new JsonBuilder().beginObject().field("error", e.code()).endObject().toString();
        } catch (RuntimeException | IOException e) {
            System.err.println("[api] " + ex.getRequestURI() + " failed: " + e);
            r.status = 500;
            r.json = "{\"error\":\"server_error\"}";
        }
        byte[] out = r.json.getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        ex.getResponseHeaders().set("Cache-Control", "no-store");
        if (r.cookie != null) ex.getResponseHeaders().add("Set-Cookie", r.cookie);
        ex.sendResponseHeaders(r.status, out.length);
        try (OutputStream os = ex.getResponseBody()) {
            os.write(out);
        }
    }

    private void route(String action, JsonObject b, String token, Reply r) throws FrienderException, IOException {
        JsonBuilder j = new JsonBuilder();
        switch (action) {
            // -- open to everyone --
            case "universities" -> {
                Database db = service.db();
                j.beginArray();
                synchronized (service) {
                    for (int i = 0; i < db.getUniversityCount(); i++) Views.university(j, db.getUniversities()[i]);
                }
                j.endArray();
            }
            case "interests" -> {
                Database db = service.db();
                j.beginArray();
                synchronized (service) {
                    for (int i = 0; i < db.getInterestCount(); i++) Views.interest(j, db.getInterests()[i]);
                }
                j.endArray();
            }
            case "match-university" -> {
                University u = service.matchUniversity(b.str("email"));
                if (u == null) j.value((String) null);
                else Views.university(j, u);
            }
            case "request-university" -> {
                service.requestUniversity(b.str("uniName"), b.str("domain"));
                j.beginObject().endObject();
            }
            case "send-code" -> {
                service.sendCode(b.str("email"));
                j.beginObject().endObject();
            }
            case "verify-code" -> {
                // A wrong code is an expected answer, not a failure: report ok:false with the reason.
                try {
                    String t = service.verifyCode(b.str("email"), b.str("code"));
                    r.cookie = COOKIE + "=" + t + "; Path=/; HttpOnly; SameSite=Lax; Max-Age=31536000";
                    j.beginObject().field("ok", true).endObject();
                } catch (InvalidCodeException e) {
                    j.beginObject().field("ok", false).field("error", e.code()).endObject();
                }
            }
            case "nickname" -> j.beginObject().field("nickname", Rules.randomNickname()).endObject();
            case "sign-out" -> {
                service.signOut(token);
                r.cookie = COOKIE + "=; Path=/; HttpOnly; SameSite=Lax; Max-Age=0";
                j.beginObject().endObject();
            }
            case "me" -> {
                Account a = service.accountFor(token);
                if (a instanceof Student s) {
                    synchronized (service) {
                        Views.me(j, s, service.db());
                    }
                } else j.value((String) null);
            }
            case "my-id" -> {
                Account a = service.accountFor(token);
                j.beginObject().field("id", a instanceof Student s && s.hasProfile() ? s.getId() : null).endObject();
            }
            default -> studentRoute(action, b, token, j, r);
        }
        r.json = j.toString();
    }

    /** Actions that need a signed-in student. */
    private void studentRoute(String action, JsonObject b, String token, JsonBuilder j, Reply r) throws FrienderException, IOException {
        Student me = service.requireStudent(token);
        switch (action) {
            case "start-id" -> {
                service.startIdVerification(me);
                j.beginObject().field("url", (String) null).endObject();
            }
            case "save-profile" -> {
                service.saveProfile(me, b.str("nickname"), b.str("faculty"), (int) b.num("year", 0), b.strings("lookingFor"),
                        b.str("prompt"), b.strings("interests"), (int) b.num("palette", -1));
                j.beginObject().endObject();
            }
            case "update-settings" -> {
                for (String name : FrienderService.SETTINGS) {
                    if (b.has(name)) service.setSetting(me, name, b.bool(name));
                }
                j.beginObject().endObject();
            }
            case "set-location" -> {
                service.setLocation(me, b.num("lat", Double.NaN), b.num("lng", Double.NaN));
                j.beginObject().endObject();
            }
            case "discover" -> {
                Card[] cards = service.discover(me, new DiscoverOptions(b.num("radiusM", 2000), b.bool("unlimited"),
                        b.str("state"), b.str("universityId"), b.str("interest"), b.str("lookingFor")));
                j.beginArray();
                for (Card c : cards) Views.card(j, c);
                j.endArray();
            }
            case "swipe" -> {
                Match m = service.swipe(me, b.str("id"), b.str("action"));
                if (m == null) j.value((String) null);
                else synchronized (service) {
                    Views.matchSummary(j, me, m, service.db());
                }
            }
            case "matches" -> {
                Match[] list = service.matches(me);
                j.beginArray();
                synchronized (service) {
                    for (Match m : list) Views.matchSummary(j, me, m, service.db());
                }
                j.endArray();
            }
            case "messages" -> {
                Message[] list = service.messages(me, b.str("matchId"));
                j.beginArray();
                for (Message m : list) Views.message(j, m);
                j.endArray();
            }
            case "send-message" -> {
                try {
                    Message m = service.sendMessage(me, b.str("matchId"), b.str("body"));
                    j.beginObject().field("ok", true).key("message");
                    Views.message(j, m);
                    j.endObject();
                } catch (MessageRejectedException e) {
                    // The chat screen shows a specific hint for each reason.
                    j.beginObject().field("ok", false).field("error", e.code()).endObject();
                }
            }
            case "consent-reveal" -> {
                service.consentReveal(me, b.str("matchId"));
                j.beginObject().endObject();
            }
            case "photo" -> j.beginObject().field("url", service.photo(me, b.str("userId"))).endObject();
            case "upload-photo" -> {
                service.uploadPhoto(me, b.str("dataUrl"));
                j.beginObject().endObject();
            }
            case "remove-photo" -> {
                service.removePhoto(me);
                j.beginObject().endObject();
            }
            case "report" -> {
                service.report(me, b.str("userId"), b.str("reason"), b.str("details"));
                j.beginObject().endObject();
            }
            case "block" -> {
                service.block(me, b.str("userId"));
                j.beginObject().endObject();
            }
            case "blocked-count" -> j.beginObject().field("count", service.blockedCount(me)).endObject();
            case "delete-account" -> {
                service.deleteAccount(me);
                r.cookie = COOKIE + "=; Path=/; HttpOnly; SameSite=Lax; Max-Age=0";
                j.beginObject().endObject();
            }
            case "ai/icebreakers" -> {
                String lang = "ms".equals(b.str("lang")) ? "ms" : "en";
                String prompt = service.icebreakerPrompt(me, b.str("userId"), lang);
                String[] openers;
                String fallback = null;
                try {
                    openers = ai.icebreakers(prompt);
                } catch (AIServiceException e) {
                    // Fallback: simple openers without AI, plus the reason, so the chat keeps working.
                    openers = AiService.fallbackOpeners(service.firstSharedLabel(me, b.str("userId"), lang), lang);
                    fallback = e.getUserMessage();
                }
                j.beginObject().field("openers", openers).field("fallback", fallback).endObject();
            }
            case "ai/rank" -> {
                String lang = "ms".equals(b.str("lang")) ? "ms" : "en";
                AiService.RankPick[] picks = new AiService.RankPick[0];
                String fallback = null;
                try {
                    picks = ai.rank(service.rankPrompt(me, b.strings("ids"), lang));
                } catch (AIServiceException e) {
                    // Fallback: Discover keeps its normal order.
                    fallback = e.getUserMessage();
                }
                j.beginObject().key("ranked").beginArray();
                for (AiService.RankPick p : picks) {
                    j.beginObject().field("id", p.id).field("score", p.score).field("reason", p.reason).endObject();
                }
                j.endArray().field("fallback", fallback).endObject();
            }
            default -> adminRoute(action, b, token, j);
        }
    }

    /** Moderation actions. requireModerator() throws NotAllowedException for ordinary students. */
    private void adminRoute(String action, JsonObject b, String token, JsonBuilder j) throws FrienderException, IOException {
        if (!action.startsWith("admin/")) throw new InvalidInputException("unknown_action");
        service.requireModerator(token);
        switch (action) {
            case "admin/overview" -> {
                synchronized (service) {
                    Views.adminOverview(j, service.db());
                }
                return;
            }
            case "admin/set-status" -> service.setStatus(b.str("userId"), b.str("status"));
            case "admin/resolve-report" -> service.resolveReport(b.str("id"));
            case "admin/add-domain" -> service.addDomain(b.str("universityId"), b.str("domain"));
            case "admin/approve-request" -> {
                JsonObject u = b.obj("uni");
                service.approveRequest(b.str("id"), u.str("name"), u.str("shortName"), u.str("state"), u.str("city"),
                        u.num("lat", Double.NaN), u.num("lng", Double.NaN));
            }
            case "admin/export-report" -> {
                Path file = service.writeSummaryReport(reportsDir);
                j.beginObject().field("file", file.toAbsolutePath().toString()).endObject();
                return;
            }
            case "admin/reject-request" -> service.rejectRequest(b.str("id"));
            default -> throw new InvalidInputException("unknown_action");
        }
        j.beginObject().endObject();
    }

    private static String token(HttpExchange ex) {
        String header = ex.getRequestHeaders().getFirst("Cookie");
        if (header == null) return null;
        for (String part : header.split(";")) {
            String p = part.trim();
            if (p.startsWith(COOKIE + "=")) return p.substring(COOKIE.length() + 1);
        }
        return null;
    }

    private static String readBody(HttpExchange ex) throws IOException, InvalidInputException {
        try (InputStream in = ex.getRequestBody()) {
            byte[] bytes = in.readNBytes(MAX_BODY + 1);
            if (bytes.length > MAX_BODY) throw new InvalidInputException("too_large");
            return new String(bytes, StandardCharsets.UTF_8);
        }
    }
}
