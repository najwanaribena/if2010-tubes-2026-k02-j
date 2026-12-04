package nangorblast.model.leaderboard;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import nangorblast.model.game.Difficulty;

/**
 * BX4 - Penyimpanan skor tertinggi mode 1 player yang bertahan lintas sesi.
 *
 * <p>Disimpan sebagai file teks di {@code data/leaderboard.txt} (satu entri per baris dengan
 * format {@code NAMA|SKOR|WIN/LOSE|KESULITAN}; baris lama tanpa kesulitan dibaca sebagai NORMAL). Menyimpan maksimal {@value #MAX_ENTRIES} skor tertinggi.
 * File yang hilang atau baris rusak diabaikan dengan aman supaya game tetap bisa dimainkan.
 *
 * <p>Thread-safe.
 */
public final class LeaderboardStore {

    /** Lokasi default relatif terhadap folder tempat game dijalankan (sejajar achievements). */
    public static final Path DEFAULT_PATH = Path.of("data", "leaderboard.txt");

    public static final int MAX_ENTRIES = 10;
    public static final int MAX_NAME_LENGTH = 12;

    private static final Logger log = LoggerFactory.getLogger(LeaderboardStore.class);
    private static final String SEPARATOR = "|";

    private final Path file;
    private final List<LeaderboardEntry> entries = new ArrayList<>();

    private LeaderboardStore(Path file) {
        this.file = file;
    }

    /** Memuat leaderboard dari {@code file}; jika belum ada, dimulai kosong. */
    public static LeaderboardStore load(Path file) {
        LeaderboardStore store = new LeaderboardStore(file);
        if (file != null && Files.isRegularFile(file)) {
            try {
                List<String> lines = Files.readAllLines(file, StandardCharsets.UTF_8);
                for (String line : lines) {
                    LeaderboardEntry parsed = parseLine(line);
                    if (parsed != null) {
                        store.entries.add(parsed);
                    }
                }
                store.sortAndTrim();
                log.info("Leaderboard dimuat: {} entri dari {}", store.entries.size(), file);
            } catch (IOException e) {
                log.warn("File leaderboard {} tidak bisa dibaca, dimulai dari kosong", file, e);
            }
        }
        return store;
    }

    /** Leaderboard hanya di memori tanpa menulis disk (untuk unit test). */
    public static LeaderboardStore inMemory() {
        return new LeaderboardStore(null);
    }

    /**
     * Mencatat hasil permainan baru ke leaderboard.
     *
     * @return peringkat 1-based ({@code 1..MAX_ENTRIES}) jika masuk daftar, atau {@code -1} jika tidak masuk
     */
    public synchronized int record(String rawPlayerName, int score, boolean win) {
        return record(rawPlayerName, score, win, Difficulty.defaultDifficulty());
    }

    /**
     * Mencatat hasil permainan baru beserta tingkat kesulitannya (BX2).
     *
     * @return peringkat 1-based ({@code 1..MAX_ENTRIES}) jika masuk daftar, atau {@code -1} jika tidak masuk
     */
    public synchronized int record(String rawPlayerName, int score, boolean win, Difficulty difficulty) {
        String name = normalizeName(rawPlayerName);
        int safeScore = Math.max(0, score);
        LeaderboardEntry entry = new LeaderboardEntry(name, safeScore, win, difficulty);

        entries.add(entry);
        sortAndTrim();
        saveToDisk();

        int rank = -1;
        for (int i = 0; i < entries.size(); i++) {
            if (entries.get(i) == entry) {
                rank = i + 1;
                break;
            }
        }
        log.info("Skor dicatat ke leaderboard: {} ({}, {}, {}) -> peringkat {}",
                name, safeScore, win ? "WIN" : "LOSE", entry.difficulty(), rank);
        return rank;
    }

    /** Mengembalikan salinan immutable dari entri skor tertinggi (terurut dari peringkat 1). */
    public synchronized List<LeaderboardEntry> topEntries() {
        return List.copyOf(entries);
    }

    /** Menghapus seluruh skor di leaderboard. */
    public synchronized void reset() {
        entries.clear();
        saveToDisk();
        log.info("Leaderboard di-reset");
    }

    /**
     * Membersihkan nama pemain: huruf kapital, hanya karakter {@code A-Z, 0-9, spasi, '-', '_'},
     * maksimal {@value #MAX_NAME_LENGTH} karakter. Jika kosong, memakai {@code "PLAYER"}.
     */
    public static String normalizeName(String raw) {
        if (raw == null) {
            return "PLAYER";
        }
        StringBuilder cleaned = new StringBuilder();
        for (char ch : raw.trim().toCharArray()) {
            if (isAllowedNameChar(ch)) {
                cleaned.append(Character.toUpperCase(ch));
            }
        }
        String collapsed = cleaned.toString().replaceAll("\\s+", " ").trim();
        if (collapsed.isEmpty()) {
            return "PLAYER";
        }
        if (collapsed.length() > MAX_NAME_LENGTH) {
            return collapsed.substring(0, MAX_NAME_LENGTH).trim();
        }
        return collapsed;
    }

    /** Memeriksa apakah karakter diperbolehkan dalam input nama pemain. */
    public static boolean isAllowedNameChar(char ch) {
        return (ch >= 'a' && ch <= 'z')
                || (ch >= 'A' && ch <= 'Z')
                || (ch >= '0' && ch <= '9')
                || ch == ' ' || ch == '-' || ch == '_';
    }

    private void sortAndTrim() {
        Collections.sort(entries);
        while (entries.size() > MAX_ENTRIES) {
            entries.remove(entries.size() - 1);
        }
    }

    private void saveToDisk() {
        if (file == null) {
            return;
        }
        try {
            Path parent = file.toAbsolutePath().getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            List<String> lines = new ArrayList<>(entries.size());
            for (LeaderboardEntry entry : entries) {
                lines.add(entry.playerName() + SEPARATOR + entry.score() + SEPARATOR
                        + (entry.win() ? "WIN" : "LOSE") + SEPARATOR + entry.difficulty().name());
            }
            Path tmp = file.resolveSibling(file.getFileName() + ".tmp");
            Files.write(tmp, lines, StandardCharsets.UTF_8);
            try {
                Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (IOException e) {
                Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException e) {
            log.warn("Gagal menyimpan leaderboard ke {}", file, e);
        }
    }

    private static LeaderboardEntry parseLine(String line) {
        if (line == null || line.isBlank()) {
            return null;
        }
        String[] parts = line.split("\\|", -1);
        if (parts.length < 2) {
            return null;
        }
        String name = normalizeName(parts[0]);
        int score;
        try {
            score = Integer.parseInt(parts[1].trim());
        } catch (NumberFormatException e) {
            return null;
        }
        if (score < 0) {
            return null;
        }
        boolean win = parts.length >= 3 && "WIN".equalsIgnoreCase(parts[2].trim());
        Difficulty difficulty = parts.length >= 4 ? parseDifficulty(parts[3]) : Difficulty.defaultDifficulty();
        return new LeaderboardEntry(name, score, win, difficulty);
    }

    private static Difficulty parseDifficulty(String text) {
        try {
            return Difficulty.valueOf(text.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            return Difficulty.defaultDifficulty();
        }
    }
}
