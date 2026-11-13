package nangorblast.util;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

import nangorblast.view.UIMode;

/**
 * Konfigurasi permainan yang dibaca dari {@code config/game.properties}.
 * Objek ini immutable; gunakan {@link #withUiMode(UIMode)} untuk menimpa mode tampilan.
 */
public final class GameConfig {

    public static final Path DEFAULT_PATH = Path.of("config", "game.properties");

    private final Path configDir;
    private final UIMode uiMode;
    private final String mapFile;
    private final int tickMillis;
    private final int timerSeconds;
    private final int playerCount;

    private GameConfig(Path configDir, UIMode uiMode, String mapFile,
                       int tickMillis, int timerSeconds, int playerCount) {
        this.configDir = configDir;
        this.uiMode = uiMode;
        this.mapFile = mapFile;
        this.tickMillis = tickMillis;
        this.timerSeconds = timerSeconds;
        this.playerCount = playerCount;
    }

    /** Membaca konfigurasi dari file .properties. */
    public static GameConfig load(Path path) throws ConfigException {
        if (!Files.isRegularFile(path)) {
            throw new ConfigException("File konfigurasi tidak ditemukan: " + path.toAbsolutePath()
                    + " (jalankan program dari root repository)");
        }
        Properties props = new Properties();
        try (Reader reader = Files.newBufferedReader(path)) {
            props.load(reader);
        } catch (IOException e) {
            throw new ConfigException("Gagal membaca file konfigurasi: " + path, e);
        }
        Path dir = path.toAbsolutePath().getParent();
        return fromProperties(props, dir);
    }

    /** Membuat konfigurasi dari Properties (berguna untuk unit test). */
    public static GameConfig fromProperties(Properties props, Path configDir) throws ConfigException {
        UIMode mode = UIMode.parse(props.getProperty("ui.mode", "cli"));
        String mapFile = props.getProperty("map.file", "maps/map_a.txt").trim();
        int tick = positiveInt(props, "tick.ms", 100);
        int timer = positiveInt(props, "timer.seconds", 300);
        int players = positiveInt(props, "player.count", 1);
        if (players > 2) {
            throw new ConfigException("player.count maksimal 2, didapat: " + players);
        }
        return new GameConfig(configDir, mode, mapFile, tick, timer, players);
    }

    private static int positiveInt(Properties props, String key, int defaultValue) throws ConfigException {
        String raw = props.getProperty(key);
        if (raw == null) {
            return defaultValue;
        }
        try {
            int value = Integer.parseInt(raw.trim());
            if (value <= 0) {
                throw new ConfigException(key + " harus bilangan positif, didapat: " + raw);
            }
            return value;
        } catch (NumberFormatException e) {
            throw new ConfigException(key + " harus berupa angka, didapat: " + raw, e);
        }
    }

    public GameConfig withUiMode(UIMode mode) {
        return new GameConfig(configDir, mode, mapFile, tickMillis, timerSeconds, playerCount);
    }

    public UIMode uiMode() {
        return uiMode;
    }

    /** Path absolut file map, di-resolve relatif terhadap folder config. */
    public Path mapPath() {
        return configDir.resolve(mapFile);
    }

    public int tickMillis() {
        return tickMillis;
    }

    public int timerSeconds() {
        return timerSeconds;
    }

    public int playerCount() {
        return playerCount;
    }

    /** Jumlah tick dalam satu detik, untuk konversi durasi di spesifikasi ke tick. */
    public int ticksPerSecond() {
        return Math.max(1, 1000 / tickMillis);
    }
}
