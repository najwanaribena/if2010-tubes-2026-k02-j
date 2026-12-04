package nangorblast.model.game;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.locks.ReentrantReadWriteLock;
import java.util.function.Supplier;

import nangorblast.model.block.Block;
import nangorblast.model.bomb.Bomb;
import nangorblast.model.bomb.Explosion;
import nangorblast.model.enemy.Enemy;
import nangorblast.model.event.GameEventBus;
import nangorblast.model.map.GameMap;
import nangorblast.model.player.Player;
import nangorblast.model.powerup.PowerUp;

/**
 * F00.1 - Seluruh state permainan yang sedang berjalan.
 *
 * <h2>Aturan concurrency</h2>
 * Beberapa thread (input, enemy loop, bomb & map loop, render) mengakses objek ini.
 * Semua akses WAJIB lewat lock:
 * <ul>
 *   <li>mengubah state: {@link #write(Runnable)}</li>
 *   <li>membaca state (render, cek kondisi): {@link #read(Supplier)}</li>
 * </ul>
 * Hanya ada SATU lock untuk seluruh state, sehingga tidak mungkin terjadi deadlock
 * antar-lock. Jangan memanggil operasi blocking (I/O, sleep) sambil memegang lock.
 *
 * <p>{@code players} berupa List supaya siap untuk bonus B04 Local Multiplayer.
 * Untuk single player gunakan {@link #getPlayer()}.
 */
public class GameContext {

    private final ReentrantReadWriteLock lock = new ReentrantReadWriteLock();
    private final GameEventBus eventBus = new GameEventBus();

    private GameMap currentMap;
    /** BX2 - Diatur ulang oleh GameInitializer setiap inisialisasi dan restart. */
    private Difficulty difficulty = Difficulty.defaultDifficulty();
    private final List<Player> players = new ArrayList<>();
    private final List<Enemy> enemies = new ArrayList<>();
    private final List<Bomb> bombs = new ArrayList<>();
    private final List<Explosion> explosions = new ArrayList<>();
    private final List<Block> blocks = new ArrayList<>();
    private final List<PowerUp> powerUps = new ArrayList<>();

    private int score;
    private int timerSeconds;
    private long tickCount;
    private GameState gameState = GameState.MENU;

    // ---- locking helpers ----

    /** Menjalankan aksi yang MENGUBAH state di bawah write lock. */
    public void write(Runnable action) {
        writeAndGet(() -> {
            action.run();
            return null;
        });
    }

    /** Mengubah state di bawah write lock dan mengembalikan hasilnya. */
    public <T> T writeAndGet(Supplier<T> action) {
        lock.writeLock().lock();
        try {
            return action.get();
        } finally {
            lock.writeLock().unlock();
        }
    }

    /** Membaca state di bawah read lock dan mengembalikan hasilnya. */
    public <T> T read(Supplier<T> query) {
        lock.readLock().lock();
        try {
            return query.get();
        } finally {
            lock.readLock().unlock();
        }
    }

    // ---- getters / setters (panggil dari dalam write()/read()) ----

    public GameEventBus getEventBus() {
        return eventBus;
    }

    public GameMap getCurrentMap() {
        return currentMap;
    }

    public void setCurrentMap(GameMap currentMap) {
        this.currentMap = currentMap;
    }

    public List<Player> getPlayers() {
        return players;
    }

    /** Player pertama; shortcut untuk mode single player. */
    public Player getPlayer() {
        return players.isEmpty() ? null : players.get(0);
    }

    /** Player dengan {@code id} tertentu (1 atau 2). */
    public Optional<Player> findPlayer(int id) {
        return players.stream().filter(p -> p.getId() == id).findFirst();
    }

    public List<Enemy> getEnemies() {
        return enemies;
    }

    public List<Bomb> getBombs() {
        return bombs;
    }

    public List<Explosion> getExplosions() {
        return explosions;
    }

    public List<Block> getBlocks() {
        return blocks;
    }

    public List<PowerUp> getPowerUps() {
        return powerUps;
    }

    public int getScore() {
        return score;
    }

    public void setScore(int score) {
        this.score = score;
    }

    public int getTimerSeconds() {
        return timerSeconds;
    }

    public void setTimerSeconds(int timerSeconds) {
        this.timerSeconds = timerSeconds;
    }

    /** BX2 - Tingkat kesulitan permainan yang sedang berjalan. */
    public Difficulty getDifficulty() {
        return difficulty;
    }

    public void setDifficulty(Difficulty difficulty) {
        this.difficulty = difficulty == null ? Difficulty.defaultDifficulty() : difficulty;
    }

    public long getTickCount() {
        return tickCount;
    }

    public void incrementTick() {
        tickCount++;
    }

    public GameState getGameState() {
        return gameState;
    }

    public void setGameState(GameState gameState) {
        this.gameState = gameState;
    }

    /** Mengosongkan seluruh entitas dan mengembalikan nilai awal (dipakai F00 init/restart). */
    public void clear() {
        currentMap = null;
        players.clear();
        enemies.clear();
        bombs.clear();
        explosions.clear();
        blocks.clear();
        powerUps.clear();
        score = 0;
        timerSeconds = 0;
        tickCount = 0;
        gameState = GameState.MENU;
    }
}
