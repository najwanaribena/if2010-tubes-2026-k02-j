package nangorblast.view.gui;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
import java.util.function.Function;

import javax.swing.SwingUtilities;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import nangorblast.model.game.Difficulty;
import nangorblast.model.achievement.AchievementStore;
import nangorblast.model.event.GameEvent;
import nangorblast.model.game.GameContext;
import nangorblast.model.game.GameState;
import nangorblast.model.leaderboard.LeaderboardEntry;
import nangorblast.model.map.GameMap;
import nangorblast.model.player.PlayerCharacter;
import nangorblast.view.BoardSnapshot;
import nangorblast.view.GameView;
import nangorblast.view.MapChoice;
import nangorblast.view.MapMakerActions;
import nangorblast.view.MenuOption;
import nangorblast.view.PauseOption;
import nangorblast.view.PlayerMode;
import nangorblast.view.audio.GameSounds;
import nangorblast.view.audio.Music;
import nangorblast.view.audio.Sound;
import nangorblast.view.audio.SoundPlayer;

/**
 * Implementasi {@link GameView} dengan Swing.
 *
 * <h2>Aturan thread</h2>
 * <ul>
 *   <li>Method menu ({@link #showMainMenu()}, {@link #showPauseMenu()}, dst.) dipanggil dari
 *       thread controller. Layar ditampilkan lewat {@code invokeLater}, lalu thread controller
 *       menunggu sampai pemain memilih. Thread controller tidak pernah menjalankan kode Swing.</li>
 *   <li>{@link #render(GameContext)} dipanggil dari thread render. Snapshot diambil di bawah
 *       read lock, lalu diserahkan ke Event Dispatch Thread. EDT tidak pernah menyentuh lock
 *       GameContext, sehingga UI dan game loop tidak bisa saling deadlock.</li>
 * </ul>
 */
public final class SwingView implements GameView {

    private static final Logger log = LoggerFactory.getLogger(SwingView.class);

    private final GameWindow window;
    private final SoundPlayer audio;
    private final AtomicReference<BoardSnapshot> latest = new AtomicReference<>();
    private final AtomicBoolean updateQueued = new AtomicBoolean();
    private volatile String pendingError;

    SwingView(GameWindow window, SoundPlayer audio) {
        this.window = window;
        this.audio = audio;
    }

    /** BX7 - Efek suara mengikuti event permainan. BX6 - Notifikasi achievement. */
    @Override
    public void observe(GameContext context) {
        GameSounds.subscribe(context, audio);
        context.getEventBus().subscribe(GameEvent.AchievementUnlocked.class,
                e -> SwingUtilities.invokeLater(() -> window.notifyAchievement(e.achievement())));
        // F06 & BX1 - ikon Power-Up yang baru diambil muncul sebentar di atas pemain
        context.getEventBus().subscribe(GameEvent.PowerUpCollected.class, e -> {
            int playerId = e.player().getId();
            BoardSnapshot.Item item = BoardSnapshot.itemOf(e.type());
            SwingUtilities.invokeLater(() -> window.notifyPowerUp(playerId, item));
        });
    }

    @Override
    public MenuOption showMainMenu() {
        audio.playMusic(Music.MENU);
        String error = pendingError;
        pendingError = null;
        return await(done -> window.showMainMenu(error, done));
    }

    /** B04 - Menunggu pemain memilih 1 atau 2 pemain (null = kembali ke menu utama). */
    @Override
    public PlayerMode showModeSelect() {
        return await(window::showModeSelect);
    }

    /** BX2 - Menunggu pemain memilih tingkat kesulitan (null = kembali ke menu utama). */
    @Override
    public Difficulty showDifficultySelect() {
        return await(window::showDifficultySelect);
    }

    /** BX3 - Menunggu pemain memilih karakter (null = kembali ke menu utama). */
    @Override
    public PlayerCharacter showCharacterSelect(PlayerMode mode, int playerId) {
        return await(done -> window.showCharacterSelect(mode, playerId, done));
    }

    @Override
    public MapChoice showMapSelect(GameMap defaultMapPreview, List<String> customMaps,
                                   Function<String, GameMap> customMapPreview) {
        return await(done -> window.showMapSelect(defaultMapPreview, customMaps, customMapPreview, done));
    }

    @Override
    public void showMapMaker(MapMakerActions actions) {
        await(done -> window.showMapMaker(actions, () -> done.accept(Boolean.TRUE)));
    }

    @Override
    public String showPlayerNameInput(String initialName) {
        return await(done -> window.showPlayerNameInput(initialName, done));
    }

    @Override
    public boolean showLeaderboard(List<LeaderboardEntry> entries) {
        return await(done -> window.showLeaderboard(entries, done));
    }

    @Override
    public void showPostMatchLeaderboard(List<LeaderboardEntry> entries, LeaderboardEntry currentRun, int rank) {
        await(done -> window.showPostMatchLeaderboard(entries, currentRun, rank, () -> done.accept(Boolean.TRUE)));
    }

    @Override
    public void showHowToPlay() {
        await(done -> window.showHowToPlay(() -> done.accept(Boolean.TRUE)));
    }

    @Override
    public boolean showAchievements(AchievementStore.Snapshot progress) {
        return await(done -> window.showAchievements(progress, done));
    }

    @Override
    public void enterGameScreen() {
        audio.playMusic(Music.GAME);
        SwingUtilities.invokeLater(window::showGame);
    }

    @Override
    public void render(GameContext context) {
        latest.set(context.read(() -> BoardSnapshot.capture(context)));
        // jika EDT sedang sibuk, frame lama dilewati dan hanya snapshot terbaru yang digambar
        if (updateQueued.compareAndSet(false, true)) {
            SwingUtilities.invokeLater(() -> {
                updateQueued.set(false);
                window.updateGame(latest.get());
            });
        }
    }

    @Override
    public PauseOption showPauseMenu() {
        audio.pauseMusic();
        audio.play(Sound.PAUSE);
        return await(window::showPause);
    }

    @Override
    public void showGameOver(GameState result, int finalScore) {
        audio.stopMusic();
        audio.play(result == GameState.WIN ? Sound.WIN : Sound.LOSE);
        await(done -> window.showGameOver(result == GameState.WIN, finalScore, () -> done.accept(Boolean.TRUE)));
    }

    /** Pesan ditampilkan di menu utama berikutnya (mis. map tidak valid, F00.3 poin 7). */
    @Override
    public void showError(String message) {
        log.warn(message);
        pendingError = message;
    }

    @Override
    public void close() {
        audio.close();
        SwingUtilities.invokeLater(window::dispose);
    }

    /** Menampilkan layar di EDT lalu menunggu hasil pilihan pemain. */
    private static <T> T await(Consumer<Consumer<T>> show) {
        if (SwingUtilities.isEventDispatchThread()) {
            throw new IllegalStateException("Menu tidak boleh ditunggu dari Event Dispatch Thread");
        }
        CompletableFuture<T> result = new CompletableFuture<>();
        SwingUtilities.invokeLater(() -> show.accept(result::complete));
        return result.join();
    }
}
