package nangorblast.model.enemy;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import nangorblast.model.enemy.behavior.BehaviorType;
import nangorblast.model.enemy.behavior.ChaseBehavior;
import nangorblast.model.enemy.behavior.MovementBehavior;
import nangorblast.model.enemy.behavior.PatrolBehavior;
import nangorblast.model.enemy.behavior.PatrolRoute;
import nangorblast.model.entity.Position;
import nangorblast.model.game.GameContext;
import nangorblast.model.map.GameMap;

/**
 * F05.2 - Normal Enemy (simbol 'E'). Memiliki 1 health dan bernilai 100 poin (F08).
 *
 * <p>Perilaku gerak dipasang sebagai {@link MovementBehavior} (Strategy pattern):
 * {@link PatrolBehavior} atau {@link ChaseBehavior}.
 *
 * <h2>Pembagian perilaku</h2>
 * Kelompok J memakai 2 Patrol dan 3 Chase (total 5, sesuai F05.2). Jika perilaku tidak
 * ditentukan lewat konstruktor, perilaku dipilih otomatis pada tick pertama: dua enemy yang
 * spawn-nya paling dekat dengan spawn player menjadi Patrol (supaya awal permainan tidak
 * terlalu berat), sisanya Chase. Karena hanya bergantung pada layout map, hasilnya selalu sama
 * setiap kali permainan dimulai atau di-restart.
 *
 * <p>Kecepatan: {@code speed} tile per detik (default 1 tile per detik).
 */
public class NormalEnemy extends Enemy {

    private static final Logger log = LoggerFactory.getLogger(NormalEnemy.class);

    public static final int MAX_HEALTH = 1;
    public static final int SCORE_VALUE = 100;
    public static final double DEFAULT_SPEED = 1.0;
    /** Jumlah Normal Enemy berperilaku Patrol; sisanya Chase. */
    public static final int PATROL_COUNT = 2;

    private final BehaviorType requestedType;
    private MovementBehavior behavior;
    private int moveCooldown;

    /** Perilaku dipilih otomatis berdasarkan layout map (lihat dokumentasi kelas). */
    public NormalEnemy(Position spawnPosition) {
        this(spawnPosition, null);
    }

    /** @param type perilaku yang dipaksa, atau null untuk dipilih otomatis */
    public NormalEnemy(Position spawnPosition, BehaviorType type) {
        super(spawnPosition, MAX_HEALTH, DEFAULT_SPEED, SCORE_VALUE);
        this.requestedType = type;
    }

    @Override
    protected void update(GameContext context) {
        ensureBehavior(context);
        if (moveCooldown > 0) {
            moveCooldown--;
            return;
        }
        Optional<Position> next = behavior.nextStep(this, context, EnemyNavigator.passable(context, this));
        next.ifPresent(pos -> tryStep(pos, context));
        moveCooldown = moveIntervalTicks() - 1;
    }

    /** Jumlah tick antar langkah sesuai kecepatan. */
    int moveIntervalTicks() {
        return ticks(1.0 / getSpeed());
    }

    private void ensureBehavior(GameContext context) {
        if (behavior != null) {
            return;
        }
        GameMap map = context.getCurrentMap();
        BehaviorType type = requestedType != null ? requestedType : chooseType(map);
        PatrolRoute route = PatrolRoute.fromSpawn(map, getSpawnPosition());
        behavior = type == BehaviorType.PATROL ? new PatrolBehavior(route) : new ChaseBehavior(route);
        log.info("NormalEnemy di {} memakai perilaku {} (jalur {} tile)",
                getSpawnPosition(), type, route.size());
    }

    /** Dua spawn terdekat dari spawn player menjadi PATROL, sisanya CHASE. */
    private BehaviorType chooseType(GameMap map) {
        if (map == null || map.getPlayerSpawn() == null) {
            return BehaviorType.CHASE;
        }
        Position playerSpawn = map.getPlayerSpawn();
        List<Position> ranked = map.getEnemySpawns().stream()
                .sorted(Comparator.comparingInt(playerSpawn::manhattanDistance))
                .toList();
        int rank = ranked.indexOf(getSpawnPosition());
        return rank >= 0 && rank < PATROL_COUNT ? BehaviorType.PATROL : BehaviorType.CHASE;
    }

    @Override
    public void reset() {
        super.reset();
        moveCooldown = 0;
        if (behavior != null) {
            behavior.reset();
        }
    }

    /** Perilaku yang dipakai, kosong sebelum tick pertama jika dipilih otomatis. */
    public Optional<BehaviorType> getBehaviorType() {
        if (behavior != null) {
            return Optional.of(behavior.getType());
        }
        return Optional.ofNullable(requestedType);
    }

    /** true jika enemy ini Chase Enemy yang sedang mengejar player. */
    public boolean isChasing() {
        return behavior instanceof ChaseBehavior chase && chase.getState() == ChaseBehavior.State.CHASE;
    }

    MovementBehavior getBehavior() {
        return behavior;
    }
}
