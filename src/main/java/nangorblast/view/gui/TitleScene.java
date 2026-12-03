package nangorblast.view.gui;

import java.awt.event.KeyEvent;
import java.util.List;
import java.util.function.Consumer;

import nangorblast.model.entity.Direction;
import nangorblast.view.MenuOption;
import nangorblast.view.audio.Sound;
import nangorblast.view.audio.SoundPlayer;

/**
 * F09.1 - Menu utama: Start Game, Map Maker (B03), Leaderboard (BX4), How to Play,
 * Achievements (BX6), Exit.
 *
 * <p>BX5 - Menu utama juga diam-diam "mendengarkan" Konami Code ({@link SecretCode}).
 * Jika kode dimasukkan, karakter rahasia terbuka dan pesan kuning muncul di bawah menu.
 */
final class TitleScene implements RetroCanvas.Scene {

    private static final int MAX_MESSAGE_CHARS = 40;

    private Consumer<MenuOption> onChoose = option -> { };
    private Runnable onSecretFound = () -> { };
    private String message;
    private int messageColor = Palette.RED;
    private final Menu menu;
    private final SoundPlayer audio;
    private final SecretCode konami = new SecretCode(SecretCode.KONAMI);

    TitleScene(SoundPlayer audio) {
        this.audio = audio;
        menu = new Menu(
                List.of("START GAME", "MAP MAKER", "LEADERBOARD", "HOW TO PLAY", "ACHIEVEMENTS", "EXIT"),
                index -> onChoose.accept(MenuOption.values()[index]), null, this::showError, audio);
    }

    /**
     * Menyiapkan menu; {@code error} (boleh null) ditampilkan di bawah menu.
     *
     * @param onSecretFound BX5 - dipanggil ketika Konami Code berhasil dimasukkan
     */
    KeyHandler prepare(String error, Consumer<MenuOption> onChoose, Runnable onSecretFound) {
        this.onChoose = onChoose;
        this.onSecretFound = onSecretFound;
        showError(error);
        menu.reset();
        konami.reset();
        return new KeyHandler() {
            @Override
            public void keyPressed(KeyEvent e, boolean repeat) {
                // tombol tetap diteruskan ke menu seperti biasa (panah tetap menggerakkan kursor)
                menu.keyPressed(e, repeat);
                // BX5 - catat tombol untuk Easter Egg; tombol yang ditahan (repeat) diabaikan
                if (!repeat && konami.press(e.getKeyCode())) {
                    secretFound();
                }
            }
        };
    }

    private void showError(String text) {
        message = text;
        messageColor = Palette.RED;
    }

    /** BX5 - Kode rahasia ditemukan: beri tanda lewat pesan dan bunyi, lalu buka karakter. */
    private void secretFound() {
        message = "KODE RAHASIA! KARAKTER GNOME TERBUKA";
        messageColor = Palette.YELLOW;
        audio.play(Sound.ACHIEVEMENT);
        onSecretFound.run();
    }

    @Override
    public void draw(Pixels p, long time) {
        p.fill(0, 0, p.width(), p.height(), Palette.BLACK);

        p.textCentered("NANGOR BLAST", 25, Palette.DARK_BROWN, 3);
        p.textCentered("NANGOR BLAST", 24, Palette.YELLOW, 3);

        int x = (p.width() - 100) / 2;
        Sprites.player(p, x, 56, Palette.BLUE, Direction.DOWN, false, time);
        Sprites.bomb(p, x + 28, 56, Palette.DARK_GRAY, false, time);
        Sprites.enemy(p, x + 56, 56);
        Sprites.draco(p, x + 84, 56);

        menu.draw(p, 88);

        if (message != null) {
            int y = 182;
            for (String line : Pixels.wrap(message.toUpperCase(), MAX_MESSAGE_CHARS)) {
                p.textCentered(line, y, messageColor, 1);
                y += BitmapFont.LINE_HEIGHT;
            }
        }
    }
}
