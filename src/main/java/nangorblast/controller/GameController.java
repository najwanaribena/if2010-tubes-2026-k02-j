package nangorblast.controller;

import java.io.IOException;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import nangorblast.model.game.Difficulty;
import nangorblast.model.achievement.AchievementStore;
import nangorblast.model.achievement.AchievementTracker;
import nangorblast.model.player.PlayerCharacter;
import nangorblast.model.event.GameEvent;
import nangorblast.model.game.GameContext;
import nangorblast.model.game.GameInitializer;
import nangorblast.model.game.GameState;
import nangorblast.model.game.ScoreManager;
import nangorblast.model.leaderboard.LeaderboardEntry;
import nangorblast.model.leaderboard.LeaderboardStore;
import nangorblast.model.map.CustomMapStore;
import nangorblast.model.map.GameMap;
import nangorblast.model.map.InvalidMapException;
import nangorblast.model.map.MapDraft;
import nangorblast.model.map.RandomMapGenerator;
import nangorblast.util.GameConfig;
import nangorblast.view.GameView;
import nangorblast.view.InputSource;
import nangorblast.view.MapChoice;
import nangorblast.view.MapMakerActions;
import nangorblast.view.PlayerMode;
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
    private final CustomMapStore customMapStore;
    private final RandomMapGenerator randomMapGenerator;
    private final LeaderboardStore leaderboard;
    private String currentPlayerName = "";
    /** BX4 - Hanya permainan di map default yang masuk leaderboard, supaya skornya sebanding. */
    private boolean playingDefaultMap;

    public GameController(GameConfig config, UserInterface ui) {
        this(config, ui, AchievementStore.load(AchievementStore.DEFAULT_PATH));
    }

    public GameController(GameConfig config, UserInterface ui, AchievementStore achievements) {
        this(config, ui, achievements, new CustomMapStore(config.customMapsDir()),
                new RandomMapGenerator(), LeaderboardStore.load(LeaderboardStore.DEFAULT_PATH));
    }

    public GameController(GameConfig config, UserInterface ui, AchievementStore achievements,
                          CustomMapStore customMapStore, RandomMapGenerator randomMapGenerator) {
        this(config, ui, achievements, customMapStore, randomMapGenerator, LeaderboardStore.inMemory());
    }

    public GameController(GameConfig config, UserInterface ui, AchievementStore achievements,
                          CustomMapStore customMapStore, RandomMapGenerator randomMapGenerator,
                          LeaderboardStore leaderboard) {
        this.config = config;
        this.achievements = achievements;
        this.customMapStore = Objects.requireNonNull(customMapStore, "customMapStore tidak boleh null");
        this.randomMapGenerator = Objects.requireNonNull(randomMapGenerator, "randomMapGenerator tidak boleh null");
        this.leaderboard = Objects.requireNonNull(leaderboard, "leaderboard tidak boleh null");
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
                case MAP_MAKER -> openMapMaker();
                case LEADERBOARD -> showLeaderboard();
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

    /** BX4 - Layar Leaderboard; tampil lagi setelah reset supaya pemain melihat hasilnya. */
    private void showLeaderboard() {
        while (view.showLeaderboard(leaderboard.topEntries())) {
            leaderboard.reset();
        }
    }

    /** B03 - Membuka editor Map Maker untuk membuat, mengedit, memvalidasi, dan menyimpan map. */
    private void openMapMaker() {
        MapMakerActions actions = new MapMakerActions() {
            @Override
            public GameMap loadDefaultMap() throws InvalidMapException {
                return GameMap.load(config.mapPath());
            }

            @Override
            public List<String> listCustomMaps() {
                return customMapStore.listNames();
            }

            @Override
            public GameMap loadCustomMap(String name) throws InvalidMapException {
                return customMapStore.load(name);
            }

            @Override
            public String saveCustomMap(String name, GameMap map) throws InvalidMapException, IOException {
                return customMapStore.save(name, map).name();
            }

            @Override
            public boolean deleteCustomMap(String name) throws InvalidMapException, IOException {
                return customMapStore.delete(name);
            }

            @Override
            public GameMap generateRandomMap() {
                return randomMapGenerator.generate();
            }

            @Override
            public Optional<String> validate(MapDraft draft) {
                return draft.validate();
            }
        };
        view.showMapMaker(actions);
    }

    /** BX6 - Layar Achievements; tampil lagi setelah reset supaya pemain melihat hasilnya. */
    private void showAchievements() {
        while (view.showAchievements(achievements.snapshot())) {
            achievements.reset();
            log.info("Progres achievement di-reset");
        }
    }

    /** Layar persiapan Start Game, berurutan. Esc di satu layar kembali ke layar sebelumnya. */
    private enum SetupStep { MODE, DIFFICULTY, PLAYER_ONE, PLAYER_TWO, MAP, READY }

    /**
     * F09.1.2, B04, BX2, BX3 &amp; B03 - Start Game: pilih mode (1 atau 2 pemain), pilih tingkat
     * kesulitan, pilih karakter, pilih sumber map (default, custom, random), inisialisasi (F00),
     * lalu mainkan. Escape kembali ke layar sebelumnya; Escape di Pilih Mode kembali ke menu utama.
     */
    private void startGame() {
        PlayerMode mode = null;
        Difficulty difficulty = null;
        PlayerCharacter character = null;
        PlayerCharacter secondCharacter = null;
        MapChoice choice = null;
        SetupStep step = SetupStep.MODE;
        while (step != SetupStep.READY) {
            switch (step) {
                case MODE -> {
                    // B04 - mode dulu karena jumlah pemain menentukan isi permainan
                    mode = view.showModeSelect();
                    if (mode == null) {
                        return;
                    }
                    step = SetupStep.DIFFICULTY;
                }
                case DIFFICULTY -> {
                    // BX2 - EASY, NORMAL, atau HARD
                    difficulty = view.showDifficultySelect();
                    step = difficulty == null ? SetupStep.MODE : SetupStep.PLAYER_ONE;
                }
                case PLAYER_ONE -> {
                    // BX3 - karakter Player 1, lalu Player 2 jika mode co-op (B04)
                    character = view.showCharacterSelect(mode, 1);
                    if (character == null) {
                        step = SetupStep.DIFFICULTY;
                    } else {
                        step = mode == PlayerMode.TWO_PLAYER ? SetupStep.PLAYER_TWO : SetupStep.MAP;
                    }
                }
                case PLAYER_TWO -> {
                    secondCharacter = view.showCharacterSelect(mode, 2);
                    step = secondCharacter == null ? SetupStep.PLAYER_ONE : SetupStep.MAP;
                }
                case MAP -> {
                    // B03 - sumber map (default, custom, atau random)
                    choice = view.showMapSelect(loadDefaultPreviewSafe(), customMapStore.listNames(),
                            this::loadCustomPreviewSafe);
                    if (choice instanceof MapChoice.Back) {
                        step = mode == PlayerMode.TWO_PLAYER ? SetupStep.PLAYER_TWO : SetupStep.PLAYER_ONE;
                    } else {
                        step = SetupStep.READY;
                    }
                }
                case READY -> {
                    // tidak terjadi: loop berhenti saat READY
                }
            }
        }
        if (mode != PlayerMode.TWO_PLAYER) {
            secondCharacter = null;
        }
        initializer.setCharacter(character);
        initializer.setPlayerCount(mode.playerCount());
        initializer.setDifficulty(difficulty);
        initializer.setSecondCharacter(secondCharacter);
        playingDefaultMap = choice instanceof MapChoice.Default;
        try {
            GameMap map = resolveMap(choice);
            initializer.initialize(context, map);
        } catch (InvalidMapException e) {
            // F00.3 poin 7: tampilkan pesan kesalahan, permainan tidak dimulai
            log.error("Map tidak valid", e);
            view.showError("Map tidak valid: " + e.getMessage());
            return;
        }
        playSession();
    }

    private GameMap resolveMap(MapChoice choice) throws InvalidMapException {
        if (choice instanceof MapChoice.Custom(String name)) {
            log.info("Memuat map custom '{}'", name);
            return customMapStore.load(name);
        }
        if (choice instanceof MapChoice.Random) {
            log.info("Menghasilkan map acak Green Garden");
            return randomMapGenerator.generate();
        }
        return GameMap.load(config.mapPath());
    }

    private GameMap loadDefaultPreviewSafe() {
        try {
            return GameMap.load(config.mapPath());
        } catch (InvalidMapException e) {
            return null;
        }
    }

    private GameMap loadCustomPreviewSafe(String name) {
        try {
            return customMapStore.load(name);
        } catch (InvalidMapException e) {
            return null;
        }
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

    /**
     * F09.4 &amp; BX4 - Permainan berakhir: beri bonus jika menang, tampilkan skor akhir, lalu
     * di mode 1 player minta nama untuk disimpan ke leaderboard dan tampilkan hasilnya.
     * Co-op, map custom/random, dan skor 0 tidak dicatat.
     */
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

        int activePlayerCount = context.read(() -> context.getPlayers().size());
        if (config.playerCount() != 1 || activePlayerCount != 1 || !playingDefaultMap || finalScore <= 0) {
            return;
        }
        String enteredName = view.showPlayerNameInput(currentPlayerName);
        if (enteredName == null || enteredName.isBlank()) {
            return;
        }
        String normalizedName = LeaderboardStore.normalizeName(enteredName);
        currentPlayerName = normalizedName;
        boolean win = result == GameState.WIN;
        Difficulty difficulty = context.read(context::getDifficulty);
        int rank = leaderboard.record(normalizedName, finalScore, win, difficulty);
        LeaderboardEntry currentRun = new LeaderboardEntry(normalizedName, finalScore, win, difficulty);
        view.showPostMatchLeaderboard(leaderboard.topEntries(), currentRun, rank);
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
