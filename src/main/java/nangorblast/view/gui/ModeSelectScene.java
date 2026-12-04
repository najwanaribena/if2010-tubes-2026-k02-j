package nangorblast.view.gui;

import java.util.List;
import java.util.function.Consumer;

import nangorblast.model.entity.Direction;
import nangorblast.view.PlayerMode;
import nangorblast.view.audio.SoundPlayer;

/**
 * B04 - Layar Pilih Mode, muncul pertama setelah START GAME: 1 PLAYER atau 2 PLAYER (co-op).
 *
 * <p>Gambar di atas menu mengikuti pilihan: satu pemain, atau Player 1 dan Player 2 (baju merah)
 * berdampingan. Kontrol: ATAS/BAWAH atau W/S memilih, angka 1-2 langsung memilih, ENTER/SPACE
 * lanjut ke Pilih Karakter, ESC kembali ke menu utama.
 */
final class ModeSelectScene implements RetroCanvas.Scene {

    private static final List<PlayerMode> MODES = List.of(PlayerMode.values());
    private static final int CARD_W = 72;
    private static final int CARD_H = 36;
    private static final int CARD_Y = 38;
    private static final int SPRITE_Y = CARD_Y + (CARD_H - Sprites.TILE) / 2;
    private static final int RULES_Y = 110;

    private static final List<String> ONE_PLAYER_RULES = List.of(
            "PINTU TERBUKA SETELAH SEMUA MUSUH KALAH");
    /** Ringkasan aturan B04 supaya pemain tahu bedanya sebelum bermain berdua. */
    private static final List<String> TWO_PLAYER_RULES = List.of(
            "NYAWA, POWER-UP, DAN BOMB MASING-MASING",
            "SKOR DAN TIMER DIPAKAI BERSAMA",
            "LEDAKAN JUGA MELUKAI TEMAN",
            "PINTU TERBUKA SETELAH DRACO KALAH");

    private Consumer<PlayerMode> onDone = mode -> { };
    private String message;
    private final Menu menu;

    ModeSelectScene(SoundPlayer audio) {
        menu = new Menu(List.of("1 PLAYER", "2 PLAYER"),
                index -> onDone.accept(MODES.get(index)), () -> onDone.accept(null),
                text -> message = text, audio);
    }

    /** @param onDone menerima mode yang dipilih, atau null jika pemain menekan ESC */
    KeyHandler prepare(Consumer<PlayerMode> onDone) {
        this.onDone = onDone;
        this.message = null;
        menu.reset();
        return menu;
    }

    private static void drawRules(Pixels p, List<String> rules) {
        int y = RULES_Y;
        for (String rule : rules) {
            p.textCentered(rule, y, Palette.LIGHT_GRAY, 1);
            y += BitmapFont.LINE_HEIGHT;
        }
    }

    @Override
    public void draw(Pixels p, long time) {
        p.fill(0, 0, p.width(), p.height(), Palette.BLACK);
        p.textCentered("PILIH MODE", 12, Palette.YELLOW, 2);

        int center = p.width() / 2;
        p.fill(center - CARD_W / 2, CARD_Y, CARD_W, CARD_H, Palette.DARK_GRAY);
        p.frame(center - CARD_W / 2, CARD_Y, CARD_W, CARD_H, Palette.YELLOW);
        if (MODES.get(menu.selected()) == PlayerMode.ONE_PLAYER) {
            Sprites.player(p, center - Sprites.TILE / 2, SPRITE_Y, Palette.BLUE, Direction.DOWN, false, time);
            p.textCentered("MAIN SENDIRIAN", 86, Palette.LIGHT_BLUE, 1);
            drawRules(p, ONE_PLAYER_RULES);
        } else {
            Sprites.player(p, center - Sprites.TILE - 6, SPRITE_Y, Palette.BLUE, Direction.DOWN, false, time);
            Sprites.player(p, center + 6, SPRITE_Y, Palette.RED, Direction.DOWN, false, time);
            p.textCentered("CO-OP DI SATU KEYBOARD", 86, Palette.LIGHT_BLUE, 1);
            p.textCentered("P1 WASD   P2 PANAH", 97, Palette.WHITE, 1);
            drawRules(p, TWO_PLAYER_RULES);
        }

        menu.draw(p, 162);

        if (message != null) {
            p.textCentered(message, 196, Palette.RED, 1);
        }
        p.textCentered("ATAS/BAWAH PILIH   ENTER LANJUT", 214, Palette.GRAY, 1);
        p.textCentered("ESC KEMBALI", 225, Palette.GRAY, 1);
    }
}
