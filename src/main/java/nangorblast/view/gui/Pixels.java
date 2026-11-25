package nangorblast.view.gui;

import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;

/**
 * Alat gambar sederhana di atas framebuffer resolusi rendah. Semua koordinat dalam pixel
 * kanvas; gambar yang keluar batas kanvas dipotong.
 */
final class Pixels {

    private final BufferedImage image;
    private final int width;
    private final int height;

    Pixels(BufferedImage image) {
        this.image = image;
        this.width = image.getWidth();
        this.height = image.getHeight();
    }

    int width() {
        return width;
    }

    int height() {
        return height;
    }

    void pixel(int x, int y, int rgb) {
        if (rgb != Palette.NONE && x >= 0 && y >= 0 && x < width && y < height) {
            image.setRGB(x, y, 0xFF000000 | rgb);
        }
    }

    void fill(int x, int y, int w, int h, int rgb) {
        for (int py = y; py < y + h; py++) {
            for (int px = x; px < x + w; px++) {
                pixel(px, py, rgb);
            }
        }
    }

    /** Garis tepi persegi setebal 1 pixel. */
    void frame(int x, int y, int w, int h, int rgb) {
        fill(x, y, w, 1, rgb);
        fill(x, y + h - 1, w, 1, rgb);
        fill(x, y, 1, h, rgb);
        fill(x + w - 1, y, 1, h, rgb);
    }

    /** Pola papan catur: cara retro untuk efek transparan. */
    void dither(int x, int y, int w, int h, int rgb) {
        for (int py = y; py < y + h; py++) {
            for (int px = x; px < x + w; px++) {
                if ((px + py) % 2 == 0) {
                    pixel(px, py, rgb);
                }
            }
        }
    }

    /** Sprite dari baris-baris karakter kode palet; '.' berarti transparan. */
    void sprite(String[] rows, int x, int y) {
        sprite(rows, x, y, Palette.NONE);
    }

    /** Seperti {@link #sprite(String[], int, int)}, dengan kode 'X' diganti warna {@code body}. */
    void sprite(String[] rows, int x, int y, int body) {
        for (int row = 0; row < rows.length; row++) {
            String line = rows[row];
            for (int col = 0; col < line.length(); col++) {
                char code = line.charAt(col);
                pixel(x + col, y + row, code == 'X' ? body : Palette.of(code));
            }
        }
    }

    void text(String text, int x, int y, int rgb) {
        text(text, x, y, rgb, 1);
    }

    void text(String text, int x, int y, int rgb, int scale) {
        int cx = x;
        for (char c : text.toCharArray()) {
            String[] glyph = BitmapFont.glyphOf(c);
            for (int row = 0; row < BitmapFont.GLYPH_H; row++) {
                for (int col = 0; col < BitmapFont.GLYPH_W; col++) {
                    if (glyph[row].charAt(col) == '#') {
                        fill(cx + col * scale, y + row * scale, scale, scale, rgb);
                    }
                }
            }
            cx += BitmapFont.ADVANCE * scale;
        }
    }

    /** Teks rata tengah secara horizontal pada kanvas. */
    void textCentered(String text, int y, int rgb, int scale) {
        text(text, (width - BitmapFont.width(text, scale)) / 2, y, rgb, scale);
    }

    void textRight(String text, int right, int y, int rgb) {
        text(text, right - BitmapFont.width(text, 1), y, rgb);
    }

    /** Memecah teks per kata agar setiap baris maksimal {@code maxChars} karakter. */
    static List<String> wrap(String text, int maxChars) {
        List<String> lines = new ArrayList<>();
        StringBuilder line = new StringBuilder();
        for (String word : text.split(" ")) {
            if (line.length() > 0 && line.length() + 1 + word.length() > maxChars) {
                lines.add(line.toString());
                line.setLength(0);
            }
            if (line.length() > 0) {
                line.append(' ');
            }
            line.append(word);
        }
        if (line.length() > 0) {
            lines.add(line.toString());
        }
        return lines;
    }
}
