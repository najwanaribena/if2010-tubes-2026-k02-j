package nangorblast.view.gui;

import java.awt.image.BufferedImage;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.LongToIntFunction;

/**
 * Bahan bersama untuk latar menu ({@link MenuBackdrop}): huruf ASCII mini 3x5, garis bukit atau
 * awan yang bergeser, tanah yang makin padat ke bawah, awan kecil, dan sprite yang diperbesar.
 */
final class AsciiArt {

    static final int CELL_W = 4;
    static final int CELL_H = 6;

    /** Huruf mini 3x5; '#' berarti pixel menyala. */
    private static final Map<Character, String[]> GLYPHS = Map.ofEntries(
            Map.entry('.', new String[] {"...", "...", "...", "...", ".#."}),
            Map.entry(',', new String[] {"...", "...", "...", ".#.", "#.."}),
            Map.entry(':', new String[] {"...", ".#.", "...", ".#.", "..."}),
            Map.entry('\'', new String[] {".#.", ".#.", "...", "...", "..."}),
            Map.entry('-', new String[] {"...", "...", "###", "...", "..."}),
            Map.entry('_', new String[] {"...", "...", "...", "...", "###"}),
            Map.entry('=', new String[] {"...", "###", "...", "###", "..."}),
            Map.entry('~', new String[] {"...", ".#.", "#.#", "...", "..."}),
            Map.entry('^', new String[] {".#.", "#.#", "...", "...", "..."}),
            Map.entry('+', new String[] {"...", ".#.", "###", ".#.", "..."}),
            Map.entry('*', new String[] {"...", "#.#", ".#.", "#.#", "..."}),
            Map.entry('o', new String[] {"...", ".#.", "#.#", ".#.", "..."}),
            Map.entry('/', new String[] {"..#", "..#", ".#.", "#..", "#.."}),
            Map.entry('\\', new String[] {"#..", "#..", ".#.", "..#", "..#"}),
            Map.entry('|', new String[] {".#.", ".#.", ".#.", ".#.", ".#."}),
            Map.entry('(', new String[] {"..#", ".#.", ".#.", ".#.", "..#"}),
            Map.entry(')', new String[] {"#..", ".#.", ".#.", ".#.", "#.."}),
            Map.entry('<', new String[] {"..#", ".#.", "#..", ".#.", "..#"}),
            Map.entry('>', new String[] {"#..", ".#.", "..#", ".#.", "#.."}),
            Map.entry('X', new String[] {"#.#", "#.#", ".#.", "#.#", "#.#"}),
            Map.entry('#', new String[] {"#.#", "###", "#.#", "###", "#.#"}));

    /** Urutan kepadatan tanah, dari kosong sampai blok penuh ('@'). */
    private static final String DENSITY = " .:-=<>/X#@";

    private static final String[] CLOUD = {
        "   .--.     ",
        " .(    )-.  ",
        "(___.__)__) ",
    };
    private static final String[] SMALL_CLOUD = {
        "  _--_ ",
        "(_____)",
    };

    /** Warna penanda pixel kosong pada kanvas kecil sebelum diperbesar. */
    private static final int TRANSPARENT = 0xFF00FF;

    /**
     * Gaya garis bergelombang: huruf tepi naik/turun/datar, huruf dinding untuk lereng curam
     * ({@code 0} = tidak digambar), lalu isi di bawahnya yang makin rapat. {@code fill} berisi
     * 4 huruf: dua untuk bagian atas (bergantian per baris), dua untuk bagian bawah.
     * {@code opaque} menutup lapisan di belakangnya (untuk awan).
     */
    record Ridge(char up, char down, char flat, char wallUp, char wallDown, int edgeColor, String fill,
                 int nearColor, int farColor, double sparse, double dense, boolean opaque) {
    }

    private AsciiArt() {
    }

    static int columns(Pixels p) {
        return p.width() / CELL_W + 2;
    }

    static int rows(Pixels p) {
        return p.height() / CELL_H + 1;
    }

    /**
     * Garis bukit atau awan yang bergeser ke kiri sejauh {@code shift} sel.
     *
     * @param topRow    baris tertinggi puncak
     * @param range     tinggi gelombang, dalam baris
     * @param freq      makin besar makin rapat gelombangnya
     * @param seed      membedakan bentuk antar-lapisan
     * @param bottomRow baris terakhir yang diisi
     */
    static void ridge(Pixels p, double shift, int topRow, int range, double freq, long seed, int bottomRow,
                      Ridge style, int[]... keepClear) {
        surface(p, shift, column -> ridgeTop(column, topRow, range, freq, seed), seed, bottomRow, style,
                keepClear);
    }

    /** Bentuk awan besar untuk lautan awan; spasi di dalam bentuk diisi titik-titik samar. */
    private static final String[][] BIG_CLOUDS = {
        {
            "     .--.     ",
            "  .-(    )-.  ",
            " (          ) ",
            "(_.-.____.-._)",
        },
        {
            "   .-.  .--.    ",
            " .(   )(    ).  ",
            "(              )",
            " '-.__.--.__.-' ",
        },
        {
            "    .---.     ",
            " .-(     )--. ",
            "(___.____.___)",
        },
    };

    /**
     * Satu lapis lautan awan: awan-awan besar berjajar dengan jarak {@code spacing} sel, puncaknya
     * sekitar pixel {@code y}, bergeser ke kiri sejauh {@code shift} sel. Bagian dalam awan
     * ditutup hitam supaya lapisan di belakangnya tidak tembus.
     */
    static void cloudLayer(Pixels p, double shift, int y, int spacing, long seed, int edgeColor, int fillColor,
                           int[]... keepClear) {
        long first = (long) Math.floor(shift / spacing) - 2;
        for (long k = first; k <= first + columns(p) / spacing + 3; k++) {
            String[] cloud = BIG_CLOUDS[(int) (hash(k * 7 + seed) * BIG_CLOUDS.length)];
            double startCol = k * spacing + hash(k * 17 + seed) * 5 - shift;
            int top = y + (int) Math.round((hash(k * 13 + seed) - 0.5) * 2) * CELL_H;
            for (int line = 0; line < cloud.length; line++) {
                String row = cloud[line];
                int from = firstNonSpace(row);
                int to = row.stripTrailing().length();
                int rowY = top + line * CELL_H;
                int x0 = (int) Math.round((startCol + from) * CELL_W);
                int x1 = (int) Math.round((startCol + to) * CELL_W);
                p.fill(x0, rowY, x1 - x0, CELL_H, Palette.BLACK);
                for (int i = from; i < to; i++) {
                    int x = (int) Math.round((startCol + i) * CELL_W);
                    char ch = row.charAt(i);
                    if (ch != ' ') {
                        glyph(p, ch, x, rowY, edgeColor, keepClear);
                    } else if (hash(k * 1009 + line * 31L + i + seed) < 0.22) {
                        glyph(p, line % 2 == 0 ? '.' : ':', x, rowY, fillColor, keepClear);
                    }
                }
            }
        }
    }

    private static int firstNonSpace(String row) {
        int i = 0;
        while (i < row.length() && row.charAt(i) == ' ') {
            i++;
        }
        return i;
    }

    private static void surface(Pixels p, double shift, LongToIntFunction topAt, long seed, int bottomRow,
                                Ridge style, int[]... keepClear) {
        int cols = columns(p);
        for (int c = 0; c < cols; c++) {
            long column = (long) Math.floor(c + shift);
            int top = topAt.applyAsInt(column);
            int next = topAt.applyAsInt(column + 1);
            int prev = topAt.applyAsInt(column - 1);
            int x = (int) Math.round(c * CELL_W - (shift % 1) * CELL_W);
            if (style.opaque()) {
                p.fill(x, top * CELL_H, CELL_W, (bottomRow - top + 1) * CELL_H, Palette.BLACK);
            }
            char edge = next < top ? style.up() : prev < top ? style.down() : style.flat();
            glyph(p, edge, x, top * CELL_H, style.edgeColor(), keepClear);
            // lereng curam: dinding menyambung tepi ke tetangga yang jauh lebih rendah
            for (int r = top + 1; r < prev && style.wallUp() != 0; r++) {
                glyph(p, style.wallUp(), x, r * CELL_H, style.edgeColor(), keepClear);
            }
            for (int r = top + 1; r < next && style.wallDown() != 0; r++) {
                glyph(p, style.wallDown(), x, r * CELL_H, style.edgeColor(), keepClear);
            }
            for (int r = top + 1; r <= bottomRow; r++) {
                double depth = (r - top) / (double) Math.max(1, bottomRow - top);
                if (hash(column * 31 + r + seed * 977) < style.sparse() + depth * style.dense()) {
                    boolean upper = depth < 0.5;
                    char ch = upper ? style.fill().charAt(r % 2)
                            : style.fill().charAt(2 + (hash(column + r * 7L + seed) < 0.5 ? 0 : 1));
                    glyph(p, ch, x, r * CELL_H, upper ? style.nearColor() : style.farColor(), keepClear);
                }
            }
        }
    }

    private static int ridgeTop(long column, int topRow, int range, double freq, long seed) {
        return topRow + (int) Math.round(noise(column * freq + seed * 101.0) * range);
    }

    /** Tanah dari garis jalan di atas sampai blok penuh di bawah, bergeser {@code shift} sel. */
    static void ground(Pixels p, double shift, int groundRow, int edgeColor, int nearColor, int farColor) {
        int cols = columns(p);
        int rows = rows(p);
        for (int c = 0; c < cols; c++) {
            double wx = c + shift;
            long column = (long) Math.floor(wx);
            int x = (int) Math.round(c * CELL_W - (shift % 1) * CELL_W);
            glyph(p, hash(column * 3) < 0.2 ? '-' : '=', x, groundRow * CELL_H, edgeColor);
            for (int r = groundRow + 1; r < rows; r++) {
                double depth = (r - groundRow) / (double) Math.max(1, rows - groundRow - 1);
                double d = 0.25 + depth * 0.95 + (noise(wx * 0.23 + r * 0.7) - 0.5) * 0.5;
                int level = (int) Math.max(0, Math.min(DENSITY.length() - 1, d * DENSITY.length()));
                char ch = DENSITY.charAt(level);
                if (ch == ' ') {
                    continue;
                }
                int y = r * CELL_H;
                if (ch == '@') {
                    p.fill(x, y, CELL_W, CELL_H, farColor);
                } else {
                    // sedikit variasi huruf supaya teksturnya tidak terlihat berulang
                    if (hash(column * 131 + r) < 0.3 && level > 1) {
                        ch = DENSITY.charAt(level - 1);
                    }
                    glyph(p, ch, x, y, depth < 0.4 ? nearColor : farColor);
                }
            }
        }
    }

    /** Awan ASCII kecil di langit (di atas baris {@code maxRow}), bergeser {@code shift} sel. */
    static void clouds(Pixels p, double shift, int maxRow, int color, int[]... keepClear) {
        int spacing = 22;
        long first = (long) Math.floor(shift / spacing) - 1;
        for (long k = first; k <= first + columns(p) / spacing + 2; k++) {
            String[] cloud = hash(k * 7 + 3) < 0.5 ? CLOUD : SMALL_CLOUD;
            int row = 1 + (int) (hash(k * 13 + 5) * Math.max(1, maxRow - cloud.length - 1));
            double startCol = k * spacing + hash(k * 17 + 11) * 8 - shift;
            for (int line = 0; line < cloud.length; line++) {
                for (int i = 0; i < cloud[line].length(); i++) {
                    int x = (int) Math.round((startCol + i) * CELL_W);
                    glyph(p, cloud[line].charAt(i), x, (row + line) * CELL_H, color, keepClear);
                }
            }
        }
    }

    /** Beberapa baris teks ASCII mulai di pixel (x, y). */
    static void art(Pixels p, String[] lines, int x, int y, int color, int[]... keepClear) {
        for (int line = 0; line < lines.length; line++) {
            for (int i = 0; i < lines[line].length(); i++) {
                glyph(p, lines[line].charAt(i), x + i * CELL_W, y + line * CELL_H, color, keepClear);
            }
        }
    }

    /** Satu huruf mini; dilewati jika menyentuh salah satu area {@code keepClear}. */
    static void glyph(Pixels p, char ch, int x, int y, int color, int[]... keepClear) {
        String[] rows = GLYPHS.get(ch);
        if (rows == null || covered(x, y, keepClear)) {
            return;
        }
        for (int r = 0; r < rows.length; r++) {
            for (int c = 0; c < rows[r].length(); c++) {
                if (rows[r].charAt(c) == '#') {
                    p.pixel(x + c, y + r, color);
                }
            }
        }
    }

    static boolean covered(int x, int y, int[]... areas) {
        for (int[] a : areas) {
            if (x + CELL_W > a[0] && x < a[0] + a[2] && y + CELL_H > a[1] && y < a[1] + a[3]) {
                return true;
            }
        }
        return false;
    }

    /** Menggambar sprite 16x16 ke kanvas kecil lalu memperbesarnya {@code scale} kali di (x, y). */
    static void scaled(Pixels p, int x, int y, int scale, Consumer<Pixels> sprite) {
        BufferedImage small = new BufferedImage(Sprites.TILE, Sprites.TILE, BufferedImage.TYPE_INT_RGB);
        Pixels canvas = new Pixels(small);
        canvas.fill(0, 0, Sprites.TILE, Sprites.TILE, TRANSPARENT);
        sprite.accept(canvas);
        for (int sy = 0; sy < Sprites.TILE; sy++) {
            for (int sx = 0; sx < Sprites.TILE; sx++) {
                int rgb = small.getRGB(sx, sy) & 0xFFFFFF;
                if (rgb != TRANSPARENT) {
                    p.fill(x + sx * scale, y + sy * scale, scale, scale, rgb);
                }
            }
        }
    }

    /** Noise halus 1D antara 0 dan 1 (interpolasi antar nilai acak di titik bulat). */
    static double noise(double x) {
        long i = (long) Math.floor(x);
        double f = x - i;
        double t = f * f * (3 - 2 * f);
        return hash(i) * (1 - t) + hash(i + 1) * t;
    }

    /** Bilangan acak tetap antara 0 dan 1 untuk setiap bilangan bulat. */
    static double hash(long n) {
        long h = n * 0x9E3779B97F4A7C15L;
        h ^= h >>> 31;
        h *= 0xBF58476D1CE4E5B9L;
        h ^= h >>> 29;
        return (h >>> 11) / (double) (1L << 53);
    }
}
