package nangorblast.view.gui;

/**
 * Palet warna terbatas untuk tampilan retro. Setiap warna punya satu karakter kode yang
 * dipakai di definisi sprite ({@link Sprites}).
 */
final class Palette {

    static final int BLACK = 0x14101c;
    static final int DARK_GRAY = 0x3c3c50;
    static final int GRAY = 0x6c6c80;
    static final int LIGHT_GRAY = 0xa8a8b8;
    static final int WHITE = 0xf4f0e4;
    static final int DARK_GREEN = 0x2c6a30;
    static final int GREEN = 0x4c9a3c;
    static final int LIGHT_GREEN = 0x7cc65a;
    static final int DARK_BROWN = 0x6a3c1c;
    static final int BROWN = 0xa8642c;
    static final int YELLOW = 0xf0c040;
    static final int RED = 0xd03c3c;
    static final int ORANGE = 0xff8040;
    static final int PURPLE = 0x6a3ca8;
    static final int LIGHT_PURPLE = 0xa880e0;
    static final int BLUE = 0x2c4cc0;
    static final int LIGHT_BLUE = 0x6ca0ff;
    static final int SKIN = 0xf0b088;
    static final int CYAN = 0x40c8e0;
    static final int SAND = 0xc8b888;
    static final int DARK_SAND = 0x8a7a50;

    /** Penanda pixel transparan pada sprite. */
    static final int NONE = -1;

    private Palette() {
    }

    static int of(char code) {
        return switch (code) {
            case 'k' -> BLACK;
            case 'd' -> DARK_GRAY;
            case 'm' -> GRAY;
            case 'l' -> LIGHT_GRAY;
            case 'w' -> WHITE;
            case 'G' -> DARK_GREEN;
            case 'g' -> GREEN;
            case 'h' -> LIGHT_GREEN;
            case 'b' -> DARK_BROWN;
            case 'o' -> BROWN;
            case 'y' -> YELLOW;
            case 'r' -> RED;
            case 'R' -> ORANGE;
            case 'p' -> PURPLE;
            case 'P' -> LIGHT_PURPLE;
            case 'u' -> BLUE;
            case 'U' -> LIGHT_BLUE;
            case 's' -> SKIN;
            case 'c' -> CYAN;
            case 't' -> SAND;
            case 'T' -> DARK_SAND;
            default -> NONE;
        };
    }
}
