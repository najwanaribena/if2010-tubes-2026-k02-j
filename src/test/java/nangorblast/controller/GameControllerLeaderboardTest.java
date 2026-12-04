package nangorblast.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Properties;
import java.util.Queue;
import java.util.Random;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
import java.util.function.Function;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import nangorblast.model.achievement.AchievementStore;
import nangorblast.model.game.Difficulty;
import nangorblast.model.game.GameContext;
import nangorblast.model.game.GameState;
import nangorblast.model.leaderboard.LeaderboardEntry;
import nangorblast.model.leaderboard.LeaderboardStore;
import nangorblast.model.map.CustomMapStore;
import nangorblast.model.map.GameMap;
import nangorblast.model.map.RandomMapGenerator;
import nangorblast.util.ConfigException;
import nangorblast.util.GameConfig;
import nangorblast.view.Command;
import nangorblast.view.GameView;
import nangorblast.view.InputSource;
import nangorblast.view.MapChoice;
import nangorblast.view.MenuOption;
import nangorblast.view.PauseOption;
import nangorblast.view.PlayerCommand;
import nangorblast.view.UserInterface;

/** Pengujian alur BX4 (Leaderboard &amp; input nama pasca-match mode 1 player) di {@link GameController}. */
class GameControllerLeaderboardTest {

    @Test
    void asksNameAfterMatchInSinglePlayerRecordsScoreAndShowsInLeaderboard(@TempDir Path dir) throws ConfigException {
        GameConfig config = configWithPlayers(1, 1);
        LeaderboardStore leaderboard = LeaderboardStore.load(dir.resolve("leaderboard.txt"));
        AtomicReference<List<LeaderboardEntry>> viewedEntries = new AtomicReference<>();

        ScriptedView view = new ScriptedView(
                List.of(MenuOption.START_GAME, MenuOption.LEADERBOARD, MenuOption.EXIT),
                List.of("ARYA"),
                List.of(false),
                viewedEntries,
                ctx -> ctx.write(() -> {
                    ctx.setScore(500);
                    ctx.setTimerSeconds(0);
                }));

        GameController controller = new GameController(
                config, new UserInterface(view, new NoOpInput()),
                AchievementStore.inMemory(), new CustomMapStore(dir.resolve("custom")),
                new RandomMapGenerator(new Random(1)), leaderboard);
        controller.run();

        assertEquals(1, view.namePromptCount.get());
        assertEquals(List.of("render", "gameOver", "nameInput", "postMatchLeaderboard"), view.flowEvents);
        assertEquals(1, leaderboard.topEntries().size());
        assertEquals(new LeaderboardEntry("ARYA", 500, false), leaderboard.topEntries().get(0));
        assertEquals(leaderboard.topEntries(), viewedEntries.get());
        assertEquals(1, view.postMatchCount.get());
        assertEquals(new LeaderboardEntry("ARYA", 500, false), view.lastPostMatchEntry.get());
        assertEquals(1, view.lastPostMatchRank.get());
        assertEquals(leaderboard.topEntries(), view.lastPostMatchEntries.get());
    }

    @Test
    void showsPostMatchLeaderboardOnWinWithHighlightedRank(@TempDir Path dir) throws ConfigException {
        GameConfig config = configWithPlayers(1, 10);
        LeaderboardStore leaderboard = LeaderboardStore.inMemory();
        leaderboard.record("CHAMP", 50_000, true);

        ScriptedView view = new ScriptedView(
                List.of(MenuOption.START_GAME, MenuOption.EXIT),
                List.of("WINNER"),
                List.of(),
                new AtomicReference<>(),
                ctx -> ctx.write(() -> {
                    ctx.setScore(500);
                    ctx.getEnemies().forEach(enemy -> enemy.setActive(false));
                    ctx.getPlayers().get(0).setPosition(ctx.getCurrentMap().getExitPosition());
                }));

        GameController controller = new GameController(
                config, new UserInterface(view, new NoOpInput()),
                AchievementStore.inMemory(), new CustomMapStore(dir.resolve("custom")),
                new RandomMapGenerator(new Random(5)), leaderboard);
        controller.run();

        assertEquals(List.of("render", "gameOver", "nameInput", "postMatchLeaderboard"), view.flowEvents);
        assertEquals(1, view.postMatchCount.get());
        assertEquals(2, view.lastPostMatchRank.get());
        LeaderboardEntry run = view.lastPostMatchEntry.get();
        assertEquals("WINNER", run.playerName());
        assertTrue(run.win());
        assertTrue(run.score() >= 500);
        assertEquals(run, view.lastPostMatchEntries.get().get(1));
    }

    @Test
    void quittingMidRunDoesNotPromptNameOrRecordScore(@TempDir Path dir) throws ConfigException {
        GameConfig config = configWithPlayers(1, 300);
        LeaderboardStore leaderboard = LeaderboardStore.inMemory();

        ScriptedView view = new ScriptedView(
                List.of(MenuOption.START_GAME, MenuOption.EXIT),
                List.of("SHOULD_NOT_BE_ASKED"),
                List.of(),
                new AtomicReference<>(),
                ctx -> { });
        InputSource pauseImmediately = new InputSource() {
            @Override
            public void start(Consumer<PlayerCommand> sink) {
                sink.accept(new PlayerCommand(1, Command.PAUSE));
            }

            @Override
            public void stop() {
            }
        };

        GameController controller = new GameController(
                config, new UserInterface(view, pauseImmediately),
                AchievementStore.inMemory(), new CustomMapStore(dir.resolve("custom")),
                new RandomMapGenerator(new Random(6)), leaderboard);
        controller.run();

        assertEquals(0, view.namePromptCount.get());
        assertEquals(0, view.postMatchCount.get());
        assertTrue(leaderboard.topEntries().isEmpty());
    }

    @Test
    void skippingNameInputAfterMatchDoesNotRecordScore(@TempDir Path dir) throws ConfigException {
        GameConfig config = configWithPlayers(1, 1);
        LeaderboardStore leaderboard = LeaderboardStore.inMemory();

        ScriptedView view = new ScriptedView(
                List.of(MenuOption.START_GAME, MenuOption.EXIT),
                List.of(),
                List.of(),
                new AtomicReference<>(),
                ctx -> ctx.write(() -> {
                    ctx.setScore(700);
                    ctx.setTimerSeconds(0);
                }));
        view.returnNullOnNamePrompt = true;

        GameController controller = new GameController(
                config, new UserInterface(view, new NoOpInput()),
                AchievementStore.inMemory(), new CustomMapStore(dir.resolve("custom")),
                new RandomMapGenerator(new Random(3)), leaderboard);
        controller.run();

        assertTrue(view.rendered);
        assertEquals(1, view.namePromptCount.get());
        assertEquals(0, view.postMatchCount.get());
        assertTrue(leaderboard.topEntries().isEmpty());
    }

    @Test
    void skipsNamePromptAndRecordingInTwoPlayerMode(@TempDir Path dir) throws ConfigException {
        GameConfig config = configWithPlayers(2, 1);
        LeaderboardStore leaderboard = LeaderboardStore.inMemory();

        ScriptedView view = new ScriptedView(
                List.of(MenuOption.START_GAME, MenuOption.EXIT),
                List.of("SHOULD_NOT_BE_USED"),
                List.of(),
                new AtomicReference<>(),
                ctx -> ctx.write(() -> {
                    ctx.setScore(900);
                    ctx.setTimerSeconds(0);
                }));

        GameController controller = new GameController(
                config, new UserInterface(view, new NoOpInput()),
                AchievementStore.inMemory(), new CustomMapStore(dir.resolve("custom")),
                new RandomMapGenerator(new Random(2)), leaderboard);
        controller.run();

        assertEquals(0, view.namePromptCount.get());
        assertEquals(0, view.postMatchCount.get());
        assertTrue(leaderboard.topEntries().isEmpty());
    }

    @Test
    void recordsDifficultyOfTheRun(@TempDir Path dir) throws ConfigException {
        LeaderboardStore leaderboard = LeaderboardStore.inMemory();
        ScriptedView view = singleRunView("ARYA", 400);
        view.difficulty = Difficulty.HARD;

        runOnce(view, leaderboard, dir);

        assertEquals(Difficulty.HARD, leaderboard.topEntries().get(0).difficulty());
        assertEquals(Difficulty.HARD, view.lastPostMatchEntry.get().difficulty());
    }

    @Test
    void skipsNamePromptOnCustomOrRandomMap(@TempDir Path dir) throws ConfigException {
        LeaderboardStore leaderboard = LeaderboardStore.inMemory();
        ScriptedView view = singleRunView("ARYA", 900);
        view.mapChoice = new MapChoice.Random();

        runOnce(view, leaderboard, dir);

        assertTrue(view.rendered);
        assertEquals(0, view.namePromptCount.get());
        assertTrue(leaderboard.topEntries().isEmpty());
    }

    @Test
    void skipsNamePromptWhenScoreIsZero(@TempDir Path dir) throws ConfigException {
        LeaderboardStore leaderboard = LeaderboardStore.inMemory();
        ScriptedView view = singleRunView("ARYA", 0);

        runOnce(view, leaderboard, dir);

        assertTrue(view.rendered);
        assertEquals(0, view.namePromptCount.get());
        assertTrue(leaderboard.topEntries().isEmpty());
    }

    private static ScriptedView singleRunView(String name, int score) {
        return new ScriptedView(
                List.of(MenuOption.START_GAME, MenuOption.EXIT),
                List.of(name),
                List.of(),
                new AtomicReference<>(),
                ctx -> ctx.write(() -> {
                    ctx.setScore(score);
                    ctx.setTimerSeconds(0);
                }));
    }

    private static void runOnce(ScriptedView view, LeaderboardStore leaderboard, Path dir) throws ConfigException {
        new GameController(
                configWithPlayers(1, 1), new UserInterface(view, new NoOpInput()),
                AchievementStore.inMemory(), new CustomMapStore(dir.resolve("custom")),
                new RandomMapGenerator(new Random(6)), leaderboard).run();
    }

    @Test
    void resetsLeaderboardFromMainMenuScreen(@TempDir Path dir) throws ConfigException {
        GameConfig config = configWithPlayers(1, 300);
        LeaderboardStore leaderboard = LeaderboardStore.inMemory();
        leaderboard.record("ARYA", 1200, true);
        AtomicReference<List<LeaderboardEntry>> lastViewed = new AtomicReference<>();

        ScriptedView view = new ScriptedView(
                List.of(MenuOption.LEADERBOARD, MenuOption.EXIT),
                List.of(),
                List.of(true, false),
                lastViewed,
                ctx -> { });

        GameController controller = new GameController(
                config, new UserInterface(view, new NoOpInput()),
                AchievementStore.inMemory(), new CustomMapStore(dir.resolve("custom")),
                new RandomMapGenerator(new Random(4)), leaderboard);
        controller.run();

        assertTrue(leaderboard.topEntries().isEmpty());
        assertTrue(lastViewed.get().isEmpty());
    }

    private static GameConfig configWithPlayers(int playerCount, int timerSeconds) throws ConfigException {
        Properties props = new Properties();
        props.setProperty("map.file", "maps/map_a.txt");
        props.setProperty("tick.ms", "15");
        props.setProperty("timer.seconds", String.valueOf(timerSeconds));
        props.setProperty("player.count", String.valueOf(playerCount));
        return GameConfig.fromProperties(props, Path.of("config").toAbsolutePath());
    }

    private static final class NoOpInput implements InputSource {
        @Override
        public void start(Consumer<PlayerCommand> sink) {
        }

        @Override
        public void stop() {
        }
    }

    private static final class ScriptedView implements GameView {
        private final Queue<MenuOption> menuChoices;
        private final Queue<String> names;
        private final Queue<Boolean> leaderboardResets;
        private final AtomicReference<List<LeaderboardEntry>> lastLeaderboard;
        private final Consumer<GameContext> onFirstRender;
        final List<String> flowEvents = Collections.synchronizedList(new ArrayList<>());
        final AtomicInteger namePromptCount = new AtomicInteger();
        final AtomicInteger postMatchCount = new AtomicInteger();
        final AtomicReference<List<LeaderboardEntry>> lastPostMatchEntries = new AtomicReference<>();
        final AtomicReference<LeaderboardEntry> lastPostMatchEntry = new AtomicReference<>();
        final AtomicInteger lastPostMatchRank = new AtomicInteger(-99);
        boolean returnNullOnNamePrompt;
        boolean rendered;
        MapChoice mapChoice = new MapChoice.Default();
        Difficulty difficulty = Difficulty.NORMAL;

        ScriptedView(List<MenuOption> menuChoices, List<String> names, List<Boolean> leaderboardResets,
                     AtomicReference<List<LeaderboardEntry>> lastLeaderboard, Consumer<GameContext> onFirstRender) {
            this.menuChoices = new ArrayDeque<>(menuChoices);
            this.names = new ArrayDeque<>(names);
            this.leaderboardResets = new ArrayDeque<>(leaderboardResets);
            this.lastLeaderboard = lastLeaderboard;
            this.onFirstRender = onFirstRender;
        }

        @Override
        public MenuOption showMainMenu() {
            return menuChoices.isEmpty() ? MenuOption.EXIT : menuChoices.poll();
        }

        @Override
        public String showPlayerNameInput(String initialName) {
            flowEvents.add("nameInput");
            namePromptCount.incrementAndGet();
            if (returnNullOnNamePrompt) {
                return null;
            }
            return names.isEmpty() ? "PLAYER" : names.poll();
        }

        @Override
        public boolean showLeaderboard(List<LeaderboardEntry> entries) {
            lastLeaderboard.set(entries);
            return !leaderboardResets.isEmpty() && leaderboardResets.poll();
        }

        @Override
        public void showPostMatchLeaderboard(List<LeaderboardEntry> entries, LeaderboardEntry currentRun, int rank) {
            flowEvents.add("postMatchLeaderboard");
            postMatchCount.incrementAndGet();
            lastPostMatchEntries.set(entries);
            lastPostMatchEntry.set(currentRun);
            lastPostMatchRank.set(rank);
        }

        @Override
        public MapChoice showMapSelect(GameMap defaultMapPreview, List<String> customMaps,
                                       Function<String, GameMap> customMapPreview) {
            return mapChoice;
        }

        @Override
        public Difficulty showDifficultySelect() {
            return difficulty;
        }

        @Override
        public void showHowToPlay() {
        }

        @Override
        public void render(GameContext context) {
            if (!rendered) {
                rendered = true;
                flowEvents.add("render");
                onFirstRender.accept(context);
            }
        }

        @Override
        public PauseOption showPauseMenu() {
            return PauseOption.MAIN_MENU;
        }

        @Override
        public void showGameOver(GameState result, int finalScore) {
            flowEvents.add("gameOver");
        }

        @Override
        public void showError(String message) {
        }
    }
}
