package friender.service;

import friender.exception.AIServiceException;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.io.PrintWriter;
import java.net.HttpURLConnection;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Scanner;

/**
 * The only class that talks to the AI. Every AI request in Friender goes through ask(prompt).
 * Uses java.net.HttpURLConnection and builds/reads JSON with plain String methods (indexOf, substring).
 * The API key, and optionally another Anthropic-compatible server and model, are read from config.txt.
 */
public class AIHelper {
    private static final String DEFAULT_BASE_URL = "https://api.anthropic.com";
    private static final String DEFAULT_MODEL = "claude-opus-5-5";
    private static final int MAX_TOKENS = 4000;

    private final String apiKey;
    private final String baseUrl;
    private final String model;
    private final File logFile;

    /**
     * @param configFile config.txt with ANTHROPIC_API_KEY=..., and optional ANTHROPIC_BASE_URL=... and ANTHROPIC_MODEL=...
     * @param logFile    every AI reply is appended here, e.g. data/ai_log.txt
     */
    public AIHelper(File configFile, File logFile) {
        String key = readSetting(configFile, "ANTHROPIC_API_KEY");
        this.apiKey = key == null || key.startsWith("paste-") ? null : key;
        String url = readSetting(configFile, "ANTHROPIC_BASE_URL");
        this.baseUrl = url == null ? DEFAULT_BASE_URL : (url.endsWith("/") ? url.substring(0, url.length() - 1) : url);
        String m = readSetting(configFile, "ANTHROPIC_MODEL");
        this.model = m == null ? DEFAULT_MODEL : m;
        this.logFile = logFile;
    }

    /** The model name sent with each request. */
    public String model() {
        return model;
    }

    /** The server the requests go to. */
    public String baseUrl() {
        return baseUrl;
    }

    /** Only Anthropic's own API knows the newer request fields; other compatible servers get a plain request. */
    private boolean official() {
        return DEFAULT_BASE_URL.equals(baseUrl);
    }

    /** True when config.txt holds a key. It does not prove the key works or that the internet is up. */
    public boolean hasKey() {
        return apiKey != null;
    }

    /**
     * Sends one prompt and returns the AI's text reply.
     * @throws AIServiceException when there is no key, no connection, or the service refuses or fails
     */
    public String ask(String prompt) throws AIServiceException {
        if (apiKey == null) {
            throw new AIServiceException("AI is not set up: add your key to config.txt.");
        }
        String body = "{\"model\":\"" + escapeJson(model) + "\","
                + "\"max_tokens\":" + MAX_TOKENS + ","
                + (official() ? "\"fallbacks\":\"default\",\"output_config\":{\"effort\":\"low\"}," : "")
                + "\"messages\":[{\"role\":\"user\",\"content\":\"" + escapeJson(prompt) + "\"}]}";

        HttpURLConnection con = null;
        try {
            con = (HttpURLConnection) URI.create(baseUrl + "/v1/messages").toURL().openConnection();
            con.setRequestMethod("POST");
            con.setConnectTimeout(10_000);
            con.setReadTimeout(90_000);
            con.setDoOutput(true);
            con.setRequestProperty("content-type", "application/json");
            con.setRequestProperty("x-api-key", apiKey);
            if (official()) {
                con.setRequestProperty("anthropic-version", "2026-10-21");
                con.setRequestProperty("anthropic-beta", "server-side-fallback-2026-07-01");
            } else {
                con.setRequestProperty("anthropic-version", "2023-06-01");
            }
            try (OutputStream out = con.getOutputStream()) {
                out.write(body.getBytes(StandardCharsets.UTF_8));
            }

            int status = con.getResponseCode();
            String reply = readAll(status < 400 ? con.getInputStream() : con.getErrorStream());
            if (status == 401 || status == 403) throw new AIServiceException("The AI key in config.txt was rejected.");
            if (status == 429 || status == 529) throw new AIServiceException("The AI service is busy. Try again in a minute.");
            if (status != 200) {
                System.err.println("[ai] HTTP " + status + ": " + reply.substring(0, Math.min(300, reply.length())).trim());
                throw new AIServiceException("The AI service returned an error (HTTP " + status + ").");
            }

            String text = extractText(reply);
            log(text);
            return text;
        } catch (IOException e) {
            throw new AIServiceException("Cannot reach the AI service. Check the internet connection.");
        } finally {
            if (con != null) con.disconnect();
        }
    }

    /** Finds the first text block in the reply, e.g. {"type":"text","text":"..."}, and returns its text. */
    public static String extractText(String json) throws AIServiceException {
        json = removeSpaces(json);
        if (json.indexOf("\"stop_reason\":\"refusal\"") >= 0) {
            throw new AIServiceException("The AI declined to answer this one.");
        }
        int block = json.indexOf("\"type\":\"text\"");
        if (block < 0) throw new AIServiceException("The AI reply had no text in it.");
        int key = json.indexOf("\"text\":\"", block + "\"type\":\"text\"".length());
        if (key < 0) throw new AIServiceException("The AI reply had no text in it.");
        return readJsonString(json, key + "\"text\":\"".length());
    }

    /** Drops whitespace outside JSON strings, so "type": "text" and "type":"text" look the same to indexOf. */
    static String removeSpaces(String json) {
        StringBuilder b = new StringBuilder(json.length());
        boolean inString = false;
        for (int i = 0; i < json.length(); i++) {
            char c = json.charAt(i);
            if (inString) {
                b.append(c);
                if (c == '\\' && i + 1 < json.length()) b.append(json.charAt(++i));
                else if (c == '"') inString = false;
            } else if (c == '"') {
                inString = true;
                b.append(c);
            } else if (!Character.isWhitespace(c)) {
                b.append(c);
            }
        }
        return b.toString();
    }

    /** Reads a JSON string starting just after its opening quote, undoing escapes, up to the closing quote. */
    static String readJsonString(String json, int start) {
        StringBuilder b = new StringBuilder();
        int i = start;
        while (i < json.length()) {
            char c = json.charAt(i);
            if (c == '"') break;
            if (c == '\\' && i + 1 < json.length()) {
                char e = json.charAt(i + 1);
                switch (e) {
                    case 'n' -> b.append('\n');
                    case 't' -> b.append('\t');
                    case 'r' -> b.append('\r');
                    case 'b' -> b.append('\b');
                    case 'f' -> b.append('\f');
                    case 'u' -> {
                        b.append((char) Integer.parseInt(json.substring(i + 2, i + 6), 16));
                        i += 4;
                    }
                    default -> b.append(e); // \" \\ \/
                }
                i += 2;
            } else {
                b.append(c);
                i++;
            }
        }
        return b.toString();
    }

    /** Escapes text so it can sit inside a JSON string. */
    public static String escapeJson(String s) {
        StringBuilder b = new StringBuilder(s.length() + 16);
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '"' -> b.append("\\\"");
                case '\\' -> b.append("\\\\");
                case '\n' -> b.append("\\n");
                case '\r' -> b.append("\\r");
                case '\t' -> b.append("\\t");
                default -> {
                    if (c < 0x20) b.append(String.format("\\u%04x", (int) c));
                    else b.append(c);
                }
            }
        }
        return b.toString();
    }

    /** Appends one line per reply: time | reply, with line breaks written as \n. */
    private void log(String reply) {
        try (PrintWriter out = new PrintWriter(new FileWriter(logFile, StandardCharsets.UTF_8, true))) {
            out.println(Instant.now() + " | " + reply.replace("\r", "").replace("\n", "\\n"));
        } catch (IOException e) {
            System.err.println("[ai] could not write " + logFile + ": " + e.getMessage());
        }
    }

    private static String readAll(InputStream in) throws IOException {
        if (in == null) return "";
        StringBuilder b = new StringBuilder();
        try (BufferedReader r = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
            String line;
            while ((line = r.readLine()) != null) b.append(line).append('\n');
        }
        return b.toString();
    }

    /** Reads NAME=value from config.txt, skipping # comments. Returns null when the file or the value is missing. */
    private static String readSetting(File configFile, String name) {
        try (Scanner in = new Scanner(configFile, StandardCharsets.UTF_8)) {
            while (in.hasNextLine()) {
                String line = in.nextLine().trim();
                if (line.startsWith("#") || !line.startsWith(name + "=")) continue;
                String value = line.substring(name.length() + 1).trim();
                return value.isEmpty() ? null : value;
            }
        } catch (IOException e) {
            return null;
        }
        return null;
    }
}
