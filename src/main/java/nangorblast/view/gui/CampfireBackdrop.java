package nangorblast.view.gui;

/**
 * Latar "Api Unggun": malam berbintang di Green Garden. Dua slime ungu duduk di kiri dan kanan
 * bomb yang sumbunya menyala seperti api unggun. Asap ASCII naik pelan dari sumbu,
 * percikan kecil memercik, dan kunang-kunang melayang. Pemandangannya diam, hanya isinya yang
 * bergerak.
 */
final class CampfireBackdrop implements MenuBackdrop {

    private static final int HORIZON_Y = 166;
    private static final int GROUND_Y = 198;
    private static final int SCALE = 2;
    private static final int SIZE = Sprites.TILE * SCALE;
    private static final int STARS = 46;
    private static final int SMOKE = 12;
    private static final int SPARKS = 7;
    private static final int FIREFLIES = 6;

    private static final String[] MOON = {
        " .--.",
        "(    )",
        " '--'",
    };
    private static final AsciiArt.Ridge HILLS = new AsciiArt.Ridge('/', '\\', '_', '\0', '\0', Palette.GRAY,
            ".:.:", Palette.DARK_GRAY, Palette.DARK_GRAY, 0.1, 0.3, false);

    @Override
    public void draw(Pixels p, long time, int[]... keepClear) {
        drawSky(p, time, keepClear);
        int horizonRow = HORIZON_Y / AsciiArt.CELL_H;
        int groundRow = GROUND_Y / AsciiArt.CELL_H;
        AsciiArt.ridge(p, 7.0, horizonRow, 3, 0.12, 3, groundRow - 1, HILLS, keepClear);
        AsciiArt.ground(p, 0, groundRow, Palette.GRAY, Palette.GRAY, Palette.DARK_GRAY);

        int bombX = (p.width() - SIZE) / 2;
        int spriteY = GROUND_Y - SIZE + 2;
        // sumbu bomb ada di kolom 10, baris 2 sprite
        int fuseX = bombX + 10 * SCALE;
        int fuseY = spriteY + 2 * SCALE;
        drawSmoke(p, time, fuseX, fuseY, keepClear);

        // slime bergantian sedikit memantul, seperti sedang menghangatkan diri
        int sway = (int) (time / 700 % 2);
        AsciiArt.scaled(p, bombX - SIZE - 10, spriteY - sway, SCALE, c -> Sprites.enemy(c, 0, 0));
        AsciiArt.scaled(p, bombX + SIZE + 10, spriteY - (1 - sway), SCALE, c -> Sprites.enemy(c, 0, 0));
        AsciiArt.scaled(p, bombX, spriteY, SCALE, c -> Sprites.bomb(c, 0, 0, Palette.DARK_GRAY, false, time));

        drawSparks(p, time, fuseX, fuseY);
        drawFireflies(p, time);
    }

    /** Bintang yang berkedip bergantian dan bulan di kanan atas. */
    private static void drawSky(Pixels p, long time, int[]... keepClear) {
        AsciiArt.art(p, MOON, 210, 52, Palette.LIGHT_GRAY, keepClear);
        for (int i = 0; i < STARS; i++) {
            int x = (int) (AsciiArt.hash(i * 3L + 1) * p.width());
            int y = (int) (AsciiArt.hash(i * 5L + 2) * (HORIZON_Y - 12));
            if (AsciiArt.covered(x, y, keepClear)) {
                continue;
            }
            long period = 500 + (long) (AsciiArt.hash(i * 7L) * 900);
            int phase = (int) ((time / period + i) % 8);
            if (i % 3 != 0) {
                // bintang kecil: satu pixel yang sesekali padam
                if (phase != 0) {
                    p.pixel(x, y, phase < 4 ? Palette.GRAY : Palette.DARK_GRAY);
                }
            } else {
                char ch = phase == 0 ? '*' : phase < 3 ? '+' : '.';
                AsciiArt.glyph(p, ch, x, y, phase == 0 ? Palette.WHITE : Palette.LIGHT_GRAY, keepClear);
            }
        }
    }

    /** Asap dari sumbu: naik pendek, terbawa angin ke kanan sambil bergoyang, lalu memudar. */
    private static void drawSmoke(Pixels p, long time, int fuseX, int fuseY, int[]... keepClear) {
        for (int i = 0; i < SMOKE; i++) {
            long period = 3200 + (long) (AsciiArt.hash(i * 11L) * 2200);
            double t = ((time + i * 977L) % period) / (double) period;
            int x = fuseX + (int) Math.round(Math.sin(t * 6 + i) * (2 + t * 5) + t * 60);
            int y = fuseY - 6 - (int) (Math.sqrt(t) * 30);
            char ch = t < 0.25 ? '.' : t < 0.7 ? '~' : '\'';
            AsciiArt.glyph(p, ch, x - 1, y, t < 0.45 ? Palette.GRAY : Palette.DARK_GRAY, keepClear);
        }
    }

    /** Percikan kecil dari sumbu: kuning, oranye, lalu merah sebelum hilang. */
    private static void drawSparks(Pixels p, long time, int fuseX, int fuseY) {
        for (int i = 0; i < SPARKS; i++) {
            long period = 700 + (long) (AsciiArt.hash(i * 13L) * 600);
            double t = ((time + i * 311L) % period) / (double) period;
            double dir = (AsciiArt.hash(i * 17L + time / period) - 0.5) * 2;
            int x = fuseX + (int) Math.round(dir * t * 14);
            int y = fuseY - (int) (t * 22) + (int) (t * t * 12);
            int color = t < 0.35 ? Palette.YELLOW : t < 0.7 ? Palette.ORANGE : Palette.RED;
            p.pixel(x, y, color);
        }
    }

    /** Kunang-kunang yang melayang pelan dan berkedip di dekat tanah. */
    private static void drawFireflies(Pixels p, long time) {
        for (int i = 0; i < FIREFLIES; i++) {
            if ((time / 450 + i * 3) % 7 == 0) {
                continue;
            }
            int x = (int) (AsciiArt.hash(i * 19L) * p.width() + Math.sin(time / 1700.0 + i) * 18);
            int y = 150 + (int) (AsciiArt.hash(i * 23L) * 36 + Math.cos(time / 1300.0 + i * 2) * 8);
            p.pixel(x, y, Palette.YELLOW);
            if ((time / 450 + i) % 3 == 0) {
                p.pixel(x + 1, y, Palette.DARK_BROWN);
                p.pixel(x - 1, y, Palette.DARK_BROWN);
            }
        }
    }
}
