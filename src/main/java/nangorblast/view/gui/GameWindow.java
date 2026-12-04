package nangorblast.view.gui;

import java.awt.Dimension;
import java.awt.GraphicsEnvironment;
import java.awt.Insets;
import java.awt.KeyEventDispatcher;
import java.awt.KeyboardFocusManager;
import java.awt.Rectangle;
import java.awt.Taskbar;
import java.awt.Window;
import java.awt.event.KeyEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.awt.image.BufferedImage;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Function;

import javax.swing.JFrame;
import javax.swing.SwingUtilities;
import javax.swing.WindowConstants;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import nangorblast.model.game.Difficulty;
import nangorblast.model.achievement.Achievement;
import nangorblast.model.achievement.AchievementStore;
import nangorblast.model.leaderboard.LeaderboardEntry;
import nangorblast.model.map.GameMap;
import nangorblast.model.player.PlayerCharacter;
import nangorblast.view.BoardSnapshot;
import nangorblast.view.MapChoice;
import nangorblast.view.MapMakerActions;
import nangorblast.view.MenuOption;
import nangorblast.view.PauseOption;
import nangorblast.view.PlayerMode;
import nangorblast.view.audio.SoundPlayer;

/**
 * Window utama: satu {@link JFrame} berisi {@link RetroCanvas} yang menampilkan salah satu
 * layar (menu utama, How to Play, atau permainan).
 *
 * <p>Seluruh tombol keyboard di window ini diteruskan ke satu {@link KeyHandler} aktif lewat
 * {@link KeyEventDispatcher}, jadi input tidak bergantung pada komponen yang sedang fokus.
 *
 * <p>Semua method wajib dipanggil di Event Dispatch Thread.
 */
final class GameWindow {

    private static final Logger log = LoggerFactory.getLogger(GameWindow.class);

    private final JFrame frame = new JFrame("Nangor Blast");
    private final RetroCanvas canvas = new RetroCanvas();
    private final SoundPlayer audio;
    private final TitleScene titleScene;
    private final ModeSelectScene modeScene;
    private final DifficultySelectScene difficultyScene;
    private final CharacterSelectScene characterScene;
    private final HelpScene helpScene;
    private final GameScene gameScene;
    private final AchievementsScene achievementsScene;
    private final MapSelectScene mapSelectScene;
    private final MapMakerScene mapMakerScene;
    private final PlayerNameScene playerNameScene;
    private final LeaderboardScene leaderboardScene;
    private final AchievementToast toast;
    private final Set<Integer> heldKeys = new HashSet<>();
    private final KeyEventDispatcher dispatcher = this::dispatch;
    private KeyHandler keyHandler;
    /**
     * BX5 - true setelah Konami Code dimasukkan di menu utama. Berlaku selama program
     * berjalan (tidak disimpan ke file), jadi kode perlu dimasukkan lagi setelah game ditutup.
     */
    private boolean secretUnlocked;

    GameWindow(SoundPlayer audio) {
        this.audio = audio;
        this.titleScene = new TitleScene(audio);
        this.modeScene = new ModeSelectScene(audio);
        this.difficultyScene = new DifficultySelectScene(audio);
        this.characterScene = new CharacterSelectScene(audio);
        this.helpScene = new HelpScene(audio);
        this.gameScene = new GameScene(audio);
        this.achievementsScene = new AchievementsScene(audio);
        this.mapSelectScene = new MapSelectScene(audio);
        this.mapMakerScene = new MapMakerScene(audio);
        this.playerNameScene = new PlayerNameScene(audio);
        this.leaderboardScene = new LeaderboardScene(audio);
        this.toast = new AchievementToast(audio, canvas::repaint);
        canvas.setToast(toast);
        frame.setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
        frame.setContentPane(canvas);
        setIcons(Sprites.appIcons());
        frame.addWindowFocusListener(new WindowAdapter() {
            @Override
            public void windowLostFocus(WindowEvent e) {
                heldKeys.clear();
                if (keyHandler != null) {
                    keyHandler.focusLost();
                }
            }
        });
        KeyboardFocusManager.getCurrentKeyboardFocusManager().addKeyEventDispatcher(dispatcher);

        int scale = initialScale();
        canvas.setPreferredSize(new Dimension(RetroCanvas.WIDTH * scale, RetroCanvas.HEIGHT * scale));
        frame.pack();
        Insets insets = frame.getInsets();
        frame.setMinimumSize(new Dimension(RetroCanvas.WIDTH * 2 + insets.left + insets.right,
                RetroCanvas.HEIGHT * 2 + insets.top + insets.bottom));
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);
    }

    // ---- layar ----

    void showMainMenu(String error, Consumer<MenuOption> onChoose) {
        setKeyHandler(titleScene.prepare(error, once(onChoose), () -> secretUnlocked = true));
        canvas.setScene(titleScene);
    }

    /** B04 - Layar pilih mode; {@code onChoose} menerima null jika pemain menekan ESC. */
    void showModeSelect(Consumer<PlayerMode> onChoose) {
        setKeyHandler(modeScene.prepare(once(onChoose)));
        canvas.setScene(modeScene);
    }

    /** BX2 - Layar pilih kesulitan; {@code onChoose} menerima null jika pemain menekan ESC. */
    void showDifficultySelect(Consumer<Difficulty> onChoose) {
        setKeyHandler(difficultyScene.prepare(once(onChoose)));
        canvas.setScene(difficultyScene);
    }

    /** BX3 - Layar pilih karakter; {@code onChoose} menerima null jika pemain menekan ESC. */
    void showCharacterSelect(PlayerMode mode, int playerId, Consumer<PlayerCharacter> onChoose) {
        setKeyHandler(characterScene.prepare(secretUnlocked, playerId, mode == PlayerMode.TWO_PLAYER,
                once(onChoose)));
        canvas.setScene(characterScene);
    }

    void showMapSelect(GameMap defaultPreview, List<String> customMaps,
                       Function<String, GameMap> customLoader, Consumer<MapChoice> onChoose) {
        setKeyHandler(mapSelectScene.prepare(defaultPreview, customMaps, customLoader, once(onChoose)));
        canvas.setScene(mapSelectScene);
    }

    void showMapMaker(MapMakerActions actions, Runnable onExit) {
        Consumer<Boolean> done = once(ignored -> onExit.run());
        setKeyHandler(mapMakerScene.prepare(actions, () -> done.accept(true)));
        canvas.setScene(mapMakerScene);
    }

    /** BX4 - Input nama pemain mode 1 player; {@code onDone} menerima null jika dibatalkan (ESC). */
    void showPlayerNameInput(String initialName, Consumer<String> onDone) {
        setKeyHandler(playerNameScene.prepare(initialName, once(onDone)));
        canvas.setScene(playerNameScene);
    }

    /** BX4 - Layar Leaderboard; {@code onDone} menerima true jika reset, false jika kembali. */
    void showLeaderboard(List<LeaderboardEntry> entries, Consumer<Boolean> onDone) {
        setKeyHandler(leaderboardScene.prepare(entries, once(onDone)));
        canvas.setScene(leaderboardScene);
    }

    /** BX4 - Layar Leaderboard pasca-match dengan sorotan kuning pada run saat ini. */
    void showPostMatchLeaderboard(List<LeaderboardEntry> entries, LeaderboardEntry currentRun,
                                  int rank, Runnable onDone) {
        Consumer<Boolean> done = once(ignored -> onDone.run());
        setKeyHandler(leaderboardScene.preparePostMatch(entries, currentRun, rank, () -> done.accept(true)));
        canvas.setScene(leaderboardScene);
    }

    void showHowToPlay(Runnable onBack) {
        Consumer<Boolean> done = once(ignored -> onBack.run());
        setKeyHandler(helpScene.prepare(() -> done.accept(true)));
        canvas.setScene(helpScene);
    }

    void showAchievements(AchievementStore.Snapshot progress, Consumer<Boolean> onDone) {
        setKeyHandler(achievementsScene.prepare(progress, once(onDone)));
        canvas.setScene(achievementsScene);
    }

    /** BX6 - Notifikasi achievement baru; antre jika notifikasi lain masih tampil. */
    void notifyPowerUp(int playerId, BoardSnapshot.Item item) {
        gameScene.showPickup(playerId, item, System.currentTimeMillis());
    }

    void notifyAchievement(Achievement achievement) {
        toast.show(achievement);
        canvas.repaint();
    }

    void showGame() {
        gameScene.hideOverlay();
        canvas.setScene(gameScene);
    }

    void updateGame(BoardSnapshot snapshot) {
        gameScene.update(snapshot);
        canvas.repaint();
    }

    void showPause(Consumer<PauseOption> onChoose) {
        setKeyHandler(gameScene.showPause(once(option -> {
            gameScene.hideOverlay();
            onChoose.accept(option);
        })));
        canvas.repaint();
    }

    void showGameOver(boolean win, int finalScore, Runnable onDone) {
        Consumer<Boolean> done = once(ignored -> onDone.run());
        setKeyHandler(gameScene.showGameOver(win, finalScore, () -> done.accept(true)));
        canvas.repaint();
    }

    void dispose() {
        KeyboardFocusManager.getCurrentKeyboardFocusManager().removeKeyEventDispatcher(dispatcher);
        frame.dispose();
    }

    // ---- keyboard ----

    void setKeyHandler(KeyHandler handler) {
        keyHandler = handler;
    }

    /** Melepas {@code handler} hanya jika ia masih handler aktif. */
    void clearKeyHandler(KeyHandler handler) {
        if (keyHandler == handler) {
            keyHandler = null;
        }
    }

    private boolean dispatch(KeyEvent e) {
        Window source = e.getComponent() instanceof Window w ? w : SwingUtilities.getWindowAncestor(e.getComponent());
        if (source != frame) {
            return false;
        }
        switch (e.getID()) {
            case KeyEvent.KEY_PRESSED -> {
                boolean repeat = !heldKeys.add(e.getKeyCode());
                // BX7 - M mematikan/menyalakan suara di layar mana pun kecuali saat mengetik teks
                if (e.getKeyCode() == KeyEvent.VK_M && (keyHandler == null || !keyHandler.handlesTextInput())) {
                    if (!repeat) {
                        canvas.setMuted(audio.toggleMute());
                    }
                    return true;
                }
                if (keyHandler != null) {
                    keyHandler.keyPressed(e, repeat);
                    canvas.repaint();
                }
            }
            case KeyEvent.KEY_RELEASED -> {
                heldKeys.remove(e.getKeyCode());
                if (keyHandler != null) {
                    keyHandler.keyReleased(e);
                }
            }
            default -> {
                // KEY_TYPED tidak dipakai
            }
        }
        return true;
    }

    /**
     * Membungkus callback pilihan menu: hanya pilihan pertama yang diteruskan, dan input
     * keyboard dilepas sampai layar berikutnya memasang handler-nya sendiri.
     */
    private <T> Consumer<T> once(Consumer<T> callback) {
        boolean[] used = {false};
        return value -> {
            if (used[0]) {
                return;
            }
            used[0] = true;
            keyHandler = null;
            callback.accept(value);
        };
    }

    // ---- ukuran & ikon ----

    /** Skala bulat terbesar yang muat di sekitar 85% layar (minimal 2, maksimal 5). */
    private static int initialScale() {
        Rectangle screen = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        int scale = (int) Math.min(screen.width * 0.85 / RetroCanvas.WIDTH, screen.height * 0.85 / RetroCanvas.HEIGHT);
        return Math.max(2, Math.min(5, scale));
    }

    /** Ikon title bar (Windows/Linux) dan dock (macOS). */
    private void setIcons(List<BufferedImage> icons) {
        frame.setIconImages(icons);
        try {
            if (Taskbar.isTaskbarSupported() && Taskbar.getTaskbar().isSupported(Taskbar.Feature.ICON_IMAGE)) {
                Taskbar.getTaskbar().setIconImage(icons.get(icons.size() - 1));
            }
        } catch (UnsupportedOperationException | SecurityException e) {
            log.debug("Ikon taskbar tidak didukung di platform ini", e);
        }
    }
}
