package nangorblast.model.achievement;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Collections;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.Properties;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import nangorblast.model.powerup.PowerUpType;

/**
 * BX6 - Progres achievement yang tetap tersimpan setelah game ditutup.
 *
 * <p>Disimpan sebagai file properties. Penyimpanan berjalan di thread terpisah supaya
 * listener event (yang memegang lock GameContext) tidak pernah menunggu disk. File yang
 * rusak atau tidak bisa dibaca dianggap kosong; game tetap bisa dimainkan.
 *
 * <p>Thread-safe.
 */
public final class AchievementStore implements AutoCloseable {

    /** Lokasi default, relatif terhadap folder tempat game dijalankan. */
    public static final Path DEFAULT_PATH = Path.of("data", "achievements.properties");

    private static final Logger log = LoggerFactory.getLogger(AchievementStore.class);

    private static final String KEY_UNLOCKED = "unlocked";
    private static final String KEY_BOMBS = "bombs.placed";
    private static final String KEY_POWER_UPS = "powerups.collected";
    private static final long CLOSE_TIMEOUT_MS = 2000;

    /** Isi progres pada satu saat, untuk ditampilkan di layar Achievements. */
    public record Snapshot(Set<Achievement> unlocked, int bombsPlaced, Set<PowerUpType> powerUpsCollected) {

        public Snapshot {
            unlocked = Collections.unmodifiableSet(copyOf(unlocked, Achievement.class));
            powerUpsCollected = Collections.unmodifiableSet(copyOf(powerUpsCollected, PowerUpType.class));
        }

        public boolean isUnlocked(Achievement achievement) {
            return unlocked.contains(achievement);
        }
    }

    private final Path file;
    private final ExecutorService saver;
    private final AtomicBoolean savePending = new AtomicBoolean();

    private final Set<Achievement> unlocked = EnumSet.noneOf(Achievement.class);
    private final Set<PowerUpType> powerUpsCollected = EnumSet.noneOf(PowerUpType.class);
    private int bombsPlaced;

    private AchievementStore(Path file) {
        this.file = file;
        this.saver = file == null ? null : Executors.newSingleThreadExecutor(runnable -> {
            Thread thread = new Thread(runnable, "achievement-save");
            thread.setDaemon(true);
            return thread;
        });
    }

    /** Memuat progres dari {@code file}; jika file belum ada, progres dimulai dari kosong. */
    public static AchievementStore load(Path file) {
        AchievementStore store = new AchievementStore(file);
        if (Files.exists(file)) {
            try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
                Properties props = new Properties();
                props.load(reader);
                store.read(props);
                log.info("Achievement dimuat: {} terbuka", store.unlocked.size());
            } catch (IOException | IllegalArgumentException e) {
                log.warn("File achievement {} tidak bisa dibaca, progres dimulai dari kosong", file, e);
            }
        }
        return store;
    }

    /** Progres yang tidak disimpan ke file (untuk test). */
    public static AchievementStore inMemory() {
        return new AchievementStore(null);
    }

    // ---- perubahan ----

    /** @return true jika achievement baru terbuka sekarang, false jika sudah terbuka sebelumnya */
    public boolean unlock(Achievement achievement) {
        boolean added;
        synchronized (this) {
            added = unlocked.add(achievement);
        }
        if (added) {
            scheduleSave();
        }
        return added;
    }

    /** Menambah hitungan bomb yang pernah dipasang. @return total setelah ditambah */
    public int recordBombPlaced() {
        int total;
        synchronized (this) {
            total = ++bombsPlaced;
        }
        scheduleSave();
        return total;
    }

    /** Mencatat jenis Power-Up yang pernah diambil. @return jumlah jenis berbeda setelah dicatat */
    public int recordPowerUp(PowerUpType type) {
        boolean added;
        int total;
        synchronized (this) {
            added = powerUpsCollected.add(type);
            total = powerUpsCollected.size();
        }
        if (added) {
            scheduleSave();
        }
        return total;
    }

    /** Menghapus seluruh progres (tombol Reset di layar Achievements). */
    public void reset() {
        synchronized (this) {
            unlocked.clear();
            powerUpsCollected.clear();
            bombsPlaced = 0;
        }
        scheduleSave();
    }

    // ---- baca ----

    public synchronized boolean isUnlocked(Achievement achievement) {
        return unlocked.contains(achievement);
    }

    public synchronized Snapshot snapshot() {
        return new Snapshot(unlocked, bombsPlaced, powerUpsCollected);
    }

    /** Menunggu penyimpanan terakhir selesai. Dipanggil sekali saat keluar dari game. */
    @Override
    public void close() {
        if (saver == null) {
            return;
        }
        saver.shutdown();
        try {
            if (!saver.awaitTermination(CLOSE_TIMEOUT_MS, TimeUnit.MILLISECONDS)) {
                log.warn("Penyimpanan achievement belum selesai dalam {} ms", CLOSE_TIMEOUT_MS);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    // ---- file ----

    /** Beberapa perubahan beruntun cukup disimpan sekali, dengan isi yang paling baru. */
    private void scheduleSave() {
        if (saver == null || saver.isShutdown() || !savePending.compareAndSet(false, true)) {
            return;
        }
        saver.execute(() -> {
            savePending.set(false);
            save();
        });
    }

    private void save() {
        Properties props;
        synchronized (this) {
            props = write();
        }
        try {
            Path dir = file.toAbsolutePath().getParent();
            Files.createDirectories(dir);
            // tulis ke file sementara lalu ganti, supaya file tidak setengah jadi jika game ditutup
            Path temp = Files.createTempFile(dir, "achievements", ".tmp");
            try (Writer writer = Files.newBufferedWriter(temp, StandardCharsets.UTF_8)) {
                props.store(writer, "Nangor Blast - progres achievement (BX6)");
            }
            Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException e) {
            log.warn("Gagal menyimpan achievement ke {}", file, e);
        }
    }

    /** Angka yang rusak membuat seluruh file ditolak, sebelum ada progres yang terisi. */
    private void read(Properties props) {
        int bombs = Math.max(0, Integer.parseInt(props.getProperty(KEY_BOMBS, "0").trim()));
        unlocked.addAll(parse(props.getProperty(KEY_UNLOCKED, ""), Achievement::valueOf));
        powerUpsCollected.addAll(parse(props.getProperty(KEY_POWER_UPS, ""), PowerUpType::valueOf));
        bombsPlaced = bombs;
    }

    private Properties write() {
        Properties props = new Properties();
        props.setProperty(KEY_UNLOCKED, join(unlocked));
        props.setProperty(KEY_BOMBS, Integer.toString(bombsPlaced));
        props.setProperty(KEY_POWER_UPS, join(powerUpsCollected));
        return props;
    }

    /** Nama yang tidak dikenal (mis. achievement yang sudah dihapus) dilewati. */
    private static <E extends Enum<E>> Set<E> parse(String value, Function<String, E> valueOf) {
        Set<E> result = new HashSet<>();
        for (String name : value.split(",")) {
            if (name.isBlank()) {
                continue;
            }
            try {
                result.add(valueOf.apply(name.trim()));
            } catch (IllegalArgumentException e) {
                log.warn("Nama tidak dikenal di file achievement: {}", name.trim());
            }
        }
        return result;
    }

    private static String join(Set<? extends Enum<?>> values) {
        return values.stream().map(Enum::name).collect(Collectors.joining(","));
    }

    private static <E extends Enum<E>> Set<E> copyOf(Set<E> values, Class<E> type) {
        Set<E> copy = EnumSet.noneOf(type);
        copy.addAll(values);
        return copy;
    }
}
