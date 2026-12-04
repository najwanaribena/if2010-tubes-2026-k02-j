package nangorblast.model.game;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Queue;
import java.util.Random;
import java.util.Set;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import nangorblast.model.enemy.BossEnemy;
import nangorblast.model.enemy.Enemy;
import nangorblast.model.enemy.NormalEnemy;
import nangorblast.model.entity.Direction;
import nangorblast.model.entity.Position;
import nangorblast.model.event.GameEvent;
import nangorblast.model.map.GameMap;
import nangorblast.model.player.PlayerCharacter;
import nangorblast.model.map.InvalidMapException;
import nangorblast.model.map.MapValidator;
import nangorblast.model.player.Player;

/**
 * F00 - Inisialisasi dan restart permainan.
 *
 * <p>Restart (F00.4) dilakukan dengan membuat ulang seluruh entitas dari map yang sama,
 * sehingga posisi, nyawa, kapasitas bomb, jangkauan ledakan, skor, dan timer pasti kembali
 * ke nilai awal tanpa ada state lama yang tertinggal.
 */
public class GameInitializer {

    private static final Logger log = LoggerFactory.getLogger(GameInitializer.class);

    /** Jumlah pemain maksimum (B04 Local Multiplayer). */
    public static final int MAX_PLAYERS = 2;

    private final EntityFactory factory;
    private final int initialTimerSeconds;

    /**
     * BX3 - Karakter pilihan pemain untuk Player 1. Disimpan di sini (bukan hanya di objek
     * Player) karena restart (F00.4) membuat ulang seluruh entitas; dengan begitu karakter
     * tetap sama setelah restart tanpa perlu memilih ulang.
     */
    private PlayerCharacter character = PlayerCharacter.defaultCharacter();

    /**
     * B04 - Jumlah pemain untuk permainan berikutnya. Nilainya dipertahankan saat restart,
     * jadi restart dari mode 2 pemain tetap 2 pemain.
     */
    private int playerCount = 1;

    /** BX2 - Tingkat kesulitan permainan berikutnya; dipertahankan saat restart. */
    private Difficulty difficulty = Difficulty.defaultDifficulty();

    /** B04 &amp; BX3 - Karakter Player 2 di mode co-op, dipilih setelah Player 1. */
    private PlayerCharacter secondCharacter = PlayerCharacter.defaultCharacter();

    public GameInitializer(int initialTimerSeconds) {
        this(new EntityFactory(), initialTimerSeconds);
    }

    public GameInitializer(int initialTimerSeconds, int ticksPerSecond) {
        this(new EntityFactory(new Random(), ticksPerSecond), initialTimerSeconds);
    }

    public GameInitializer(EntityFactory factory, int initialTimerSeconds) {
        this.factory = factory;
        this.initialTimerSeconds = initialTimerSeconds;
    }

    /**
     * B04 - Mengatur jumlah pemain (1 atau 2) untuk {@link #initialize} berikutnya.
     *
     * @throws IllegalArgumentException jika jumlah pemain bukan 1 atau 2
     */
    public void setPlayerCount(int playerCount) {
        if (playerCount < 1 || playerCount > MAX_PLAYERS) {
            throw new IllegalArgumentException("Jumlah pemain harus 1 atau 2, didapat: " + playerCount);
        }
        this.playerCount = playerCount;
    }

    public int getPlayerCount() {
        return playerCount;
    }

    /**
     * F00.2 &amp; F00.3 - Memvalidasi map, menyiapkan permainan baru dari {@code map},
     * lalu masuk ke state PLAYING. Jika map tidak valid, {@code context} tidak diubah sama sekali.
     *
     * @throws InvalidMapException jika map gagal validasi F00.3 atau berisi simbol yang tidak dikenal
     */
    public void initialize(GameContext context, GameMap map) throws InvalidMapException {
        MapValidator.validate(map);
        EntityFactory.Entities entities = factory.createAll(map);
        requireOneEnemyPerSpawn(map, entities);
        // BX3 - karakter pilihan Player 1; karakter Player 2 (B04) dipasang di addSecondPlayer
        entities.players().stream()
                .filter(player -> player.getId() == 1)
                .forEach(player -> player.setCharacter(character));
        if (playerCount == 2) {
            addSecondPlayer(map, entities.players(), secondCharacter);
        }

        context.write(() -> {
            context.clear();
            context.setCurrentMap(map);
            context.getPlayers().addAll(entities.players());
            context.getEnemies().addAll(entities.enemies());
            context.getBlocks().addAll(entities.blocks());
            context.getPowerUps().addAll(entities.powerUps());
            context.setScore(0);
            context.setDifficulty(difficulty);
            applyDifficulty(entities.enemies());
            context.setTimerSeconds(difficulty.scaleTimer(initialTimerSeconds));
            context.setGameState(GameState.PLAYING);
            context.getEventBus().publish(new GameEvent.GameStarted());
        });

        log.info("Permainan diinisialisasi: {} player, {} enemy, {} block, timer {}s, kesulitan {}",
                entities.players().size(), entities.enemies().size(),
                entities.blocks().size(), difficulty.scaleTimer(initialTimerSeconds), difficulty);
    }

    /** BX2 - Kecepatan enemy dan cooldown Boss mengikuti tingkat kesulitan. */
    private void applyDifficulty(List<Enemy> enemies) {
        for (Enemy enemy : enemies) {
            enemy.setSpeedMultiplier(difficulty.getEnemySpeedMultiplier());
            if (enemy instanceof BossEnemy boss) {
                boss.setCooldownSeconds(difficulty.getBossCooldownSeconds());
            }
        }
    }

    /** BX2 - Mengatur tingkat kesulitan untuk inisialisasi berikutnya (dan restart). */
    public void setDifficulty(Difficulty difficulty) {
        this.difficulty = difficulty == null ? Difficulty.defaultDifficulty() : difficulty;
    }

    public Difficulty getDifficulty() {
        return difficulty;
    }

    /** BX3 - Mengatur karakter yang dipakai pada inisialisasi berikutnya (dan restart). */
    public void setCharacter(PlayerCharacter character) {
        this.character = character == null ? PlayerCharacter.defaultCharacter() : character;
    }

    public PlayerCharacter getCharacter() {
        return character;
    }

    /** B04 &amp; BX3 - Mengatur karakter Player 2 untuk inisialisasi berikutnya (dan restart). */
    public void setSecondCharacter(PlayerCharacter character) {
        this.secondCharacter = character == null ? PlayerCharacter.defaultCharacter() : character;
    }

    public PlayerCharacter getSecondCharacter() {
        return secondCharacter;
    }
    
    /**
     * F00.3 poin 3 - Setiap titik spawn Normal Enemy harus menghasilkan tepat satu Normal Enemy
     * di posisi spawn tersebut.
     */
    private static void requireOneEnemyPerSpawn(GameMap map, EntityFactory.Entities entities)
            throws InvalidMapException {
        List<Position> spawned = entities.enemies().stream()
                .filter(enemy -> enemy instanceof NormalEnemy)
                .map(Enemy::getSpawnPosition)
                .toList();
        for (Position spawn : map.getEnemySpawns()) {
            long count = spawned.stream().filter(spawn::equals).count();
            if (count != 1) {
                throw new InvalidMapException("Titik spawn Normal Enemy pada kolom " + (spawn.x() + 1)
                        + ", baris " + (spawn.y() + 1) + " menghasilkan " + count + " Normal Enemy");
            }
        }
        if (spawned.size() != map.getEnemySpawns().size()) {
            throw new InvalidMapException("Jumlah Normal Enemy (" + spawned.size()
                    + ") tidak sama dengan jumlah titik spawn (" + map.getEnemySpawns().size() + ")");
        }
    }

    /**
     * B04 - Map hanya punya satu simbol 'P' (aturan F00.3), jadi Player 2 ditempatkan pada
     * lantai kosong terdekat dari spawn Player 1. Respawn Player 2 nanti kembali ke titik ini.
     */
    private static void addSecondPlayer(GameMap map, List<Player> players, PlayerCharacter character)
            throws InvalidMapException {
        Player first = players.get(0);
        Position spawn = findSecondSpawn(map, first.getSpawnPosition())
                .orElseThrow(() -> new InvalidMapException(
                        "Tidak ada lantai kosong di dekat spawn Player 1 untuk Player 2"));
        Player second = new Player(2, spawn);
        second.setTicksPerSecond(first.getTicksPerSecond());
        second.setCharacter(character);
        players.add(second);
    }

    /**
     * Mencari lantai kosong ('.') terdekat dari {@code from} dengan BFS, hanya lewat tile
     * yang bisa dilalui sejak awal permainan. Dengan begitu Player 2 pasti terhubung dengan
     * Player 1 dan tidak terkurung oleh block.
     */
    static Optional<Position> findSecondSpawn(GameMap map, Position from) {
        Queue<Position> queue = new ArrayDeque<>();
        Set<Position> visited = new HashSet<>();
        queue.add(from);
        visited.add(from);
        while (!queue.isEmpty()) {
            Position current = queue.remove();
            if (!current.equals(from) && map.getInitialSymbol(current) == GameMap.FLOOR) {
                return Optional.of(current);
            }
            for (Direction dir : Direction.values()) {
                Position next = current.move(dir);
                if (map.isPassableInitial(next) && visited.add(next)) {
                    queue.add(next);
                }
            }
        }
        return Optional.empty();
    }

    /**
     * F00.4 - Mengembalikan seluruh entitas, skor, dan timer ke kondisi awal map yang sedang dimainkan.
     *
     * @throws IllegalStateException jika belum ada permainan yang diinisialisasi
     */
    public void restart(GameContext context) {
        GameMap map = context.read(context::getCurrentMap);
        if (map == null) {
            throw new IllegalStateException("Restart dipanggil sebelum permainan diinisialisasi");
        }
        try {
            initialize(context, map);
        } catch (InvalidMapException e) {
            // map yang sama sudah lolos saat inisialisasi pertama, jadi ini tidak seharusnya terjadi
            throw new IllegalStateException("Map gagal dimuat ulang saat restart", e);
        }
        log.info("Permainan di-restart");
    }
}
