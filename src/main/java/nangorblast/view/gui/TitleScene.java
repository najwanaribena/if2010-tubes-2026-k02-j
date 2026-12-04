package nangorblast.view.gui;

import java.awt.event.KeyEvent;
import java.util.List;
import java.util.Random;
import java.util.function.Consumer;

import nangorblast.view.MenuOption;
import nangorblast.view.audio.Sound;
import nangorblast.view.audio.SoundPlayer;

/**
 * F09.1 - Menu utama: Start Game, Map Maker (B03), Leaderboard (BX4), How to Play,
 * Achievements (BX6), Exit.
 *
 * <p>BX5 - Menu utama juga diam-diam "mendengarkan" Konami Code ({@link SecretCode}).
 * Jika kode dimasukkan, karakter rahasia terbuka dan pesan kuning muncul di bawah menu.
 *
 * <p>Latar belakangnya animasi ASCII ({@link MenuBackdrop}) yang dipilih acak setiap kali menu
 * utama muncul: Perjalanan, Api Unggun, atau Langit Draco.
 */
final class TitleScene implements RetroCanvas.Scene {

    private static final int MAX_MESSAGE_CHARS = 40;

    private static final String TITLE = "NANGOR BLAST";
    private static final int TITLE_Y = 12;
    private static final int MENU_Y = 68;
    private static final int MESSAGE_Y = MENU_Y + 6 * Menu.LINE_HEIGHT + 4;

    private static final List<MenuBackdrop> BACKDROPS =
            List.of(new JourneyBackdrop(), new CampfireBackdrop(), new DracoSkyBackdrop());
    private final Random random = new Random();
    private MenuBackdrop backdrop = BACKDROPS.get(0);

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
        backdrop = BACKDROPS.get(random.nextInt(BACKDROPS.size()));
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
    public boolean animated() {
        return true;
    }

    @Override
    public void draw(Pixels p, long time) {
        p.fill(0, 0, p.width(), p.height(), Palette.BLACK);
        int titleW = BitmapFont.width(TITLE, 3);
        int[] titleArea = {(p.width() - titleW) / 2 - 6, TITLE_Y - 6, titleW + 12, 34};
        // area menu selebar opsi terpanjang ditambah ruang kursor di kiri (dibuat simetris)
        int menuW = menu.width() + 28;
        int[] menuArea = {(p.width() - menuW) / 2, MENU_Y - 6, menuW, 6 * Menu.LINE_HEIGHT + 4};
        backdrop.draw(p, time, titleArea, menuArea);

        p.textCentered(TITLE, TITLE_Y + 1, Palette.DARK_BROWN, 3);
        p.textCentered(TITLE, TITLE_Y, Palette.YELLOW, 3);
        menu.drawCentered(p, MENU_Y);

        if (message != null) {
            List<String> lines = Pixels.wrap(message.toUpperCase(), MAX_MESSAGE_CHARS);
            p.fill(0, MESSAGE_Y - 3, p.width(), lines.size() * BitmapFont.LINE_HEIGHT + 4, Palette.BLACK);
            int y = MESSAGE_Y;
            for (String line : lines) {
                p.textCentered(line, y, messageColor, 1);
                y += BitmapFont.LINE_HEIGHT;
            }
        }
    }
}
