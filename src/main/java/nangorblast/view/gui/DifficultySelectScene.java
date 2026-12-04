package nangorblast.view.gui;

import java.util.List;
import java.util.function.Consumer;

import nangorblast.model.game.Difficulty;
import nangorblast.view.audio.SoundPlayer;

/**
 * BX2 - Layar Pilih Kesulitan, muncul setelah Pilih Mode: EASY, NORMAL, atau HARD.
 *
 * <p>Wajah di atas menu mengikuti pilihan: senang (EASY), datar (NORMAL), atau marah (HARD).
 * Kontrol sama dengan layar Pilih Mode: ATAS/BAWAH memilih, ENTER/SPACE lanjut, ESC kembali ke
 * menu utama.
 */
final class DifficultySelectScene implements RetroCanvas.Scene {

    private static final List<Difficulty> LEVELS = List.of(Difficulty.values());

    /** Wajah senang untuk EASY; 'X' diganti warna tingkat kesulitan. */
    private static final String[] FACE_EASY = {
        ".....kkkkkk.....",
        "...kkXXXXXXkk...",
        "..kXwwXXXXXXXk..",
        ".kXwXXXXXXXXXXk.",
        ".kXXXXXXXXXXXXk.",
        "kXXXXkXXXXkXXXXk",
        "kXXXXkXXXXkXXXXk",
        "kXXXXXXXXXXXXXXk",
        "kXXXXXXXXXXXXXXk",
        "kXXXkXXXXXXkXXXk",
        "kXXXXkXXXXkXXXXk",
        ".kXXXXkkkkXXXXk.",
        ".kXXXXXXXXXXXXk.",
        "..kXXXXXXXXXXk..",
        "...kkXXXXXXkk...",
        ".....kkkkkk.....",
    };
    /** Wajah datar untuk NORMAL. */
    private static final String[] FACE_NORMAL = {
        ".....kkkkkk.....",
        "...kkXXXXXXkk...",
        "..kXwwXXXXXXXk..",
        ".kXwXXXXXXXXXXk.",
        ".kXXXXXXXXXXXXk.",
        "kXXXXkXXXXkXXXXk",
        "kXXXXkXXXXkXXXXk",
        "kXXXXXXXXXXXXXXk",
        "kXXXXXXXXXXXXXXk",
        "kXXXXXXXXXXXXXXk",
        "kXXXXkkkkkkXXXXk",
        ".kXXXXXXXXXXXXk.",
        ".kXXXXXXXXXXXXk.",
        "..kXXXXXXXXXXk..",
        "...kkXXXXXXkk...",
        ".....kkkkkk.....",
    };
    /** Wajah marah untuk HARD. */
    private static final String[] FACE_HARD = {
        ".....kkkkkk.....",
        "...kkXXXXXXkk...",
        "..kXwXXXXXXXXk..",
        ".kXwXXXXXXXXXXk.",
        ".kXXkkXXXXkkXXk.",
        "kXXXXXkXXkXXXXXk",
        "kXXXXkXXXXkXXXXk",
        "kXXXXkXXXXkXXXXk",
        "kXXXXXXXXXXXXXXk",
        "kXXXXXXXXXXXXXXk",
        "kXXXXXkkkkXXXXXk",
        ".kXXXkXXXXkXXXk.",
        ".kXXXXXXXXXXXXk.",
        "..kXXXXXXXXXXk..",
        "...kkXXXXXXkk...",
        ".....kkkkkk.....",
    };

    private static final int ICON_SCALE = 3;
    private static final int ICON_SIZE = 16 * ICON_SCALE;
    private static final int ICON_Y = 38;
    private static final int LABEL_Y = 94;
    private static final int MENU_Y = 114;

    private Consumer<Difficulty> onDone = difficulty -> { };
    private String message;
    private final Menu menu;

    DifficultySelectScene(SoundPlayer audio) {
        menu = new Menu(LEVELS.stream().map(Difficulty::getLabel).toList(),
                index -> onDone.accept(LEVELS.get(index)), () -> onDone.accept(null),
                text -> message = text, audio);
    }

    /** @param onDone menerima tingkat kesulitan yang dipilih, atau null jika pemain menekan ESC */
    KeyHandler prepare(Consumer<Difficulty> onDone) {
        this.onDone = onDone;
        this.message = null;
        menu.reset();
        // NORMAL (sesuai spesifikasi) dipilih lebih dulu supaya Enter langsung main standar
        menu.select(LEVELS.indexOf(Difficulty.defaultDifficulty()));
        return menu;
    }

    private static int colorOf(Difficulty difficulty) {
        return switch (difficulty) {
            case EASY -> Palette.LIGHT_GREEN;
            case NORMAL -> Palette.YELLOW;
            case HARD -> Palette.RED;
        };
    }

    @Override
    public void draw(Pixels p, long time) {
        p.fill(0, 0, p.width(), p.height(), Palette.BLACK);
        p.textCentered("PILIH KESULITAN", 12, Palette.YELLOW, 2);

        Difficulty selected = LEVELS.get(menu.selected());
        drawScaled(p, faceOf(selected), (p.width() - ICON_SIZE) / 2, ICON_Y, colorOf(selected));
        p.textCentered(selected.getLabel(), LABEL_Y, colorOf(selected), 1);

        menu.draw(p, MENU_Y);

        if (message != null) {
            p.textCentered(message, 196, Palette.RED, 1);
        }
        p.textCentered("ATAS/BAWAH PILIH   ENTER LANJUT", 214, Palette.GRAY, 1);
        p.textCentered("ESC KEMBALI", 225, Palette.GRAY, 1);
    }

    private static void drawScaled(Pixels p, String[] rows, int x, int y, int body) {
        for (int row = 0; row < rows.length; row++) {
            for (int col = 0; col < rows[row].length(); col++) {
                char code = rows[row].charAt(col);
                int color = code == 'X' ? body : Palette.of(code);
                if (color != Palette.NONE) {
                    p.fill(x + col * ICON_SCALE, y + row * ICON_SCALE, ICON_SCALE, ICON_SCALE, color);
                }
            }
        }
    }

    private static String[] faceOf(Difficulty difficulty) {
        return switch (difficulty) {
            case EASY -> FACE_EASY;
            case NORMAL -> FACE_NORMAL;
            case HARD -> FACE_HARD;
        };
    }
}
