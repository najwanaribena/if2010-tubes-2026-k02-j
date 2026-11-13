package nangorblast.model.map;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import nangorblast.model.entity.Position;

/**
 * F07 - Map.
 *
 * <p>Menyimpan layout AWAL map 14 x 10 sesuai legenda F07.2. Block, enemy, dan player
 * dibuat menjadi entitas di GameContext saat inisialisasi (F00) berdasarkan
 * {@link #getInitialSymbol(Position)}; map tidak ikut berubah ketika block hancur.
 * Dinamai GameMap (bukan Map) supaya tidak bentrok dengan java.util.Map.
 *
 * <p>Koordinat: x = kolom (0..13), y = baris (0..9), (0,0) di kiri atas.
 *
 * <p>TODO F00.3: validasi map (jumlah spawn, spawn di tile yang bisa dilalui,
 * jalur ke boss dan exit). Saat ini hanya ukuran map yang dicek.
 */
public class GameMap {

    public static final int WIDTH = 14;
    public static final int HEIGHT = 10;

    public static final char PLAYER = 'P';
    public static final char NORMAL_ENEMY = 'E';
    public static final char BOSS = 'B';
    public static final char EXIT = 'X';

    private final char[][] layout;
    private final Position playerSpawn;
    private final List<Position> enemySpawns;
    private final Position bossSpawn;
    private final Position exitPosition;

    /**
     * Membuat map dari baris-baris layout.
     *
     * @throws InvalidMapException jika ukuran map bukan 14 x 10
     */
    public GameMap(List<String> rows) throws InvalidMapException {
        if (rows.size() != HEIGHT) {
            throw new InvalidMapException("Map harus " + HEIGHT + " baris, didapat " + rows.size());
        }
        layout = new char[HEIGHT][];
        for (int y = 0; y < HEIGHT; y++) {
            String row = rows.get(y);
            if (row.length() != WIDTH) {
                throw new InvalidMapException("Baris " + (y + 1) + " harus " + WIDTH
                        + " kolom, didapat " + row.length());
            }
            layout[y] = row.toCharArray();
        }
        playerSpawn = findFirst(PLAYER);
        enemySpawns = List.copyOf(findAll(NORMAL_ENEMY));
        bossSpawn = findFirst(BOSS);
        exitPosition = findFirst(EXIT);
    }

    /**
     * Membaca map dari file teks: 10 baris, masing-masing 14 karakter. Baris kosong diabaikan.
     *
     * @throws InvalidMapException jika file tidak bisa dibaca atau map tidak valid
     */
    public static GameMap load(Path path) throws InvalidMapException {
        List<String> lines;
        try {
            lines = Files.readAllLines(path);
        } catch (IOException e) {
            throw new InvalidMapException("Gagal membaca file map: " + path, e);
        }
        List<String> rows = lines.stream()
                .map(String::strip)
                .filter(line -> !line.isEmpty())
                .toList();
        return new GameMap(rows);
    }

    public boolean isInside(Position pos) {
        return pos.x() >= 0 && pos.x() < WIDTH && pos.y() >= 0 && pos.y() < HEIGHT;
    }

    /** Simbol pada layout awal (legenda F07.2), misalnya '#', 'D', 'R', '.', 'P'. */
    public char getInitialSymbol(Position pos) {
        if (!isInside(pos)) {
            throw new IllegalArgumentException("Posisi di luar map: " + pos);
        }
        return layout[pos.y()][pos.x()];
    }

    /** Titik spawn player, atau null jika tidak ada simbol 'P'. */
    public Position getPlayerSpawn() {
        return playerSpawn;
    }

    /** Titik spawn Normal Enemy, urut dari kiri atas ke kanan bawah. */
    public List<Position> getEnemySpawns() {
        return enemySpawns;
    }

    /** Titik spawn boss, atau null jika tidak ada simbol 'B'. */
    public Position getBossSpawn() {
        return bossSpawn;
    }

    /** Posisi pintu keluar, atau null jika tidak ada simbol 'X'. */
    public Position getExitPosition() {
        return exitPosition;
    }

    private List<Position> findAll(char symbol) {
        List<Position> result = new ArrayList<>();
        for (int y = 0; y < HEIGHT; y++) {
            for (int x = 0; x < WIDTH; x++) {
                if (layout[y][x] == symbol) {
                    result.add(new Position(x, y));
                }
            }
        }
        return result;
    }

    private Position findFirst(char symbol) {
        List<Position> all = findAll(symbol);
        return all.isEmpty() ? null : all.get(0);
    }
}
