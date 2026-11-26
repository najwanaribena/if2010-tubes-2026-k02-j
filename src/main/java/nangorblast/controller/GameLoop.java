package nangorblast.controller;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executors;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import nangorblast.model.entity.Entity;
import nangorblast.model.entity.Tickable;
import nangorblast.model.event.GameEvent;
import nangorblast.model.game.GameContext;
import nangorblast.model.game.GameRules;
import nangorblast.model.game.GameState;
import nangorblast.view.Command;
import nangorblast.view.GameView;
import nangorblast.view.InputSource;
import nangorblast.view.PlayerCommand;

/**
 * F09.3 - Game Process.
 *
 * <p>Setiap bagian game process berjalan paralel di thread-nya sendiri:
 * <ul>
 *   <li>{@code input} - membaca tombol (dikelola {@link InputSource})</li>
 *   <li>{@code player-action} - memproses command dari pemain</li>
 *   <li>{@code enemy-loop} - memperbarui Normal Enemy dan Boss</li>
 *   <li>{@code bomb-map-loop} - memperbarui bomb dan explosion</li>
 *   <li>{@code timer} - menghitung tick dan mengurangi timer setiap detik</li>
 *   <li>{@code game-rules} - memeriksa kondisi WIN / LOSE (F09.4)</li>
 *   <li>{@code render} - menggambar kondisi permainan terbaru</li>
 * </ul>
 * Semua thread berbagi satu lock milik {@link GameContext}, sehingga tidak ada race condition
 * maupun deadlock.
 *
 * <p>{@link #run()} memblok thread pemanggil sampai permainan dijeda atau berakhir. Saat itu
 * seluruh thread dihentikan, sehingga selama pause tidak ada proses yang berjalan (F09.5).
 * Memanggil {@link #run()} lagi melanjutkan permainan dari kondisi terakhir.
 */
public class GameLoop {

    private static final Logger log = LoggerFactory.getLogger(GameLoop.class);
    private static final long STOP_TIMEOUT_MS = 1000;

    private final GameContext context;
    private final GameView view;
    private final InputSource input;
    private final CommandHandler commandHandler = new CommandHandler();
    private final int tickMillis;
    private final int ticksPerSecond;

    private final BlockingQueue<PlayerCommand> commands = new LinkedBlockingQueue<>();
    private final List<ScheduledExecutorService> executors = new ArrayList<>();
    private volatile CompletableFuture<GameState> outcome = new CompletableFuture<>();

    /**
     * @param tickMillis     jeda antar tick dalam milidetik
     * @param ticksPerSecond jumlah tick yang dihitung sebagai satu detik timer permainan
     */
    public GameLoop(GameContext context, GameView view, InputSource input, int tickMillis, int ticksPerSecond) {
        this.context = context;
        this.view = view;
        this.input = input;
        this.tickMillis = tickMillis;
        this.ticksPerSecond = ticksPerSecond;
    }

    /**
     * Menjalankan permainan sampai dijeda atau berakhir.
     *
     * @return {@link GameState#PAUSED}, {@link GameState#WIN}, atau {@link GameState#LOSE}
     */
    public GameState run() {
        commands.clear();
        outcome = new CompletableFuture<>();

        view.enterGameScreen();
        input.start(commands::offer);
        schedule("player-action", this::processCommands);
        schedule("enemy-loop", this::updateEnemies);
        schedule("bomb-map-loop", this::updateBombsAndMap);
        schedule("timer", this::updateTimer);
        schedule("game-rules", this::checkGameOver);
        schedule("render", () -> view.render(context));
        log.info("Game loop berjalan ({} ms per tick)", tickMillis);

        try {
            GameState result = outcome.join();
            log.info("Game loop berhenti: {}", result);
            return result;
        } finally {
            stopExecutors();
            input.stop();
            // gambar kondisi terakhir, karena thread render bisa berhenti sebelum perubahan terakhir
            view.render(context);
            view.exitGameScreen();
        }
    }

    /** Menghentikan {@link #run()} dengan hasil tertentu. Aman dipanggil dari thread mana pun. */
    void finish(GameState result) {
        outcome.complete(result);
    }

    // ---- task per thread ----

    private void processCommands() {
        List<PlayerCommand> batch = new ArrayList<>();
        commands.drainTo(batch);
        if (batch.isEmpty()) {
            return;
        }
        context.write(() -> {
            for (PlayerCommand command : batch) {
                if (command.command() == Command.PAUSE) {
                    finish(GameState.PAUSED);
                    return;
                }
                commandHandler.handle(command, context);
            }
        });
    }

    private void updateEnemies() {
        context.write(() -> tickAll(context.getEnemies()));
    }

    private void updateBombsAndMap() {
        context.write(() -> {
            tickAll(context.getBombs());
            tickAll(context.getExplosions());
            context.getBombs().removeIf(bomb -> !bomb.isActive());
            context.getExplosions().removeIf(explosion -> !explosion.isActive());
        });
    }

    private void updateTimer() {
        context.write(() -> {
            context.incrementTick();
            if (context.getTickCount() % ticksPerSecond == 0 && context.getTimerSeconds() > 0) {
                context.setTimerSeconds(context.getTimerSeconds() - 1);
                context.getEventBus().publish(new GameEvent.TimerTicked(context.getTimerSeconds()));
            }
        });
    }

    private void checkGameOver() {
        context.read(() -> GameRules.evaluate(context)).ifPresent(this::finish);
    }

    /**
     * Memanggil tick() pada setiap entitas aktif. Iterasi dilakukan pada salinan list supaya
     * entitas boleh menambah entitas baru (mis. bomb memicu explosion). Error pada satu
     * entitas tidak menghentikan entitas lain.
     */
    private <T extends Entity & Tickable> void tickAll(List<T> entities) {
        for (T entity : List.copyOf(entities)) {
            if (!entity.isActive()) {
                continue;
            }
            try {
                entity.tick(context);
            } catch (RuntimeException e) {
                log.error("Error saat tick {}", entity.getClass().getSimpleName(), e);
            }
        }
    }

    // ---- pengelolaan thread ----

    private void schedule(String threadName, Runnable task) {
        ScheduledExecutorService executor = Executors.newSingleThreadScheduledExecutor(runnable -> {
            Thread thread = new Thread(runnable, threadName);
            thread.setDaemon(true);
            return thread;
        });
        executor.scheduleAtFixedRate(() -> runSafely(threadName, task), 0, tickMillis, TimeUnit.MILLISECONDS);
        executors.add(executor);
    }

    /**
     * Exception yang lolos dari task akan membuat executor berhenti menjadwalkan task itu
     * tanpa pesan apa pun, jadi setiap exception ditangkap dan dicatat di log.
     */
    private void runSafely(String threadName, Runnable task) {
        if (outcome.isDone()) {
            return;
        }
        try {
            task.run();
        } catch (RuntimeException e) {
            log.error("Error di thread {}", threadName, e);
        }
    }

    private void stopExecutors() {
        executors.forEach(ScheduledExecutorService::shutdownNow);
        for (ScheduledExecutorService executor : executors) {
            try {
                if (!executor.awaitTermination(STOP_TIMEOUT_MS, TimeUnit.MILLISECONDS)) {
                    log.warn("Thread game loop tidak berhenti dalam {} ms", STOP_TIMEOUT_MS);
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
        executors.clear();
    }
}
