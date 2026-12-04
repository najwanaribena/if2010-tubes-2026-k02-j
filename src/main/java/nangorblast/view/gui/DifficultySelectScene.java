package nangorblast.view.gui;

import java.util.List;
import java.util.function.Consumer;

import nangorblast.model.game.Difficulty;
import nangorblast.view.audio.SoundPlayer;

/**
 * BX2 - Layar Pilih Kesulitan, muncul setelah Pilih Mode: EASY, NORMAL, atau HARD.
 *
 * <p>Jumlah musuh kecil di atas menu menandakan tingkat bahayanya (1 sampai 3), dan tiga baris
 * di bawahnya merangkum apa yang berubah. Kontrol sama dengan layar Pilih Mode: ATAS/BAWAH
 * memilih, ENTER/SPACE lanjut, ESC kembali ke menu utama.
 */
final class DifficultySelectScene implements RetroCanvas.Scene {

    private static final List<Difficulty> LEVELS = List.of(Difficulty.values());
    private static final int DANGER_Y = 40;
    private static final int LABEL_Y = 64;
    private static final int SUMMARY_Y = 80;
    private static final int MENU_Y = 132;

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
        int danger = selected.ordinal() + 1;
        int gap = 4;
        int width = danger * Sprites.TILE + (danger - 1) * gap;
        int x = (p.width() - width) / 2;
        for (int i = 0; i < danger; i++) {
            Sprites.enemy(p, x + i * (Sprites.TILE + gap), DANGER_Y);
        }

        p.textCentered(selected.getLabel(), LABEL_Y, colorOf(selected), 1);
        int y = SUMMARY_Y;
        for (String line : selected.getSummary()) {
            p.textCentered(line, y, Palette.LIGHT_GRAY, 1);
            y += BitmapFont.LINE_HEIGHT;
        }

        menu.draw(p, MENU_Y);

        if (message != null) {
            p.textCentered(message, 196, Palette.RED, 1);
        }
        p.textCentered("ATAS/BAWAH PILIH   ENTER LANJUT", 214, Palette.GRAY, 1);
        p.textCentered("ESC KEMBALI", 225, Palette.GRAY, 1);
    }
}
