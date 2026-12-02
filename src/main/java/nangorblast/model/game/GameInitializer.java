package nangorblast.model.game;

import java.util.List;
import java.util.Random;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import nangorblast.model.enemy.Enemy;
import nangorblast.model.enemy.NormalEnemy;
import nangorblast.model.entity.Position;
import nangorblast.model.event.GameEvent;
import nangorblast.model.map.GameMap;
import nangorblast.model.player.PlayerCharacter;
import nangorblast.model.map.InvalidMapException;
import nangorblast.model.map.MapValidator;

/**
 * F00 - Inisialisasi dan restart permainan.
 *
 * <p>Restart (F00.4) dilakukan dengan membuat ulang seluruh entitas dari map yang sama,
 * sehingga posisi, nyawa, kapasitas bomb, jangkauan ledakan, skor, dan timer pasti kembali
 * ke nilai awal tanpa ada state lama yang tertinggal.
 */
public class GameInitializer {

    private static final Logger log = LoggerFactory.getLogger(GameInitializer.class);

    private final EntityFactory factory;
    private final int initialTimerSeconds;

    /**
     * BX3 - Karakter pilihan pemain untuk Player 1. Disimpan di sini (bukan hanya di objek
     * Player) karena restart (F00.4) membuat ulang seluruh entitas; dengan begitu karakter
     * tetap sama setelah restart tanpa perlu memilih ulang.
     */
    private PlayerCharacter character = PlayerCharacter.defaultCharacter();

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
     * F00.2 &amp; F00.3 - Memvalidasi map, menyiapkan permainan baru dari {@code map},
     * lalu masuk ke state PLAYING. Jika map tidak valid, {@code context} tidak diubah sama sekali.
     *
     * @throws InvalidMapException jika map gagal validasi F00.3 atau berisi simbol yang tidak dikenal
     */
    public void initialize(GameContext context, GameMap map) throws InvalidMapException {
        MapValidator.validate(map);
        EntityFactory.Entities entities = factory.createAll(map);
        requireOneEnemyPerSpawn(map, entities);
        // BX3 - karakter pilihan hanya untuk Player 1; Player 2 (B04) memakai karakter standar.
        entities.players().stream()
                .filter(player -> player.getId() == 1)
                .forEach(player -> player.setCharacter(character));

        context.write(() -> {
            context.clear();
            context.setCurrentMap(map);
            context.getPlayers().addAll(entities.players());
            context.getEnemies().addAll(entities.enemies());
            context.getBlocks().addAll(entities.blocks());
            context.getPowerUps().addAll(entities.powerUps());
            context.setScore(0);
            context.setTimerSeconds(initialTimerSeconds);
            context.setGameState(GameState.PLAYING);
            context.getEventBus().publish(new GameEvent.GameStarted());
        });

        log.info("Permainan diinisialisasi: {} player, {} enemy, {} block, timer {}s",
                entities.players().size(), entities.enemies().size(),
                entities.blocks().size(), initialTimerSeconds);
    }

    /** BX3 - Mengatur karakter yang dipakai pada inisialisasi berikutnya (dan restart). */
    public void setCharacter(PlayerCharacter character) {
        this.character = character == null ? PlayerCharacter.defaultCharacter() : character;
    }

    public PlayerCharacter getCharacter() {
        return character;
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
