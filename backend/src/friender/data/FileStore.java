package friender.data;

import friender.exception.DataFileException;

import java.io.BufferedReader;
import java.io.IOException;
import java.lang.reflect.Array;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/** Reads and writes the .txt data files. One record per line; see each model's toLine(). */
public class FileStore {
    /** Turns one line back into an object, or throws when the line is damaged. */
    public interface LineReader<T> {
        T read(String line, int lineNo) throws DataFileException;
    }

    private final Path dir;
    private int skipped;

    public FileStore(Path dir) {
        this.dir = dir;
    }

    public Path getDir() {
        return dir;
    }

    /** Lines that could not be read during the last load. */
    public int getSkipped() {
        return skipped;
    }

    /**
     * Loads every line of a file into an array sized to fit. A missing file means "no records yet".
     * A damaged line is reported and skipped, so one bad line cannot stop the server from starting.
     */
    @SuppressWarnings("unchecked")
    public <T> T[] read(String file, LineReader<T> reader, Class<T> type) throws IOException {
        T[] out = (T[]) Array.newInstance(type, 16);
        int count = 0;
        Path p = dir.resolve(file);
        if (Files.exists(p)) {
            try (BufferedReader in = Files.newBufferedReader(p, StandardCharsets.UTF_8)) {
                String line;
                int lineNo = 0;
                while ((line = in.readLine()) != null) {
                    lineNo++;
                    if (line.isBlank() || line.startsWith("#")) continue;
                    try {
                        T item = reader.read(line, lineNo);
                        if (count == out.length) out = ArrayUtil.grow(out);
                        out[count++] = item;
                    } catch (DataFileException e) {
                        skipped++;
                        System.err.println("[load] skipped " + e.getMessage());
                    }
                }
            }
        }
        T[] exact = (T[]) Array.newInstance(type, count);
        System.arraycopy(out, 0, exact, 0, count);
        return exact;
    }

    /** Writes to a temp file first, then swaps it in, so a crash mid-write never leaves half a file. */
    public void write(String file, String content) throws IOException {
        Files.createDirectories(dir);
        Path tmp = dir.resolve(file + ".tmp");
        Files.writeString(tmp, content, StandardCharsets.UTF_8);
        Files.move(tmp, dir.resolve(file), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
    }
}
