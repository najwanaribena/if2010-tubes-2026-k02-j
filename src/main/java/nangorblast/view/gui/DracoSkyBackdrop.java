package nangorblast.view.gui;

/**
 * Latar "Langit Draco": Draco terbang di atas lautan awan. Puncak gunung jauh, dua lapis awan,
 * dan garis angin bergeser dengan kecepatan berbeda sehingga Draco terlihat melaju.
 */
final class DracoSkyBackdrop implements MenuBackdrop {

    private static final int SCALE = 2;
    private static final int SIZE = Sprites.TILE * SCALE;
    private static final int DRACO_Y = 160;
    private static final int WIND = 9;

    private static final AsciiArt.Ridge PEAKS = new AsciiArt.Ridge('/', '\\', '^', '/', '\\',
            Palette.GRAY, "....", Palette.DARK_GRAY, Palette.DARK_GRAY, 0.0, 0.12, false);

    @Override
    public void draw(Pixels p, long time, int[]... keepClear) {
        int bottom = AsciiArt.rows(p);
        drawHighDust(p, time, keepClear);
        AsciiArt.ridge(p, time / 900.0, 22, 8, 0.2, 5, bottom, PEAKS, keepClear);
        AsciiArt.cloudLayer(p, time / 300.0, 176, 13, 2, Palette.GRAY, Palette.DARK_GRAY, keepClear);
        drawWind(p, time, keepClear);

        int bob = (int) Math.round(Math.sin(time / 380.0) * 4);
        int sway = (int) Math.round(Math.sin(time / 1300.0) * 6);
        AsciiArt.scaled(p, (p.width() - SIZE) / 2 + sway, DRACO_Y + bob, SCALE, c -> Sprites.draco(c, 0, 0));

        AsciiArt.cloudLayer(p, time / 110.0, 200, 12, 9, Palette.LIGHT_GRAY, Palette.GRAY, keepClear);
        AsciiArt.cloudLayer(p, time / 70.0, 220, 11, 21, Palette.LIGHT_GRAY, Palette.GRAY, keepClear);
    }

    /** Titik-titik samar di langit tinggi, bergeser sangat pelan. */
    private static void drawHighDust(Pixels p, long time, int[]... keepClear) {
        double shift = time / 60.0;
        for (int i = 0; i < 30; i++) {
            int x = (int) Math.floorMod((long) (AsciiArt.hash(i * 3L) * 512 - shift), 512L) - 128;
            int y = (int) (AsciiArt.hash(i * 5L + 1) * 120);
            if (x >= 0 && x < p.width() && !AsciiArt.covered(x, y, keepClear)) {
                p.pixel(x, y, Palette.DARK_GRAY);
            }
        }
    }

    /** Garis angin pendek yang melintas cepat dari kanan ke kiri. */
    private static void drawWind(Pixels p, long time, int[]... keepClear) {
        for (int i = 0; i < WIND; i++) {
            long period = 1300 + (long) (AsciiArt.hash(i * 7L) * 1500);
            long cycle = (time + i * 503L) / period;
            double t = ((time + i * 503L) % period) / (double) period;
            int length = 3 + (int) (AsciiArt.hash(i * 11L + cycle) * 4);
            int y = 40 + (int) (AsciiArt.hash(i * 13L + cycle) * 150);
            int head = (int) (p.width() + 20 - t * (p.width() + 80));
            for (int k = 0; k < length; k++) {
                char ch = k == 0 ? '=' : '-';
                AsciiArt.glyph(p, ch, head + k * AsciiArt.CELL_W, y,
                        k < 2 ? Palette.LIGHT_GRAY : Palette.GRAY, keepClear);
            }
        }
    }
}
