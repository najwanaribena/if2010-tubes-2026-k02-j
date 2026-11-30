package nangorblast.model.map;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import nangorblast.model.entity.Position;

/**
 * B03 - Model mutable untuk menyusun dan mengedit layout map 14 x 10 di Map Maker.
 *
 * <p>Hanya menerima simbol layout awal Green Garden yang sah ({@link GameMap#isValidInitialSymbol}).
 * Perubahan selalu tetap dalam batas grid dan dapat divalidasi kapan saja lewat {@link MapValidator}.
 */
public final class MapDraft {

    private final char[][] grid = new char[GameMap.HEIGHT][GameMap.WIDTH];

    private MapDraft() {
        clearWithBorder();
    }

    /** Membuat draft kosong dengan dinding '#' di tepi luar dan lantai '.' di bagian dalam. */
    public static MapDraft blank() {
        return new MapDraft();
    }

    /** Membuat draft dari salinan layout {@link GameMap} yang sudah ada untuk dimodifikasi. */
    public static MapDraft from(GameMap map) {
        if (map == null) {
            throw new IllegalArgumentException("Map tidak boleh null");
        }
        MapDraft draft = new MapDraft();
        char[][] copy = map.getLayoutCopy();
        for (int y = 0; y < GameMap.HEIGHT; y++) {
            System.arraycopy(copy[y], 0, draft.grid[y], 0, GameMap.WIDTH);
        }
        return draft;
    }

    /** Mengisi tepi luar dengan '#' dan seluruh area dalam dengan '.'. */
    public void clearWithBorder() {
        for (int y = 0; y < GameMap.HEIGHT; y++) {
            for (int x = 0; x < GameMap.WIDTH; x++) {
                boolean border = y == 0 || y == GameMap.HEIGHT - 1 || x == 0 || x == GameMap.WIDTH - 1;
                grid[y][x] = border ? GameMap.INDESTRUCTIBLE : GameMap.FLOOR;
            }
        }
    }

    public char get(int x, int y) {
        requireInside(x, y);
        return grid[y][x];
    }

    public char get(Position pos) {
        if (pos == null) {
            throw new IllegalArgumentException("Posisi tidak boleh null");
        }
        return get(pos.x(), pos.y());
    }

    /**
     * Menetapkan simbol pada tile {@code (x, y)} secara langsung tanpa memindahkan simbol lain.
     *
     * @throws IllegalArgumentException jika koordinat di luar batas atau simbol tidak valid
     */
    public void set(int x, int y, char symbol) {
        requireInside(x, y);
        if (!GameMap.isValidInitialSymbol(symbol)) {
            throw new IllegalArgumentException("Simbol tidak valid untuk Green Garden: '" + symbol + "'");
        }
        grid[y][x] = symbol;
    }

    /**
     * Menempatkan simbol dengan perilaku editor: untuk entitas tunggal ('P', 'B', 'X'),
     * posisi lama otomatis diganti menjadi lantai '.' supaya tidak terjadi duplikasi tanpa sengaja.
     */
    public void place(int x, int y, char symbol) {
        requireInside(x, y);
        if (!GameMap.isValidInitialSymbol(symbol)) {
            throw new IllegalArgumentException("Simbol tidak valid untuk Green Garden: '" + symbol + "'");
        }
        if (isSingletonSymbol(symbol)) {
            clearSymbol(symbol);
        }
        grid[y][x] = symbol;
    }

    /** Menghitung jumlah kemunculan simbol tertentu pada draft saat ini. */
    public int count(char symbol) {
        int total = 0;
        for (int y = 0; y < GameMap.HEIGHT; y++) {
            for (int x = 0; x < GameMap.WIDTH; x++) {
                if (grid[y][x] == symbol) {
                    total++;
                }
            }
        }
        return total;
    }

    /** Mengonversi grid draft menjadi 10 baris string masing-masing 14 karakter. */
    public List<String> toRows() {
        List<String> rows = new ArrayList<>(GameMap.HEIGHT);
        for (int y = 0; y < GameMap.HEIGHT; y++) {
            rows.add(new String(grid[y]));
        }
        return rows;
    }

    /** Membangun {@link GameMap} dari draft tanpa menjalankan validasi F00.3. */
    public GameMap toGameMap() {
        try {
            return new GameMap(toRows());
        } catch (InvalidMapException e) {
            throw new IllegalStateException("Dimensi draft tidak valid", e);
        }
    }

    /**
     * Membangun {@link GameMap} dan memvalidasinya dengan {@link MapValidator}.
     *
     * @throws InvalidMapException jika map belum memenuhi aturan F00.3
     */
    public GameMap buildValidated() throws InvalidMapException {
        GameMap map = toGameMap();
        MapValidator.validate(map);
        return map;
    }

    /**
     * Memeriksa kevalidan draft saat ini.
     *
     * @return kosong jika valid, atau pesan kesalahan validasi F00.3
     */
    public Optional<String> validate() {
        try {
            buildValidated();
            return Optional.empty();
        } catch (InvalidMapException e) {
            return Optional.of(e.getMessage());
        }
    }

    private void clearSymbol(char symbol) {
        for (int y = 0; y < GameMap.HEIGHT; y++) {
            for (int x = 0; x < GameMap.WIDTH; x++) {
                if (grid[y][x] == symbol) {
                    grid[y][x] = GameMap.FLOOR;
                }
            }
        }
    }

    private static boolean isSingletonSymbol(char symbol) {
        return symbol == GameMap.PLAYER || symbol == GameMap.BOSS || symbol == GameMap.EXIT;
    }

    private static void requireInside(int x, int y) {
        if (x < 0 || x >= GameMap.WIDTH || y < 0 || y >= GameMap.HEIGHT) {
            throw new IllegalArgumentException("Posisi di luar map: (" + x + ", " + y + ")");
        }
    }
}
