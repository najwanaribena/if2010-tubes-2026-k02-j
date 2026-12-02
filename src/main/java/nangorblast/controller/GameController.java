package nangorblast.controller;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import nangorblast.model.achievement.AchievementStore;
import nangorblast.model.achievement.AchievementTracker;
import nangorblast.model.player.PlayerCharacter;
import nangorblast.model.event.GameEvent;
import nangorblast.model.game.GameContext;
import nangorblast.model.game.GameInitializer;
import nangorblast.model.game.GameState;
import nangorblast.model.game.ScoreManager;
import nangorblast.model.map.GameMap;
import nangorblast.model.map.InvalidMapException;
import nangorblast.util.GameConfig;
import nangorblast.view.GameView;
import nangorblast.view.InputSource;
import nangorblast.view.UserInterface;

/**
 * F09 - Game Flow.
 *
 * <p>Mengatur alur menu utama dan siklus permainan. Controller hanya berkomunikasi
 * dengan View lewat interface {@link GameView} / {@link InputSource}, sehingga
 * controller tidak bergantung pada library UI tertentu.
 */
public class GameController {

    private static final Logger log = LoggerFactory.getLogger(GameController.class);

    private final GameConfig config;
    private final GameView view;
    private final InputSource input;
    private final GameContext context = new GameContext();
    private final GameInitializer initializer;
    private final ScoreManager scoreManager;
    private final AchievementStore achievements;

    public GameController(GameConfig config, UserInterface ui) {
        this(config, ui, AchievementStore.load(AchievementStore.DEFAULT_PATH));
    }

    public GameController(GameConfig config, UserInterface ui, AchievementStore achievements) {
        this.config = config;
        this.achievements = achievements;
        this.view = ui.view();
        this.input = ui.input();
        this.initializer = new GameInitializer(config.timerSeconds(), config.ticksPerSecond());
        this.scoreManager = new ScoreManager(context);
        new AchievementTracker(context, achievements);
        view.observe(context);
    }

    /** F09.1 - Loop menu utama sampai pemain memilih Exit. */
    public void run() {
        log.info("Nangor Blast dimulai");
        while (true) {
            context.write(() -> context.setGameState(GameState.MENU));
            switch (view.showMainMenu()) {
                case START_GAME -> startGame();
                case HOW_TO_PLAY -> view.showHowToPlay();
                case ACHIEVEMENTS -> showAchievements();
                case EXIT -> {
                    log.info("Keluar dari permainan");
                    achievements.close();
                    return;
                }
            }
        }
    }

    /** BX6 - Layar Achievements; tampil lagi setelah reset supaya pemain melihat hasilnya. */
    private void showAchievements() {
        while (view.showAchievements(achievements.snapshot())) {
            achievements.reset();
            log.info("Progres achievement di-reset");
        }
    }

    /** F09.1.2 - Start Game: inisialisasi (F00) lalu jalankan permainan. */
    private void startGame() {
        // BX3 - pilih karakter dulu; Escape di layar pilih karakter kembali ke menu utama
        PlayerCharacter character = view.showCharacterSelect();
        if (character == null) {
            return;
        }
        initializer.setCharacter(character);
        try {
            GameMap map = GameMap.load(config.mapPath());
            initializer.initialize(context, map);
        } catch (InvalidMapException e) {
            // F00.3 poin 7: tampilkan pesan kesalahan, permainan tidak dimulai
            log.error("Map tidak valid", e);
            view.showError("Map tidak valid: " + e.getMessage());
            return;
        }
        playSession();
    }

    /** F09.3 - Menjalankan game loop sampai pemain kembali ke menu utama. */
    private void playSession() {
        GameLoop loop = new GameLoop(context, view, input, config.tickMillis(), config.ticksPerSecond());
        while (true) {
            context.write(() -> context.setGameState(GameState.PLAYING));
            GameState outcome = loop.run();
            if (outcome == GameState.PAUSED) {
                if (!handlePause()) {
                    return;
                }
            } else {
                finishGame(outcome);
                return;
            }
        }
    }

    /** F09.4 - Permainan berakhir: beri bonus jika menang, lalu tampilkan skor akhir. */
    private void finishGame(GameState result) {
        if (result == GameState.WIN) {
            scoreManager.applyWinBonus();
        }
        int finalScore = context.writeAndGet(() -> {
            context.setGameState(result);
            context.getEventBus().publish(new GameEvent.GameEnded(result));
            return context.getScore();
        });
        log.info("Permainan selesai: {} dengan skor {}", result, finalScore);
        view.showGameOver(result, finalScore);
    }

    /**
     * F09.5 - Menu pause.
     *
     * @return true jika permainan dilanjutkan, false jika kembali ke menu utama
     */
    private boolean handlePause() {
        context.write(() -> context.setGameState(GameState.PAUSED));
        return switch (view.showPauseMenu()) {
            case RESUME -> true;
            case RESTART -> {
                initializer.restart(context);
                yield true;
            }
            case MAIN_MENU -> false;
        };
    }
}
