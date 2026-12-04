package nangorblast.model.map;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.stream.Stream;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * B03 - Penyimpanan map buatan pemain di dalam folder repository ({@code config/maps/custom/}).
 *
 * <p>Setiap map disimpan sebagai file teks {@code <nama>.txt} (10 baris x 14 karakter, sama
 * dengan format {@code map_a.txt}). Map wajib lolos {@link MapValidator#validate(GameMap)}
 * sebelum ditulis ke disk maupun saat dimuat kembali.
 */
public final class CustomMapStore {

    /** Lokasi default penyimpanan map custom relatif terhadap root repository. */
    public static final Path DEFAULT_DIR = Path.of("config", "maps", "custom");

    public static final int MAX_NAME_LENGTH = 20;
    private static final String EXTENSION = ".txt";

    private static final Logger log = LoggerFactory.getLogger(CustomMapStore.class);

    /** Metadata satu map custom yang tersimpan. */
    public record SavedMap(String name, Path path) {
    }

    private final Path directory;

    public CustomMapStore(Path directory) {
        this.directory = Objects.requireNonNull(directory, "directory tidak boleh null");
    }

    public static CustomMapStore defaultStore() {
        return new CustomMapStore(DEFAULT_DIR);
    }

    public Path directory() {
        return directory;
    }

    /** Daftar seluruh map custom (*.txt) yang tersimpan, urut abjad (case-insensitive). */
    public List<SavedMap> list() {
        if (!Files.isDirectory(directory)) {
            return List.of();
        }
        try (Stream<Path> stream = Files.list(directory)) {
            return stream
                    .filter(Files::isRegularFile)
                    .filter(path -> path.getFileName().toString().toLowerCase().endsWith(EXTENSION))
                    .map(path -> new SavedMap(stripExtension(path.getFileName().toString()), path))
                    .sorted(Comparator.comparing(SavedMap::name, String.CASE_INSENSITIVE_ORDER))
                    .toList();
        } catch (IOException e) {
            log.warn("Gagal membaca daftar map custom di {}", directory, e);
            return List.of();
        }
    }

    /** Daftar nama map custom yang tersimpan. */
    public List<String> listNames() {
        return list().stream().map(SavedMap::name).toList();
    }

    /**
     * Memvalidasi lalu menyimpan {@code map} ke {@code <directory>/<nama>.txt}.
     *
     * @throws InvalidMapException jika nama tidak valid atau map gagal validasi F00.3
     * @throws IOException         jika terjadi kegagalan menulis file
     */
    public SavedMap save(String rawName, GameMap map) throws InvalidMapException, IOException {
        String name = normalizeName(rawName);
        if (map == null) {
            throw new InvalidMapException("Map tidak boleh null");
        }
        MapValidator.validate(map);

        Files.createDirectories(directory);
        Path target = resolveFile(name);
        Path tmp = target.resolveSibling(target.getFileName() + ".tmp");

        List<String> lines = formatLines(map);
        Files.write(tmp, lines, StandardCharsets.UTF_8);
        try {
            Files.move(tmp, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException e) {
            Files.move(tmp, target, StandardCopyOption.REPLACE_EXISTING);
        }

        log.info("Map custom '{}' disimpan ke {}", name, target);
        return new SavedMap(name, target);
    }

    /**
     * Memuat dan memvalidasi map custom berdasarkan namanya.
     *
     * @throws InvalidMapException jika nama tidak valid, file tidak ada, atau isi map tidak valid
     */
    public GameMap load(String rawName) throws InvalidMapException {
        String name = normalizeName(rawName);
        Path target = resolveFile(name);
        if (!Files.isRegularFile(target)) {
            throw new InvalidMapException("Map custom tidak ditemukan: " + name);
        }
        return GameMap.load(target);
    }

    /**
     * Menghapus map custom berdasarkan namanya.
     *
     * @return true jika file ditemukan dan berhasil dihapus
     */
    public boolean delete(String rawName) throws InvalidMapException, IOException {
        String name = normalizeName(rawName);
        Path target = resolveFile(name);
        boolean deleted = Files.deleteIfExists(target);
        if (deleted) {
            log.info("Map custom '{}' dihapus dari {}", name, target);
        }
        return deleted;
    }

    /**
     * Membersihkan dan memvalidasi nama map agar aman dipakai sebagai nama file.
     * Spasi diubah menjadi '_', karakter yang diperbolehkan: huruf, angka, '-', '_'.
     */
    public static String normalizeName(String rawName) throws InvalidMapException {
        if (rawName == null) {
            throw new InvalidMapException("Nama map tidak boleh kosong");
        }
        String trimmed = rawName.trim();
        if (trimmed.toLowerCase().endsWith(EXTENSION)) {
            trimmed = trimmed.substring(0, trimmed.length() - EXTENSION.length()).trim();
        }
        if (trimmed.isEmpty()) {
            throw new InvalidMapException("Nama map tidak boleh kosong");
        }
        String normalized = trimmed.replaceAll("\\s+", "_");
        if (normalized.length() > MAX_NAME_LENGTH) {
            throw new InvalidMapException("Nama map maksimal " + MAX_NAME_LENGTH + " karakter");
        }
        if (!normalized.matches("[A-Za-z0-9_-]+")) {
            throw new InvalidMapException("Nama map hanya boleh huruf, angka, '-' atau '_'");
        }
        return normalized;
    }

    private Path resolveFile(String normalizedName) throws InvalidMapException {
        Path base = directory.toAbsolutePath().normalize();
        Path resolved = base.resolve(normalizedName + EXTENSION).normalize();
        if (!resolved.startsWith(base)) {
            throw new InvalidMapException("Nama map tidak valid: " + normalizedName);
        }
        return resolved;
    }

    private static List<String> formatLines(GameMap map) {
        char[][] layout = map.getLayoutCopy();
        List<String> lines = new ArrayList<>(GameMap.HEIGHT);
        for (int y = 0; y < GameMap.HEIGHT; y++) {
            lines.add(new String(layout[y]));
        }
        return lines;
    }

    private static String stripExtension(String fileName) {
        return fileName.substring(0, fileName.length() - EXTENSION.length());
    }
}
