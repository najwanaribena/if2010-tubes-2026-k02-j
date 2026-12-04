package nangorblast.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedList;
import java.util.List;
import java.util.Properties;
import java.util.Queue;
import java.util.Random;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import nangorblast.model.achievement.AchievementStore;
import nangorblast.model.game.Difficulty;
import nangorblast.model.game.GameContext;
import nangorblast.model.game.GameState;
import nangorblast.model.map.CustomMapStore;
import nangorblast.model.map.RandomMapGenerator;
import nangorblast.model.player.PlayerCharacter;
import nangorblast.util.ConfigException;
import nangorblast.util.GameConfig;
import nangorblast.view.Command;
import nangorblast.view.GameView;
import nangorblast.view.InputSource;
import nangorblast.view.MenuOption;
import nangorblast.view.PauseOption;
import nangorblast.view.PlayerCommand;
import nangorblast.view.PlayerMode;
import nangorblast.view.UserInterface;

/** Pengujian alur B04 di {@link GameController}: layar pilih mode setelah Start Game. */
class GameControllerModeSelectTest {

    @Test
    void twoPlayerModeStartsGameWithTwoPlayers(@TempDir Path tempDir) throws ConfigException {
        AtomicInteger players = new AtomicInteger(-1);
        ScriptedView view = new ScriptedView(List.of(PlayerMode.TWO_PLAYER),
                context -> players.compareAndSet(-1, context.read(() -> context.getPlayers().size())));

        run(view, tempDir);

        assertEquals(2, players.get());
        assertEquals(List.of(1, 2), view.characterSelectFor);
    }

    @Test
    void onePlayerModeStartsGameWithOnePlayer(@TempDir Path tempDir) throws ConfigException {
        AtomicInteger players = new AtomicInteger(-1);
        ScriptedView view = new ScriptedView(List.of(PlayerMode.ONE_PLAYER),
                context -> players.compareAndSet(-1, context.read(() -> context.getPlayers().size())));

        run(view, tempDir);

        assertEquals(1, players.get());
        assertEquals(List.of(1), view.characterSelectFor);
    }

    @Test
    void escapeOnModeSelectReturnsToMainMenuWithoutPlaying(@TempDir Path tempDir) throws ConfigException {
        AtomicBoolean rendered = new AtomicBoolean();
        ScriptedView view = new ScriptedView(Collections.singletonList(null), context -> rendered.set(true));

        run(view, tempDir);

        assertFalse(rendered.get());
        assertEquals(2, view.mainMenuShown);
    }

    @Test
    void escapeOnDifficultyGoesBackToModeSelect(@TempDir Path tempDir) throws ConfigException {
        AtomicInteger players = new AtomicInteger(-1);
        ScriptedView view = new ScriptedView(List.of(PlayerMode.TWO_PLAYER, PlayerMode.ONE_PLAYER),
                context -> players.compareAndSet(-1, context.read(() -> context.getPlayers().size())));
        view.difficulties.add(null);

        run(view, tempDir);

        assertEquals(2, view.modeSelects);
        assertEquals(1, players.get());
    }

    @Test
    void escapeOnSecondCharacterGoesBackToFirstCharacter(@TempDir Path tempDir) throws ConfigException {
        AtomicInteger players = new AtomicInteger(-1);
        ScriptedView view = new ScriptedView(List.of(PlayerMode.TWO_PLAYER),
                context -> players.compareAndSet(-1, context.read(() -> context.getPlayers().size())));
        view.characters.addAll(Arrays.asList(PlayerCharacter.defaultCharacter(), null));

        run(view, tempDir);

        assertEquals(List.of(1, 2, 1, 2), view.characterSelectFor);
        assertEquals(1, view.modeSelects);
        assertEquals(2, players.get());
    }

    private static void run(ScriptedView view, Path tempDir) throws ConfigException {
        Properties props = new Properties();
        props.setProperty("map.file", "maps/map_a.txt");
        props.setProperty("tick.ms", "20");
        props.setProperty("timer.seconds", "300");
        GameConfig config = GameConfig.fromProperties(props, Path.of("config").toAbsolutePath());
        GameController controller = new GameController(
                config, new UserInterface(view, new ImmediatePauseInput()), AchievementStore.inMemory(),
                new CustomMapStore(tempDir.resolve("custom")), new RandomMapGenerator(new Random(7)));
        controller.run();
    }

    private static final class ImmediatePauseInput implements InputSource {
        @Override
        public void start(Consumer<PlayerCommand> sink) {
            sink.accept(new PlayerCommand(1, Command.PAUSE));
        }

        @Override
        public void stop() {
        }
    }

    /** Menu utama: Start Game sekali lalu Exit. Mode diambil dari antrean (null = ESC). */
    private static final class ScriptedView implements GameView {
        private final Queue<MenuOption> menuChoices = new ArrayDeque<>(List.of(MenuOption.START_GAME));
        private final Queue<PlayerMode> modes;
        private final Consumer<GameContext> onRender;
        int mainMenuShown;
        int modeSelects;
        final List<Integer> characterSelectFor = new ArrayList<>();
        /** Jawaban berikutnya untuk Pilih Kesulitan / Karakter; null = ESC, kosong = pilihan bawaan. */
        final Queue<Difficulty> difficulties = new LinkedList<>();
        final Queue<PlayerCharacter> characters = new LinkedList<>();

        ScriptedView(List<PlayerMode> modes, Consumer<GameContext> onRender) {
            this.modes = new LinkedList<>(modes);
            this.onRender = onRender;
        }

        @Override
        public MenuOption showMainMenu() {
            mainMenuShown++;
            return menuChoices.isEmpty() ? MenuOption.EXIT : menuChoices.poll();
        }

        @Override
        public PlayerMode showModeSelect() {
            modeSelects++;
            return modes.poll();
        }

        @Override
        public Difficulty showDifficultySelect() {
            return difficulties.isEmpty() ? Difficulty.defaultDifficulty() : difficulties.poll();
        }

        @Override
        public PlayerCharacter showCharacterSelect(PlayerMode mode, int playerId) {
            characterSelectFor.add(playerId);
            return characters.isEmpty() ? PlayerCharacter.defaultCharacter() : characters.poll();
        }

        @Override
        public void showHowToPlay() {
        }

        @Override
        public void render(GameContext context) {
            onRender.accept(context);
        }

        @Override
        public PauseOption showPauseMenu() {
            return PauseOption.MAIN_MENU;
        }

        @Override
        public void showGameOver(GameState result, int finalScore) {
        }

        @Override
        public void showError(String message) {
        }
    }
}
