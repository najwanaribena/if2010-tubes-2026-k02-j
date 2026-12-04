package nangorblast.view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import nangorblast.model.bomb.Bomb;
import nangorblast.model.bomb.BombType;
import nangorblast.model.bomb.Explosion;
import nangorblast.model.enemy.BossEnemy;
import nangorblast.model.enemy.attack.AttackPattern;
import nangorblast.model.enemy.attack.draco.Bite;
import nangorblast.model.enemy.attack.draco.FireBreath;
import nangorblast.model.enemy.attack.draco.Swoop;
import nangorblast.model.enemy.attack.draco.WingGust;
import nangorblast.model.entity.Position;
import nangorblast.model.game.GameContext;
import nangorblast.model.game.GameInitializer;
import nangorblast.model.map.GameMap;
import nangorblast.model.player.Player;
import nangorblast.model.powerup.PowerUp;
import nangorblast.model.powerup.PowerUpType;
import nangorblast.view.BoardSnapshot.Actor;
import nangorblast.view.BoardSnapshot.Effect;
import nangorblast.view.BoardSnapshot.Item;
import nangorblast.view.BoardSnapshot.PlayerStatus;
import nangorblast.view.BoardSnapshot.Terrain;

class BoardSnapshotTest {

    private static final Path MAP_A = Path.of("config", "maps", "map_a.txt");

    private GameContext context;

    @BeforeEach
    void setUp() throws Exception {
        context = new GameContext();
        new GameInitializer(300).initialize(context, GameMap.load(MAP_A));
    }

    @Test
    void initialSnapshotMatchesMapFile() throws IOException {
        List<String> rows = Files.readAllLines(MAP_A).stream().filter(line -> !line.isBlank()).toList();
        BoardSnapshot s = capture();

        for (int y = 0; y < GameMap.HEIGHT; y++) {
            for (int x = 0; x < GameMap.WIDTH; x++) {
                assertEquals(rows.get(y).charAt(x), symbolOf(s, x, y), "tile (" + x + ", " + y + ")");
            }
        }
    }

    @Test
    void destroyedBlockBecomesFloor() {
        context.getBlocks().stream()
                .filter(b -> b.getPosition().equals(new Position(4, 1)))
                .findFirst().orElseThrow()
                .setActive(false);

        assertEquals(Terrain.FLOOR, capture().terrainAt(4, 1));
    }

    @Test
    void capturesBombsPowerUpsAndExplosions() {
        Player player = context.getPlayer();
        context.getBombs().add(bomb(new Position(2, 1), player, BombType.PUMPED));
        context.getPowerUps().add(PowerUp.create(PowerUpType.HEART, new Position(1, 2)));
        context.getExplosions().add(new Explosion(new Position(3, 1), player, BombType.NORMAL, 1, 5));

        BoardSnapshot s = capture();

        assertEquals(Item.BOMB_PUMPED, s.itemAt(2, 1));
        assertEquals(Item.HEART, s.itemAt(1, 2));
        assertEquals(Effect.EXPLOSION, s.effectAt(3, 1));
    }

    @Test
    void capturesHudValues() {
        context.setScore(1200);
        context.setTimerSeconds(42);
        BoardSnapshot s = capture();
        PlayerStatus player = s.players().get(0);

        assertEquals(3, player.lives());
        assertEquals(BombType.NORMAL, player.selectedBomb());
        assertFalse(player.remoteUnlocked());
        assertEquals(1200, s.score());
        assertEquals(42, s.timerSeconds());
        assertEquals(5, s.normalEnemiesLeft());
        assertEquals(1, s.bosses().size());
        assertEquals(8, s.bosses().get(0).health());
    }

    @Test
    void exitOpensOnlyAfterAllEnemiesDefeated() {
        assertFalse(capture().exitOpen());

        context.getEnemies().forEach(enemy -> enemy.setActive(false));
        BoardSnapshot s = capture();

        assertTrue(s.exitOpen());
        assertEquals(0, s.normalEnemiesLeft());
        assertFalse(s.bosses().get(0).active());
    }

    @Test
    void capturesBossWarningTiles() {
        context.getEnemies().add(new BossEnemy(new Position(10, 7), 1.0) {
            @Override
            public List<Position> getWarningTiles() {
                return List.of(new Position(9, 7), new Position(8, 7));
            }

            @Override
            public void tick(GameContext ctx) {
                // tidak dipakai di test
            }
        });

        BoardSnapshot s = capture();

        assertEquals(Effect.WARNING, s.effectAt(9, 7));
        assertEquals(Effect.WARNING, s.effectAt(8, 7));
        assertEquals(Effect.NONE, s.effectAt(11, 7));
    }

    @Test
    void capturesActiveBossAttackWithEffectPerPattern() {
        assertEquals(Effect.BOSS_FIRE, attackEffect(new FireBreath()));
        assertEquals(Effect.BOSS_BITE, attackEffect(new Bite()));
        assertEquals(Effect.BOSS_WIND, attackEffect(new WingGust()));
        assertEquals(Effect.BOSS_SWOOP, attackEffect(new Swoop()));
    }

    /** Boss palsu yang sedang menyerang tile (9,7) dan (8,7) dengan {@code pattern}. */
    private Effect attackEffect(AttackPattern pattern) {
        context.getEnemies().clear();
        context.getEnemies().add(new BossEnemy(new Position(10, 7), 1.0) {
            @Override
            public List<Position> getActiveAttackTiles() {
                return List.of(new Position(9, 7), new Position(8, 7));
            }

            @Override
            public AttackPattern getCurrentAttack() {
                return pattern;
            }

            @Override
            public void tick(GameContext ctx) {
                // tidak dipakai di test
            }
        });

        BoardSnapshot s = capture();
        assertEquals(s.effectAt(9, 7), s.effectAt(8, 7));
        assertEquals(Effect.NONE, s.effectAt(11, 7));
        return s.effectAt(9, 7);
    }

    @Test
    void capturesActivePowerUpsForHud() {
        PlayerStatus fresh = capture().players().get(0);
        assertEquals(0, fresh.speedLevel());
        assertEquals(0, fresh.pierceLevel());
        assertFalse(fresh.doubleBomb());
        assertFalse(fresh.diagonalBlast());

        Player player = context.getPlayer();
        player.increaseSpeed();
        player.increaseSpeed();
        player.increasePierceLevel();
        player.unlockDoubleBomb();
        player.unlockDiagonalBlast();
        PlayerStatus status = capture().players().get(0);

        assertEquals(2, status.speedLevel());
        assertEquals(1, status.pierceLevel());
        assertTrue(status.doubleBomb());
        assertTrue(status.diagonalBlast());
    }

    @Test
    void snapshotIsNotAffectedByLaterChanges() {
        BoardSnapshot before = capture();
        context.getPlayer().setPosition(new Position(2, 1));
        context.setScore(500);

        assertEquals(Actor.PLAYER_1, before.actorAt(1, 1));
        assertEquals(Actor.NONE, before.actorAt(2, 1));
        assertEquals(0, before.score());
    }

    private BoardSnapshot capture() {
        return context.read(() -> BoardSnapshot.capture(context));
    }

    /** Menerjemahkan snapshot kembali ke simbol legenda F07.2 untuk dibandingkan dengan file map. */
    private static char symbolOf(BoardSnapshot s, int x, int y) {
        return switch (s.actorAt(x, y)) {
            case PLAYER_1, PLAYER_2 -> 'P';
            case ENEMY -> 'E';
            case BOSS -> 'B';
            case NONE -> switch (s.terrainAt(x, y)) {
                case FLOOR -> '.';
                case EXIT -> 'X';
                case INDESTRUCTIBLE -> '#';
                case DESTRUCTIBLE -> 'D';
                case REINFORCED -> 'R';
            };
        };
    }

    private static Bomb bomb(Position position, Player owner, BombType type) {
        return new Bomb(position, owner, 1, 30) {
            @Override
            public BombType getType() {
                return type;
            }

            @Override
            public void tick(GameContext ctx) {
                // tidak dipakai di test
            }
        };
    }
}
