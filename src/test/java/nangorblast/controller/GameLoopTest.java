package nangorblast.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import java.nio.file.Path;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import nangorblast.model.enemy.Enemy;
import nangorblast.model.entity.Direction;
import nangorblast.model.entity.Position;
import nangorblast.model.game.GameContext;
import nangorblast.model.game.GameInitializer;
import nangorblast.model.game.GameState;
import nangorblast.model.map.GameMap;
import nangorblast.view.Command;
import nangorblast.view.GameView;
import nangorblast.view.InputSource;
import nangorblast.view.MenuOption;
import nangorblast.view.PauseOption;
import nangorblast.view.PlayerCommand;

class GameLoopTest {

    private static final int TICK_MS = 5;
    private static final int TICKS_PER_SECOND = 2;
    private static final long TIMEOUT_MS = 3000;

    private GameContext context;
    private FakeView view;
    private FakeInput input;
    private GameLoop loop;

    @BeforeEach
    void setUp() throws Exception {
        context = new GameContext();
        new GameInitializer(1000).initialize(context, GameMap.load(Path.of("config", "maps", "map_a.txt")));
        view = new FakeView();
        input = new FakeInput();
        loop = new GameLoop(context, view, input, TICK_MS, TICKS_PER_SECOND);
    }

    @Test
    void timerCountsDownAndPauseStopsEverything() throws Exception {
        CompletableFuture<GameState> result = CompletableFuture.supplyAsync(loop::run);
        await(() -> timer() <= 995);

        input.send(new PlayerCommand(1, Command.PAUSE));

        assertEquals(GameState.PAUSED, result.get(TIMEOUT_MS, TimeUnit.MILLISECONDS));
        assertFalse(input.running);
        assertTrue(view.renders.get() > 0);
        assertEquals(1, view.exits.get());

        int timerAtPause = timer();
        Thread.sleep(TICK_MS * 10L);
        assertEquals(timerAtPause, timer());
    }

    @Test
    void resumeContinuesFromLastState() throws Exception {
        CompletableFuture<GameState> first = CompletableFuture.supplyAsync(loop::run);
        await(() -> timer() <= 995);
        input.send(new PlayerCommand(1, Command.PAUSE));
        first.get(TIMEOUT_MS, TimeUnit.MILLISECONDS);
        int timerAtPause = timer();

        CompletableFuture<GameState> second = CompletableFuture.supplyAsync(loop::run);
        await(() -> timer() < timerAtPause);
        input.send(new PlayerCommand(1, Command.PAUSE));

        assertEquals(GameState.PAUSED, second.get(TIMEOUT_MS, TimeUnit.MILLISECONDS));
        assertTrue(timer() < timerAtPause && timer() > 900);
    }

    @Test
    void moveCommandReachesPlayer() throws Exception {
        CompletableFuture<GameState> result = CompletableFuture.supplyAsync(loop::run);
        await(() -> input.running);

        input.send(new PlayerCommand(1, Command.MOVE_UP));
        await(() -> context.read(() -> context.getPlayer().getDirection()) == Direction.UP);

        input.send(new PlayerCommand(1, Command.PAUSE));
        result.get(TIMEOUT_MS, TimeUnit.MILLISECONDS);
    }

    @Test
    void failingEnemyDoesNotStopLoop() throws Exception {
        FailingEnemy failing = new FailingEnemy(new Position(2, 1));
        context.write(() -> context.getEnemies().add(failing));

        CompletableFuture<GameState> result = CompletableFuture.supplyAsync(loop::run);
        await(() -> failing.ticks.get() >= 5);
        await(() -> timer() <= 995);

        input.send(new PlayerCommand(1, Command.PAUSE));
        assertEquals(GameState.PAUSED, result.get(TIMEOUT_MS, TimeUnit.MILLISECONDS));
    }

    @Test
    void endsWithLoseWhenTimerRunsOut() throws Exception {
        context.write(() -> context.setTimerSeconds(1));

        CompletableFuture<GameState> result = CompletableFuture.supplyAsync(loop::run);

        assertEquals(GameState.LOSE, result.get(TIMEOUT_MS, TimeUnit.MILLISECONDS));
        assertFalse(input.running);
    }

    @Test
    void endsWithWinWhenEnemiesClearedAndPlayerAtExit() throws Exception {
        context.write(() -> {
            context.getEnemies().forEach(enemy -> enemy.setActive(false));
            context.getPlayer().setPosition(context.getCurrentMap().getExitPosition());
        });

        CompletableFuture<GameState> result = CompletableFuture.supplyAsync(loop::run);

        assertEquals(GameState.WIN, result.get(TIMEOUT_MS, TimeUnit.MILLISECONDS));
    }

    private int timer() {
        return context.read(context::getTimerSeconds);
    }

    private static void await(BooleanSupplier condition) throws InterruptedException {
        long deadline = System.currentTimeMillis() + TIMEOUT_MS;
        while (!condition.getAsBoolean()) {
            if (System.currentTimeMillis() > deadline) {
                fail("Kondisi tidak terpenuhi dalam " + TIMEOUT_MS + " ms");
            }
            Thread.sleep(2);
        }
    }

    private static final class FailingEnemy extends Enemy {
        final AtomicInteger ticks = new AtomicInteger();

        FailingEnemy(Position spawn) {
            super(spawn, 1, 1.0, 100);
        }

        @Override
        public void tick(GameContext context) {
            ticks.incrementAndGet();
            throw new IllegalStateException("enemy rusak");
        }
    }

    private static final class FakeInput implements InputSource {
        volatile Consumer<PlayerCommand> sink;
        volatile boolean running;

        @Override
        public void start(Consumer<PlayerCommand> sink) {
            this.sink = sink;
            running = true;
        }

        @Override
        public void stop() {
            running = false;
        }

        void send(PlayerCommand command) {
            sink.accept(command);
        }
    }

    private static final class FakeView implements GameView {
        final AtomicInteger renders = new AtomicInteger();
        final AtomicInteger exits = new AtomicInteger();

        @Override
        public void render(GameContext context) {
            context.read(context::getTimerSeconds);
            renders.incrementAndGet();
        }

        @Override
        public void exitGameScreen() {
            exits.incrementAndGet();
        }

        @Override
        public MenuOption showMainMenu() {
            return MenuOption.EXIT;
        }

        @Override
        public void showHowToPlay() {
        }

        @Override
        public PauseOption showPauseMenu() {
            return PauseOption.MAIN_MENU;
        }

        @Override
        public void showGameOver(GameState result, int finalScore) {
        }

        @Override
        public void showMessage(String message) {
        }

        @Override
        public void showError(String message) {
        }
    }
}
