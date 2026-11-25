package nangorblast.model.enemy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import nangorblast.model.bomb.Bomb;
import nangorblast.model.bomb.BombType;
import nangorblast.model.bomb.Explosion;
import nangorblast.model.enemy.behavior.BehaviorType;
import nangorblast.model.enemy.behavior.ChaseBehavior;
import nangorblast.model.enemy.behavior.PatrolRoute;
import nangorblast.model.entity.Position;
import nangorblast.model.game.GameContext;
import nangorblast.model.game.GameInitializer;
import nangorblast.model.game.ScoreManager;
import nangorblast.model.map.GameMap;
import nangorblast.model.player.Player;

/** Pengujian F05.2 Normal Enemy pada map Green Garden. */
class NormalEnemyTest {

    private static final Path MAP_A = Path.of("config", "maps", "map_a.txt");

    private GameContext context;
    private TestPlayer player;

    @BeforeEach
    void setUp() throws Exception {
        context = new GameContext();
        new GameInitializer(300).initialize(context, GameMap.load(MAP_A));
        player = new TestPlayer(new Position(1, 1));
        context.getPlayers().clear();
        context.getPlayers().add(player);
    }

    private NormalEnemy enemyAt(int x, int y) {
        return context.getEnemies().stream()
                .filter(e -> e instanceof NormalEnemy && e.getSpawnPosition().equals(new Position(x, y)))
                .map(NormalEnemy.class::cast)
                .findFirst()
                .orElseThrow();
    }

    private void tick(Enemy enemy, int times) {
        for (int i = 0; i < times; i++) {
            enemy.tick(context);
        }
    }

    @Test
    void mapAHasTwoPatrolAndThreeChaseEnemies() {
        context.getEnemies().forEach(e -> e.tick(context));

        Map<Position, BehaviorType> types = context.getEnemies().stream()
                .filter(e -> e instanceof NormalEnemy)
                .map(NormalEnemy.class::cast)
                .collect(Collectors.toMap(Enemy::getSpawnPosition, e -> e.getBehaviorType().orElseThrow()));

        assertEquals(5, types.size());
        assertEquals(2, types.values().stream().filter(t -> t == BehaviorType.PATROL).count());
        // dua spawn terdekat dari spawn player (1,1)
        assertEquals(BehaviorType.PATROL, types.get(new Position(2, 6)));
        assertEquals(BehaviorType.PATROL, types.get(new Position(1, 8)));
        assertEquals(BehaviorType.CHASE, types.get(new Position(9, 3)));
    }

    @Test
    void patrolRouteIsLongestStraightCorridor() throws Exception {
        GameMap map = GameMap.load(MAP_A);
        // baris 9 pada spesifikasi: E di kolom 2, lorong kolom 2..6
        PatrolRoute route = PatrolRoute.fromSpawn(map, new Position(1, 8));
        assertEquals(List.of(new Position(1, 8), new Position(2, 8), new Position(3, 8),
                new Position(4, 8), new Position(5, 8)), route.waypoints());
        // kolom 10 pada spesifikasi: lorong vertikal lebih panjang dari horizontal
        PatrolRoute vertical = PatrolRoute.fromSpawn(map, new Position(9, 3));
        assertTrue(vertical.waypoints().stream().allMatch(p -> p.x() == 9));
    }

    @Test
    void patrolEnemyWalksBackAndForthOnItsRoute() {
        NormalEnemy enemy = enemyAt(1, 8);
        enemy.tick(context);
        PatrolRoute route = ((nangorblast.model.enemy.behavior.PatrolBehavior) enemy.getBehavior()).getRoute();

        Set<Position> visited = new HashSet<>();
        for (int i = 0; i < 200; i++) {
            enemy.tick(context);
            assertTrue(route.contains(enemy.getPosition()), "keluar jalur di " + enemy.getPosition());
            visited.add(enemy.getPosition());
        }
        assertEquals(new HashSet<>(route.waypoints()), visited);
    }

    @Test
    void enemyMovesOneTilePerSecondByDefault() {
        NormalEnemy enemy = enemyAt(1, 8);
        enemy.tick(context);
        Position afterFirstStep = enemy.getPosition();
        tick(enemy, Enemy.DEFAULT_TICKS_PER_SECOND - 1);
        assertEquals(afterFirstStep, enemy.getPosition());
        enemy.tick(context);
        assertNotEquals(afterFirstStep, enemy.getPosition());
    }

    @Test
    void chaseEnemyChasesPlayerInRangeAndDamagesOnContact() {
        NormalEnemy enemy = enemyAt(9, 3);
        player.setPosition(new Position(9, 1)); // jarak 2 tile

        tick(enemy, 30);

        assertTrue(enemy.isChasing());
        assertEquals(new Position(9, 2), enemy.getPosition(), "enemy berhenti di sebelah player");
        assertTrue(player.hits >= 1);
    }

    @Test
    void chaseEnemyIgnoresPlayerOutsideDetectionRange() {
        NormalEnemy enemy = enemyAt(9, 3);
        player.setPosition(new Position(5, 1)); // jarak 6 tile
        tick(enemy, 5);
        assertFalse(enemy.isChasing());
    }

    @Test
    void chaseEnemyReturnsToRouteAfterLosingPlayer() {
        NormalEnemy enemy = enemyAt(9, 3);
        enemy.tick(context);
        PatrolRoute route = ((ChaseBehavior) enemy.getBehavior()).getRoute();

        enemy.setPosition(new Position(7, 4)); // di luar jalur, player jauh
        tick(enemy, 60);

        assertFalse(enemy.isChasing());
        assertTrue(route.contains(enemy.getPosition()));
    }

    @Test
    void playerOnSameTileTakesContactDamage() {
        NormalEnemy enemy = enemyAt(2, 6);
        player.setPosition(enemy.getPosition());
        enemy.tick(context);
        assertTrue(player.hits >= 1);
    }

    @Test
    void explosionDefeatsEnemyOnceAndAddsScore() {
        new ScoreManager(context);
        NormalEnemy enemy = enemyAt(2, 6);
        Explosion explosion = new Explosion(enemy.getPosition(), player, BombType.NORMAL, 1, 5);
        context.getExplosions().add(explosion);

        enemy.tick(context);
        enemy.tick(context);

        assertFalse(enemy.isActive());
        assertEquals(0, enemy.getHealth());
        assertEquals(NormalEnemy.SCORE_VALUE, context.getScore());
        assertFalse(enemy.hitByExplosion(explosion, context));
    }

    @Test
    void activeBombBlocksEnemyMovement() {
        NormalEnemy enemy = enemyAt(2, 6);
        Position bombTile = new Position(3, 6);
        Bomb bomb = new Bomb(bombTile, player, 1, 30) {
            @Override
            public BombType getType() {
                return BombType.NORMAL;
            }

            @Override
            public void tick(GameContext ctx) {
            }
        };
        context.getBombs().add(bomb);

        assertFalse(EnemyNavigator.passable(context, enemy).test(bombTile));
        for (int i = 0; i < 100; i++) {
            enemy.tick(context);
            assertNotEquals(bombTile, enemy.getPosition());
        }
    }

    @Test
    void plainPlayerTakesContactDamageWithoutCrashing() {
        context.getPlayers().clear();
        Player plain = new Player(1, new Position(9, 1));
        context.getPlayers().add(plain);

        NormalEnemy enemy = enemyAt(9, 3);
        tick(enemy, 30);

        assertEquals(Player.INITIAL_LIVES - 1, plain.getLives());
    }

    @Test
    void ticksPerSecondMustBePositive() {
        NormalEnemy enemy = new NormalEnemy(new Position(1, 1));
        assertThrows(IllegalArgumentException.class, () -> enemy.setTicksPerSecond(0));
        enemy.setTicksPerSecond(20);
        assertEquals(20, enemy.moveIntervalTicks());
    }

    @Test
    void resetRestoresSpawnAndHealth() {
        NormalEnemy enemy = enemyAt(1, 8);
        tick(enemy, 25);
        enemy.setActive(false);
        enemy.reset();
        assertTrue(enemy.isActive());
        assertEquals(enemy.getSpawnPosition(), enemy.getPosition());
        assertEquals(NormalEnemy.MAX_HEALTH, enemy.getHealth());
    }
}
