package nangorblast.view.gui;

import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import nangorblast.model.entity.Direction;
import nangorblast.view.BoardSnapshot.Actor;
import nangorblast.view.BoardSnapshot.Effect;
import nangorblast.view.BoardSnapshot.Item;
import nangorblast.view.BoardSnapshot.Terrain;

/**
 * Pixel art 16x16 untuk setiap tile, item, efek, dan karakter.
 *
 * <p>Sprite ditulis sebagai baris karakter kode {@link Palette} ('.' = transparan,
 * 'X' = warna badan yang bisa diganti). Animasi memakai {@code time} (milidetik).
 */
final class Sprites {

    static final int TILE = 16;

    private static final String[] PLAYER = {
        "................",
        ".....kkkkkk.....",
        "....kyyyyyyk....",
        "...kyyywwyyyk...",
        "...kyyyyyyyyk...",
        "...kkkkkkkkkk...",
        "....kssssssk....",
        "....kssssssk....",
        "....kssssssk....",
        ".....kkkkkk.....",
        "....kXXXXXXk....",
        "...kXXXXXXXXk...",
        "...ksXXXXXXsk...",
        "....kXXk.kXXk...",
        "....kXXk.kXXk...",
        "....kkkk.kkkk...",
    };
    private static final int PLAYER_EYE_ROW = 7;

    private static final String[] ENEMY = {
        "................",
        "................",
        "................",
        "......kkkk......",
        "....kkPPPPkk....",
        "...kPPPPPPPPk...",
        "..kPPwwPPwwPPk..",
        "..kPPwkPPwkPPk..",
        "..kPPPPPPPPPPk..",
        ".kPPPPPPPPPPPPk.",
        ".kpPPPPPPPPPPpk.",
        ".kppPPPPPPPPppk.",
        ".kppppppppppppk.",
        ".kkkkkkkkkkkkkk.",
        "................",
        "................",
    };

    private static final String[] DRACO = {
        "..y..........y..",
        "..yy........yy..",
        "...yy.kkkk.yy...",
        "G...kkggggkk...G",
        "GG.kggggggggk.GG",
        "GGGkgyykkyygkGGG",
        "GGGkggggggggkGGG",
        ".GGkgghhhhggkGG.",
        ".G.kghhhhhhgk.G.",
        "...kghkhhkhgk...",
        "...kgghhhhggk...",
        "....kgrrrrgk....",
        ".....kggggk.....",
        "......kkkk......",
        "................",
        "................",
    };

    private static final String[] BOMB = {
        "................",
        "................",
        "..........o.....",
        ".........o......",
        "......kkkok.....",
        "....kkXXXXkk....",
        "...kXwwXXXXXk...",
        "..kXwwXXXXXXXk..",
        "..kXwXXXXXXXXk..",
        "..kXXXXXXXXXXk..",
        "..kXXXXXXXXXXk..",
        "..kXXXXXXXXXXk..",
        "...kXXXXXXXXk...",
        "....kkXXXXkk....",
        "......kkkk......",
        "................",
    };

    private static final String[] ICON_BOMB_UP = {
        ".....y..",
        "....o...",
        "..kkkk..",
        ".kwkkkk.",
        ".kkkkkk.",
        ".kkkkkk.",
        "..kkkk..",
        "........",
    };

    private static final String[] ICON_FIRE_UP = {
        "...y....",
        "...yy...",
        "..yRy...",
        "..yRRy..",
        ".yRRRy..",
        ".yRwRRy.",
        ".yRwwRy.",
        "..yyyy..",
    };

    private static final String[] ICON_SPEED_UP = {
        "........",
        ".w...w..",
        ".ww..ww.",
        ".www.www",
        ".ww..ww.",
        ".w...w..",
        "........",
        "........",
    };

    private static final String[] ICON_REMOTE = {
        ".....r..",
        "....l...",
        "...l....",
        "..kkkk..",
        "..kwwk..",
        "..krrk..",
        "..kwwk..",
        "..kkkk..",
    };

    private static final String[] ICON_HEART = {
        "........",
        ".rr.rr..",
        "rrrrrrr.",
        "rwrrrrr.",
        "rrrrrrr.",
        ".rrrrr..",
        "..rrr...",
        "...r....",
    };

    private Sprites() {
    }

    // ---- terrain ----

    static void terrain(Pixels p, Terrain terrain, int col, int row, int x, int y, boolean exitOpen, long time) {
        floor(p, col, row, x, y);
        switch (terrain) {
            case FLOOR -> {
                // lantai saja
            }
            case EXIT -> exit(p, x, y, exitOpen, time);
            case INDESTRUCTIBLE -> wall(p, x, y);
            case DESTRUCTIBLE -> crate(p, x, y);
            case REINFORCED -> ruin(p, col, row, x, y);
        }
    }

    private static void floor(Pixels p, int col, int row, int x, int y) {
        p.fill(x, y, TILE, TILE, Palette.GREEN);
        int h = hash(col, row);
        for (int i = 0; i < 3; i++) {
            int tx = x + 2 + ((h >> (i * 4)) & 0xB);
            int ty = y + 3 + ((h >> (i * 4 + 12)) & 0xB);
            p.pixel(tx, ty, Palette.LIGHT_GREEN);
            p.pixel(tx + 1, ty - 1, Palette.LIGHT_GREEN);
            p.pixel(tx + 1, ty, Palette.DARK_GREEN);
        }
    }

    private static void wall(Pixels p, int x, int y) {
        p.fill(x, y, TILE, TILE, Palette.GRAY);
        p.fill(x, y, TILE, 1, Palette.LIGHT_GRAY);
        p.fill(x, y + 8, TILE, 1, Palette.LIGHT_GRAY);
        p.fill(x, y + 7, TILE, 1, Palette.DARK_GRAY);
        p.fill(x, y + 15, TILE, 1, Palette.DARK_GRAY);
        p.fill(x + 7, y, 1, 7, Palette.DARK_GRAY);
        p.fill(x + 15, y, 1, 7, Palette.DARK_GRAY);
        p.fill(x + 3, y + 8, 1, 7, Palette.DARK_GRAY);
        p.fill(x + 11, y + 8, 1, 7, Palette.DARK_GRAY);
    }

    private static void crate(Pixels p, int x, int y) {
        p.fill(x + 1, y + 1, 14, 14, Palette.BLACK);
        p.fill(x + 2, y + 2, 12, 12, Palette.DARK_BROWN);
        p.fill(x + 3, y + 3, 10, 10, Palette.BROWN);
        for (int i = 0; i < 10; i++) {
            p.pixel(x + 3 + i, y + 12 - i, Palette.DARK_BROWN);
            p.pixel(x + 4 + i, y + 12 - i, Palette.DARK_BROWN);
        }
        p.fill(x + 3, y + 3, 10, 1, Palette.YELLOW);
    }

    private static void ruin(Pixels p, int col, int row, int x, int y) {
        p.fill(x + 1, y + 1, 14, 14, Palette.BLACK);
        p.fill(x + 2, y + 2, 12, 12, Palette.SAND);
        p.frame(x + 4, y + 4, 8, 8, Palette.DARK_SAND);
        p.fill(x + 2, y + 13, 12, 1, Palette.DARK_SAND);
        p.pixel(x + 8, y + 5, Palette.DARK_SAND);
        p.pixel(x + 7, y + 6, Palette.DARK_SAND);
        p.pixel(x + 8, y + 7, Palette.DARK_SAND);
        int h = hash(col, row);
        p.fill(x + 2 + (h & 3), y + 11, 3, 2, Palette.GREEN);
        p.fill(x + 10, y + 2 + ((h >> 2) & 3), 2, 2, Palette.GREEN);
    }

    private static void exit(Pixels p, int x, int y, boolean open, long time) {
        p.fill(x + 3, y + 3, 10, 12, Palette.LIGHT_GRAY);
        p.fill(x + 4, y + 2, 8, 1, Palette.LIGHT_GRAY);
        p.fill(x + 3, y + 15, 10, 1, Palette.DARK_GRAY);
        if (open) {
            int shift = (int) (time / 150 % 3);
            for (int row = 0; row < 10; row++) {
                int[] colors = {Palette.CYAN, Palette.WHITE, Palette.LIGHT_BLUE};
                p.fill(x + 5, y + 4 + row, 6, 1, colors[(row + shift) % 3]);
            }
        } else {
            p.fill(x + 5, y + 4, 6, 11, Palette.BLACK);
            p.fill(x + 7, y + 8, 2, 1, Palette.YELLOW);
            p.fill(x + 6, y + 9, 4, 3, Palette.YELLOW);
        }
    }

    // ---- item ----

    static void item(Pixels p, Item item, int x, int y, long time) {
        switch (item) {
            case NONE -> {
                // kosong
            }
            case BOMB_NORMAL -> bomb(p, x, y, Palette.DARK_GRAY, false, time);
            case BOMB_PUMPED -> bomb(p, x, y, Palette.RED, false, time);
            case BOMB_REMOTE -> bomb(p, x, y, Palette.BLUE, true, time);
            case BOMB_UP -> powerUp(p, x, y, ICON_BOMB_UP);
            case FIRE_UP -> powerUp(p, x, y, ICON_FIRE_UP);
            case SPEED_UP -> powerUp(p, x, y, ICON_SPEED_UP);
            case REMOTE_DETONATOR -> powerUp(p, x, y, ICON_REMOTE);
            case HEART -> powerUp(p, x, y, ICON_HEART);
        }
    }

    static void bomb(Pixels p, int x, int y, int body, boolean remote, long time) {
        p.sprite(BOMB, x, y, body);
        boolean blink = time / 150 % 2 == 0;
        if (remote) {
            p.fill(x + 10, y + 1, 1, 3, Palette.LIGHT_GRAY);
            p.pixel(x + 10, y, blink ? Palette.LIGHT_GREEN : Palette.DARK_GREEN);
        } else {
            int spark = blink ? Palette.YELLOW : Palette.ORANGE;
            p.pixel(x + 11, y + 1, spark);
            p.pixel(x + 10, y, spark);
            p.pixel(x + 12, y, spark);
            p.pixel(x + 12, y + 2, spark);
        }
    }

    private static void powerUp(Pixels p, int x, int y, String[] icon) {
        p.fill(x + 1, y + 1, 14, 14, Palette.BLACK);
        p.fill(x + 2, y + 2, 12, 12, Palette.BLUE);
        p.fill(x + 2, y + 2, 12, 1, Palette.LIGHT_BLUE);
        p.sprite(icon, x + 4, y + 4);
    }

    // ---- efek ----

    static void effect(Pixels p, Effect effect, int x, int y, long time) {
        switch (effect) {
            case NONE -> {
                // kosong
            }
            case EXPLOSION -> {
                int inset = time / 100 % 2 == 0 ? 2 : 3;
                p.fill(x, y, TILE, TILE, Palette.ORANGE);
                p.fill(x + inset, y + inset, TILE - 2 * inset, TILE - 2 * inset, Palette.YELLOW);
                p.fill(x + inset + 3, y + inset + 3, TILE - 2 * inset - 6, TILE - 2 * inset - 6, Palette.WHITE);
            }
            case WARNING -> {
                if (time / 150 % 2 == 0) {
                    p.dither(x, y, TILE, TILE, Palette.RED);
                }
                p.frame(x, y, TILE, TILE, Palette.RED);
                p.text("!", x + 6, y + 4, Palette.WHITE);
            }
        }
    }

    // ---- aktor ----

    static void actor(Pixels p, Actor actor, int x, int y, Direction facing, boolean invulnerable, long time) {
        switch (actor) {
            case NONE -> {
                // kosong
            }
            case PLAYER_1 -> player(p, x, y, Palette.BLUE, facing, invulnerable, time);
            case PLAYER_2 -> player(p, x, y, Palette.RED, facing, invulnerable, time);
            case ENEMY -> p.sprite(ENEMY, x, y + (int) (time / 250 % 2));
            case BOSS -> p.sprite(DRACO, x, y);
        }
    }

    static void player(Pixels p, int x, int y, int suit, Direction facing, boolean invulnerable, long time) {
        if (invulnerable && time / 100 % 2 == 0) {
            return;
        }
        p.sprite(PLAYER, x, y, suit);
        int eyeY = y + PLAYER_EYE_ROW;
        Direction dir = facing == null ? Direction.DOWN : facing;
        switch (dir) {
            case DOWN -> {
                p.pixel(x + 6, eyeY, Palette.BLACK);
                p.pixel(x + 9, eyeY, Palette.BLACK);
            }
            case LEFT -> {
                p.pixel(x + 5, eyeY, Palette.BLACK);
                p.pixel(x + 8, eyeY, Palette.BLACK);
            }
            case RIGHT -> {
                p.pixel(x + 7, eyeY, Palette.BLACK);
                p.pixel(x + 10, eyeY, Palette.BLACK);
            }
            case UP -> {
                // membelakangi layar: mata tidak terlihat
            }
        }
    }

    static void enemy(Pixels p, int x, int y) {
        p.sprite(ENEMY, x, y);
    }

    static void draco(Pixels p, int x, int y) {
        p.sprite(DRACO, x, y);
    }

    private static final String[] TROPHY = {
        "..XXXXXXX..",
        "XXXwXXXXXXX",
        "X.XwXXXXX.X",
        "X.XXXXXXX.X",
        ".XXXXXXXXX.",
        "...XXXXX...",
        "....XXX....",
        ".....X.....",
        "....XXX....",
        "...XXXXX...",
    };
    private static final String[] TROPHY_LOCKED = Arrays.stream(TROPHY)
            .map(row -> row.replace('w', 'X')).toArray(String[]::new);

    /** BX6 - Piala 11x10: kuning jika achievement sudah terbuka, abu-abu jika belum. */
    static void trophy(Pixels p, int x, int y, boolean unlocked) {
        if (unlocked) {
            p.sprite(TROPHY, x, y, Palette.YELLOW);
        } else {
            p.sprite(TROPHY_LOCKED, x, y, Palette.DARK_GRAY);
        }
    }

    /** Bar health 14x2 di atas tile boss. */
    static void healthBar(Pixels p, int x, int y, int health, int maxHealth) {
        p.fill(x + 1, y - 3, 14, 2, Palette.BLACK);
        int filled = maxHealth <= 0 ? 0 : 14 * Math.max(0, health) / maxHealth;
        p.fill(x + 1, y - 3, filled, 2, Palette.RED);
    }

    /** Ikon aplikasi (bomb) dalam beberapa ukuran untuk title bar, taskbar, dan dock. */
    static List<BufferedImage> appIcons() {
        BufferedImage base = new BufferedImage(TILE, TILE, BufferedImage.TYPE_INT_ARGB);
        bomb(new Pixels(base), 0, 0, Palette.DARK_GRAY, false, 0);
        List<BufferedImage> icons = new ArrayList<>();
        for (int scale : new int[] {1, 2, 4, 8, 16}) {
            BufferedImage icon = new BufferedImage(TILE * scale, TILE * scale, BufferedImage.TYPE_INT_ARGB);
            for (int y = 0; y < icon.getHeight(); y++) {
                for (int x = 0; x < icon.getWidth(); x++) {
                    icon.setRGB(x, y, base.getRGB(x / scale, y / scale));
                }
            }
            icons.add(icon);
        }
        return icons;
    }

    private static int hash(int x, int y) {
        int h = x * 73856093 ^ y * 19349663;
        h ^= h >>> 13;
        h *= 0x5bd1e995;
        return h ^ (h >>> 15);
    }
}
