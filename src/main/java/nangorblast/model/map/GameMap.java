package nangorblast.model.map;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import nangorblast.model.entity.Position;

/**
 * F07 - Map (Khusus Green Garden).
 *
 * <p>Menyimpan layout awal grid 14 x 10 untuk kawasan Green Garden sesuai F07.3.1.
 * Kawasan ini memiliki rintangan khusus berupa Reinforced Block ('R') yang hanya dapat
 * dihancurkan menggunakan Pumped Bomb, serta dijaga oleh Boss Draco ('B').
 *
 * <p>Koordinat: x = kolom (0..13), y = baris (0..9), (0,0) di kiri atas.
 */
public class GameMap {

    public static final int WIDTH = 14;
    public static final int HEIGHT = 10;

    // ---- F07.2 Simbol Green Garden ----
    // Blok & Lantai
    public static final char INDESTRUCTIBLE = '#';
    public static final char DESTRUCTIBLE = 'D';
    public static final char REINFORCED = 'R';
    public static final char FLOOR = '.';

    // Entitas & Obyektif
    public static final char PLAYER = 'P';
    public static final char NORMAL_ENEMY = 'E';
    public static final char BOSS = 'B';
    public static final char EXIT = 'X';

    // Efek & Peringatan
    public static final char EXPLOSION = '*';
    public static final char WARNING = '!';

    // Power-Up (F06)
    public static final char BOMB_UP = '+';
    public static final char FIRE_UP = 'f';
    public static final char SPEED_UP = 's';
    public static final char REMOTE_DETONATOR = 'r';
    public static final char HEART = 'h';

    // BX1 - Power-Up tambahan, hanya bisa ditaruh lewat Map Maker (map default tidak berubah)
    public static final char SHIELD = 'o';
    public static final char PIERCE_BOMB = 'p';
    public static final char DOUBLE_BOMB = '2';
    public static final char DIAGONAL_BLAST = 'v';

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
        if (rows == null || rows.size() != HEIGHT) {
            throw new InvalidMapException("Map harus " + HEIGHT + " baris, didapat "
                    + (rows == null ? 0 : rows.size()));
        }
        layout = new char[HEIGHT][];
        for (int y = 0; y < HEIGHT; y++) {
            String row = rows.get(y);
            if (row == null || row.length() != WIDTH) {
                throw new InvalidMapException("Baris " + (y + 1) + " harus " + WIDTH
                        + " kolom, didapat " + (row == null ? 0 : row.length()));
            }
            layout[y] = row.toCharArray();
        }
        this.playerSpawn = findFirstInGrid(layout, PLAYER);
        this.enemySpawns = List.copyOf(findAllInGrid(layout, NORMAL_ENEMY));
        this.bossSpawn = findFirstInGrid(layout, BOSS);
        this.exitPosition = findFirstInGrid(layout, EXIT);
    }

    /**
     * Membaca dan memvalidasi map dari file teks: 10 baris, masing-masing 14 karakter.
     * Baris kosong diabaikan.
     *
     * @throws InvalidMapException jika file tidak bisa dibaca atau map gagal validasi F00.3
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
        GameMap map = new GameMap(rows);
        map.validate();
        return map;
    }

    /**
     * Memvalidasi map terhadap seluruh aturan F00.3.
     *
     * @throws InvalidMapException jika map tidak valid
     */
    public void validate() throws InvalidMapException {
        MapValidator.validate(this);
    }

    public boolean isInside(int x, int y) {
        return x >= 0 && x < WIDTH && y >= 0 && y < HEIGHT;
    }

    public boolean isInside(Position pos) {
        return pos != null && isInside(pos.x(), pos.y());
    }

    /** Simbol pada layout awal (legenda F07.2), misalnya '#', 'D', 'R', '.', 'P'. */
    public char getInitialSymbol(Position pos) {
        if (!isInside(pos)) {
            throw new IllegalArgumentException("Posisi di luar map: " + pos);
        }
        return layout[pos.y()][pos.x()];
    }

    public char getInitialSymbol(int x, int y) {
        if (!isInside(x, y)) {
            throw new IllegalArgumentException("Posisi di luar map: (" + x + ", " + y + ")");
        }
        return layout[y][x];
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

    /** Mencari seluruh posisi yang memiliki simbol tertentu pada layout awal. */
    public List<Position> findAll(char symbol) {
        return findAllInGrid(layout, symbol);
    }

    /** Menghitung jumlah kemunculan simbol tertentu pada map. */
    public int countSymbols(char symbol) {
        int count = 0;
        for (int y = 0; y < HEIGHT; y++) {
            for (int x = 0; x < WIDTH; x++) {
                if (layout[y][x] == symbol) {
                    count++;
                }
            }
        }
        return count;
    }

    /** Memeriksa apakah suatu karakter mewakili blok rintangan ('#', 'D', 'R'). */
    public static boolean isBlockSymbol(char symbol) {
        return symbol == INDESTRUCTIBLE || symbol == DESTRUCTIBLE || symbol == REINFORCED;
    }

    /** Memeriksa apakah suatu karakter dapat dihancurkan oleh bom ('D', 'R'). */
    public static boolean isDestructibleSymbol(char symbol) {
        return symbol == DESTRUCTIBLE || symbol == REINFORCED;
    }

    /**
     * Memeriksa apakah suatu karakter merupakan simbol layout awal Green Garden yang valid
     * (blok rintangan atau tile walkable).
     */
    public static boolean isValidInitialSymbol(char symbol) {
        return isBlockSymbol(symbol) || isWalkableSymbol(symbol);
    }

    /** Memeriksa apakah suatu karakter mewakili lantai / ruang yang bisa dilalui entitas. */
    public static boolean isWalkableSymbol(char symbol) {
        return switch (symbol) {
            case FLOOR, PLAYER, NORMAL_ENEMY, BOSS, EXIT,
                    BOMB_UP, FIRE_UP, SPEED_UP, REMOTE_DETONATOR, HEART,
                    SHIELD, PIERCE_BOMB, DOUBLE_BOMB, DIAGONAL_BLAST -> true;
            default -> false;
        };
    }

    /**
     * Memeriksa apakah posisi awal merupakan tile yang dapat dilalui (bukan blok).
     */
    public boolean isPassableInitial(Position pos) {
        if (!isInside(pos)) {
            return false;
        }
        return isWalkableSymbol(getInitialSymbol(pos));
    }

    /**
     * Memeriksa apakah posisi dapat dilewati pemain, dengan memperhitungkan kemungkinan
     * penghancuran blok (Destructible / Reinforced).
     * <p>Tile dinding permanen ('#') maupun simbol tidak valid tidak dapat dilewati.
     */
    public boolean isTraversableWithBomb(Position pos) {
        if (!isInside(pos)) {
            return false;
        }
        char symbol = getInitialSymbol(pos);
        return isWalkableSymbol(symbol) || isDestructibleSymbol(symbol);
    }

    /** Salinan defensif dari layout grid 14x10. */
    public char[][] getLayoutCopy() {
        char[][] copy = new char[HEIGHT][WIDTH];
        for (int y = 0; y < HEIGHT; y++) {
            System.arraycopy(layout[y], 0, copy[y], 0, WIDTH);
        }
        return copy;
    }

    private static List<Position> findAllInGrid(char[][] grid, char symbol) {
        List<Position> result = new ArrayList<>();
        for (int y = 0; y < HEIGHT; y++) {
            for (int x = 0; x < WIDTH; x++) {
                if (grid[y][x] == symbol) {
                    result.add(new Position(x, y));
                }
            }
        }
        return result;
    }

    private static Position findFirstInGrid(char[][] grid, char symbol) {
        List<Position> all = findAllInGrid(grid, symbol);
        return all.isEmpty() ? null : all.get(0);
    }
}
