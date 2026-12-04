package nangorblast.view;

import java.util.ArrayList;
import java.util.List;

import nangorblast.model.block.Block;
import nangorblast.model.block.DestructibleBlock;
import nangorblast.model.block.ReinforcedBlock;
import nangorblast.model.bomb.Bomb;
import nangorblast.model.bomb.BombType;
import nangorblast.model.bomb.Explosion;
import nangorblast.model.enemy.BossEnemy;
import nangorblast.model.enemy.attack.AttackPattern;
import nangorblast.model.enemy.attack.draco.Bite;
import nangorblast.model.enemy.attack.draco.Swoop;
import nangorblast.model.enemy.attack.draco.WingGust;
import nangorblast.model.enemy.Enemy;
import nangorblast.model.entity.Direction;
import nangorblast.model.entity.Entity;
import nangorblast.model.entity.Position;
import nangorblast.model.game.GameContext;
import nangorblast.model.game.GameRules;
import nangorblast.model.map.GameMap;
import nangorblast.model.player.Player;
import nangorblast.model.player.PlayerCharacter;
import nangorblast.model.powerup.PowerUp;

/**
 * F09.3 Print Map - salinan immutable dari kondisi permainan untuk satu frame.
 *
 * <p>Snapshot diambil di bawah read lock ({@link #capture} wajib dipanggil di dalam
 * {@code context.read(...)}), lalu digambar oleh View tanpa memegang lock. Dengan begitu
 * thread UI tidak pernah menunggu lock milik game loop.
 *
 * <p>Setiap tile terdiri atas empat layer yang digambar berurutan: terrain, item, effect, actor.
 */
public final class BoardSnapshot {

    public enum Terrain { FLOOR, EXIT, INDESTRUCTIBLE, DESTRUCTIBLE, REINFORCED }

    public enum Item {
        NONE, BOMB_NORMAL, BOMB_PUMPED, BOMB_REMOTE, BOMB_UP, FIRE_UP, SPEED_UP, REMOTE_DETONATOR, HEART,
        /** BX1 - Power-Up tambahan. */
        SHIELD, PIERCE_BOMB, DOUBLE_BOMB, DIAGONAL_BLAST
    }

    public enum Effect {
        NONE, EXPLOSION, WARNING,
        /** F05.3.2 - Area serangan Draco yang sedang aktif, satu efek per jenis serangan. */
        BOSS_FIRE, BOSS_BITE, BOSS_WIND, BOSS_SWOOP
    }

    public enum Actor { NONE, PLAYER_1, PLAYER_2, ENEMY, BOSS }

    public record PlayerStatus(int id, Position position, Direction facing, int lives, BombType selectedBomb,
                               boolean remoteUnlocked, int activeBombs, int bombCapacity, int blastRange,
                               double speed, boolean invulnerable, boolean alive, PlayerCharacter character,
                               boolean shielded, int speedLevel, int pierceLevel, boolean doubleBomb,
                               boolean diagonalBlast) {
    }

    public record BossStatus(String name, Position position, int health, int maxHealth, boolean active) {
    }

    private final Terrain[][] terrain = new Terrain[GameMap.HEIGHT][GameMap.WIDTH];
    private final Item[][] items = new Item[GameMap.HEIGHT][GameMap.WIDTH];
    private final Effect[][] effects = new Effect[GameMap.HEIGHT][GameMap.WIDTH];
    private final Actor[][] actors = new Actor[GameMap.HEIGHT][GameMap.WIDTH];
    private final List<PlayerStatus> players = new ArrayList<>();
    private final List<BossStatus> bosses = new ArrayList<>();
    private int normalEnemiesLeft;
    private boolean exitOpen;
    private int score;
    private int timerSeconds;

    private BoardSnapshot() {
        for (int y = 0; y < GameMap.HEIGHT; y++) {
            for (int x = 0; x < GameMap.WIDTH; x++) {
                terrain[y][x] = Terrain.FLOOR;
                items[y][x] = Item.NONE;
                effects[y][x] = Effect.NONE;
                actors[y][x] = Actor.NONE;
            }
        }
    }

    /** Menyalin kondisi permainan. Pemanggil wajib memegang read lock {@code context}. */
    public static BoardSnapshot capture(GameContext context) {
        BoardSnapshot s = new BoardSnapshot();

        GameMap map = context.getCurrentMap();
        if (map != null && map.getExitPosition() != null) {
            s.set(s.terrain, map.getExitPosition(), Terrain.EXIT);
        }
        for (Block block : active(context.getBlocks())) {
            s.set(s.terrain, block.getPosition(), terrainOf(block));
        }
        for (PowerUp powerUp : active(context.getPowerUps())) {
            s.set(s.items, powerUp.getPosition(), itemOf(powerUp));
        }
        for (Bomb bomb : active(context.getBombs())) {
            s.set(s.items, bomb.getPosition(), itemOf(bomb.getType()));
        }
        for (Explosion explosion : active(context.getExplosions())) {
            explosion.getAffectedTiles().forEach(tile -> s.set(s.effects, tile, Effect.EXPLOSION));
        }

        for (Enemy enemy : context.getEnemies()) {
            if (enemy instanceof BossEnemy boss) {
                s.bosses.add(new BossStatus(boss.getClass().getSimpleName(), boss.getPosition(),
                        boss.getHealth(), boss.getMaxHealth(), boss.isActive()));
                if (boss.isActive()) {
                    boss.getWarningTiles().forEach(tile -> s.set(s.effects, tile, Effect.WARNING));
                    Effect attack = attackEffectOf(boss.getCurrentAttack());
                    boss.getActiveAttackTiles().forEach(tile -> s.set(s.effects, tile, attack));
                }
            } else if (enemy.isActive()) {
                s.normalEnemiesLeft++;
            }
            if (enemy.isActive()) {
                s.set(s.actors, enemy.getPosition(), enemy.isBoss() ? Actor.BOSS : Actor.ENEMY);
            }
        }
        s.exitOpen = GameRules.isExitOpen(context);

        for (Player player : context.getPlayers()) {
            boolean alive = player.isActive() && player.isAlive();
            s.players.add(new PlayerStatus(player.getId(), player.getPosition(), player.getDirection(),
                    player.getLives(), player.getSelectedBombType(), player.isRemoteUnlocked(),
                    player.getActiveBombs(), player.getBombCapacity(), player.getBlastRange(),
                    player.getSpeed(), player.isInvulnerable(), alive, player.getCharacter(),
                    player.hasShield(), speedLevelOf(player), player.getPierceLevel(),
                    player.hasDoubleBomb(), player.hasDiagonalBlast()));
            if (alive) {
                s.set(s.actors, player.getPosition(), player.getId() == 2 ? Actor.PLAYER_2 : Actor.PLAYER_1);
            }
        }

        s.score = context.getScore();
        s.timerSeconds = context.getTimerSeconds();
        return s;
    }

    public Terrain terrainAt(int x, int y) {
        return terrain[y][x];
    }

    public Item itemAt(int x, int y) {
        return items[y][x];
    }

    /** Efek visual untuk serangan Draco yang sedang aktif; pola lain memakai efek api. */
    private static Effect attackEffectOf(AttackPattern attack) {
        if (attack instanceof Bite) {
            return Effect.BOSS_BITE;
        }
        if (attack instanceof WingGust) {
            return Effect.BOSS_WIND;
        }
        if (attack instanceof Swoop) {
            return Effect.BOSS_SWOOP;
        }
        return Effect.BOSS_FIRE;
    }

    public Effect effectAt(int x, int y) {
        return effects[y][x];
    }

    public Actor actorAt(int x, int y) {
        return actors[y][x];
    }

    public List<PlayerStatus> players() {
        return List.copyOf(players);
    }

    public List<BossStatus> bosses() {
        return List.copyOf(bosses);
    }

    /** Jumlah Normal Enemy yang masih aktif. */
    public int normalEnemiesLeft() {
        return normalEnemiesLeft;
    }

    /** Pintu keluar bisa dipakai menang setelah semua enemy dan boss dikalahkan (F09.4). */
    public boolean exitOpen() {
        return exitOpen;
    }

    public int score() {
        return score;
    }

    public int timerSeconds() {
        return timerSeconds;
    }

    private <T> void set(T[][] layer, Position pos, T value) {
        if (pos != null && pos.x() >= 0 && pos.x() < GameMap.WIDTH && pos.y() >= 0 && pos.y() < GameMap.HEIGHT) {
            layer[pos.y()][pos.x()] = value;
        }
    }

    /** Jumlah Speed Up yang sudah diambil (0-2); tiap Speed Up menambah 50% kecepatan awal (F06.2). */
    private static int speedLevelOf(Player player) {
        double base = player.getCharacter().getBaseSpeed();
        return (int) Math.round((player.getSpeed() / base - 1.0) / 0.5);
    }

    private static Terrain terrainOf(Block block) {
        if (block instanceof ReinforcedBlock) {
            return Terrain.REINFORCED;
        }
        if (block instanceof DestructibleBlock) {
            return Terrain.DESTRUCTIBLE;
        }
        return Terrain.INDESTRUCTIBLE;
    }

    private static Item itemOf(BombType type) {
        return switch (type) {
            case NORMAL -> Item.BOMB_NORMAL;
            case PUMPED -> Item.BOMB_PUMPED;
            case REMOTE -> Item.BOMB_REMOTE;
        };
    }

    private static Item itemOf(PowerUp powerUp) {
        return switch (powerUp.getType()) {
            case BOMB_UP -> Item.BOMB_UP;
            case FIRE_UP -> Item.FIRE_UP;
            case SPEED_UP -> Item.SPEED_UP;
            case REMOTE_DETONATOR -> Item.REMOTE_DETONATOR;
            case HEART -> Item.HEART;
            case SHIELD -> Item.SHIELD;
            case PIERCE_BOMB -> Item.PIERCE_BOMB;
            case DOUBLE_BOMB -> Item.DOUBLE_BOMB;
            case DIAGONAL_BLAST -> Item.DIAGONAL_BLAST;
        };
    }

    private static <T extends Entity> List<T> active(List<T> entities) {
        return entities.stream().filter(Entity::isActive).toList();
    }
}
