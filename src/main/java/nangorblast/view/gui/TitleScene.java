package nangorblast.view.gui;

import java.util.List;
import java.util.function.Consumer;

import nangorblast.model.entity.Direction;
import nangorblast.view.MenuOption;
import nangorblast.view.audio.SoundPlayer;

/** F09.1 - Menu utama: 1 Player, 2 Player (B04), How to Play, Achievements (BX6), Exit. */
final class TitleScene implements RetroCanvas.Scene {

    private static final int MAX_MESSAGE_CHARS = 40;

    private Consumer<MenuOption> onChoose = option -> { };
    private String message;
    private final Menu menu;

    TitleScene(SoundPlayer audio) {
        menu = new Menu(List.of("1 PLAYER", "2 PLAYER", "HOW TO PLAY", "ACHIEVEMENTS", "EXIT"),
                index -> onChoose.accept(MenuOption.values()[index]), null, text -> message = text, audio);
    }

    /** Menyiapkan menu; {@code error} (boleh null) ditampilkan di bawah menu. */
    KeyHandler prepare(String error, Consumer<MenuOption> onChoose) {
        this.onChoose = onChoose;
        this.message = error;
        menu.reset();
        return menu;
    }

    @Override
    public void draw(Pixels p, long time) {
        p.fill(0, 0, p.width(), p.height(), Palette.BLACK);

        p.textCentered("NANGOR BLAST", 45, Palette.DARK_BROWN, 3);
        p.textCentered("NANGOR BLAST", 44, Palette.YELLOW, 3);

        int x = (p.width() - 100) / 2;
        Sprites.player(p, x, 84, Palette.BLUE, Direction.DOWN, false, time);
        Sprites.bomb(p, x + 28, 84, Palette.DARK_GRAY, false, time);
        Sprites.enemy(p, x + 56, 84);
        Sprites.draco(p, x + 84, 84);

        menu.draw(p, 126);

        if (message != null) {
            int y = 200;
            for (String line : Pixels.wrap(message.toUpperCase(), MAX_MESSAGE_CHARS)) {
                p.textCentered(line, y, Palette.RED, 1);
                y += BitmapFont.LINE_HEIGHT;
            }
        }
    }
}
