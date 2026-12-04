package nangorblast.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.List;
import java.util.Properties;
import java.util.Queue;
import java.util.Random;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
import java.util.function.Function;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import nangorblast.model.achievement.AchievementStore;
import nangorblast.model.game.GameContext;
import nangorblast.model.game.GameState;
import nangorblast.model.map.CustomMapStore;
import nangorblast.model.map.GameMap;
import nangorblast.model.map.InvalidMapException;
import nangorblast.model.map.MapDraft;
import nangorblast.model.map.RandomMapGenerator;
import nangorblast.model.player.PlayerCharacter;
import nangorblast.util.ConfigException;
import nangorblast.util.GameConfig;
import nangorblast.view.Command;
import nangorblast.view.GameView;
import nangorblast.view.InputSource;
import nangorblast.view.MapChoice;
import nangorblast.view.MapMakerActions;
import nangorblast.view.MenuOption;
import nangorblast.view.PauseOption;
import nangorblast.view.PlayerCommand;
import nangorblast.view.PlayerMode;
import nangorblast.view.UserInterface;

/** Pengujian alur B03 di {@link GameController}: Map Maker dan pilihan Default/Custom/Random map. */
class GameControllerMapSelectionTest {

    @Test
    void createsCustomMapViaMapMakerAndPlaysIt(@TempDir Path tempDir) throws ConfigException {
        GameConfig config = testConfig();
        CustomMapStore store = new CustomMapStore(tempDir.resolve("custom"));
        AtomicReference<GameMap> playedMap = new AtomicReference<>();

        ScriptedView view = new ScriptedView(
                List.of(MenuOption.MAP_MAKER, MenuOption.START_GAME, MenuOption.EXIT),
                List.of(new MapChoice.Custom("MY_ARENA")),
                actions -> {
                    try {
                        MapDraft draft = MapDraft.from(actions.loadDefaultMap());
                        draft.place(2, 1, GameMap.SPEED_UP);
                        actions.saveCustomMap("MY_ARENA", draft.buildValidated());
                    } catch (InvalidMapException | IOException e) {
                        throw new AssertionError(e);
                    }
                },
                context -> playedMap.compareAndSet(null, context.read(context::getCurrentMap)));

        GameController controller = new GameController(
                config, new UserInterface(view, new ImmediatePauseInput()),
                AchievementStore.inMemory(), store, new RandomMapGenerator(new Random(42)));
        controller.run();

        assertNull(view.lastError);
        assertEquals(List.of("MY_ARENA"), store.listNames());
        assertEquals(GameMap.SPEED_UP, playedMap.get().getInitialSymbol(2, 1));
    }

    @Test
    void backFromMapSelectReturnsToCharacterSelectThenPlaysRandomMap(@TempDir Path tempDir) throws ConfigException {
        GameConfig config = testConfig();
        CustomMapStore store = new CustomMapStore(tempDir.resolve("custom"));
        AtomicReference<GameMap> playedMap = new AtomicReference<>();

        ScriptedView view = new ScriptedView(
                List.of(MenuOption.START_GAME, MenuOption.EXIT),
                List.of(new MapChoice.Back(), new MapChoice.Random()),
                actions -> { },
                context -> playedMap.compareAndSet(null, context.read(context::getCurrentMap)));

        GameController controller = new GameController(
                config, new UserInterface(view, new ImmediatePauseInput()),
                AchievementStore.inMemory(), store, new RandomMapGenerator(new Random(7)));
        controller.run();

        assertNull(view.lastError);
        // KEMBALI di Pilih Map membuka Pilih Karakter lagi, bukan menu utama
        assertEquals(2, view.characterSelects);
        assertTrue(playedMap.get() != null);
        assertEquals(1, playedMap.get().countSymbols(GameMap.PLAYER));
        assertEquals(5, playedMap.get().countSymbols(GameMap.NORMAL_ENEMY));
    }

    private static GameConfig testConfig() throws ConfigException {
        Properties props = new Properties();
        props.setProperty("map.file", "maps/map_a.txt");
        props.setProperty("tick.ms", "20");
        props.setProperty("timer.seconds", "300");
        return GameConfig.fromProperties(props, Path.of("config").toAbsolutePath());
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

    private static final class ScriptedView implements GameView {
        private final Queue<MenuOption> menuChoices;
        private final Queue<MapChoice> mapChoices;
        private final Consumer<MapMakerActions> mapMakerScript;
        private final Consumer<GameContext> onRender;
        String lastError;
        int characterSelects;

        ScriptedView(List<MenuOption> menuChoices, List<MapChoice> mapChoices,
                     Consumer<MapMakerActions> mapMakerScript, Consumer<GameContext> onRender) {
            this.menuChoices = new ArrayDeque<>(menuChoices);
            this.mapChoices = new ArrayDeque<>(mapChoices);
            this.mapMakerScript = mapMakerScript;
            this.onRender = onRender;
        }

        @Override
        public MenuOption showMainMenu() {
            return menuChoices.isEmpty() ? MenuOption.EXIT : menuChoices.poll();
        }

        @Override
        public MapChoice showMapSelect(GameMap defaultMapPreview, List<String> customMaps,
                                       Function<String, GameMap> customMapPreview) {
            return mapChoices.isEmpty() ? new MapChoice.Back() : mapChoices.poll();
        }

        @Override
        public PlayerCharacter showCharacterSelect(PlayerMode mode, int playerId) {
            characterSelects++;
            return PlayerCharacter.defaultCharacter();
        }

        @Override
        public void showMapMaker(MapMakerActions actions) {
            mapMakerScript.accept(actions);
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
            lastError = message;
        }
    }
}
