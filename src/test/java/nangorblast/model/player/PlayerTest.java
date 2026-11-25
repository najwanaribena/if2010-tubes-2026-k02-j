package nangorblast.model.player;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import nangorblast.model.bomb.Bomb;
import nangorblast.model.bomb.BombType;
import nangorblast.model.bomb.Explosion;
import nangorblast.model.bomb.NormalBomb;
import nangorblast.model.enemy.NormalEnemy;
import nangorblast.model.entity.Direction;
import nangorblast.model.entity.Position;
import nangorblast.model.game.GameContext;
import nangorblast.model.game.GameRules;
import nangorblast.model.game.GameState;
import nangorblast.testsupport.Sim;

/**
 * Pengujian unit untuk F01 - Player (map kecil dari {@link Sim}).
 */
class PlayerTest {

    private static final Position SPAWN = new Position(1, 1);

    private GameContext context;
    private Player player;

    @BeforeEach
    void setUp() {
        context = Sim.newGame();
        player = context.getPlayer();
    }

    // ---- F01.1 atribut awal dan batas maksimum ----

    @Test
    void startsWithInitialStats() {
        assertEquals(SPAWN, player.getPosition());
        assertEquals(3, player.getLives());
        assertEquals(1, player.getBombCapacity());
        assertEquals(0, player.getActiveBombs());
        assertEquals(1, player.getBlastRange());
        assertEquals(1.0, player.getSpeed(), 1e-9);
        assertFalse(player.isInvulnerable());
        assertFalse(player.isRemoteUnlocked());
        assertEquals(BombType.NORMAL, player.getSelectedBombType());
    }

    @Test
    void powerUpStatsAreCappedAtSpecMaximum() {
        for (int i = 0; i < 10; i++) {
            player.increaseBombCapacity();
            player.increaseBlastRange();
            player.increaseSpeed();
            player.addLife();
        }

        assertEquals(3, player.getBombCapacity());
        assertEquals(5, player.getBlastRange());
        assertEquals(2.0, player.getSpeed(), 1e-9);
        assertEquals(5, player.getLives());
    }

    // ---- F01.2.1 pergerakan ----

    @Test
    void moveIntoWallFailsButUpdatesDirection() {
        assertFalse(player.move(Direction.UP, context));

        assertEquals(SPAWN, player.getPosition());
        assertEquals(Direction.UP, player.getDirection());
    }

    @Test
    void moveToFreeTileSucceeds() {
        assertTrue(player.move(Direction.DOWN, context));

        assertEquals(new Position(1, 2), player.getPosition());
    }

    @Test
    void moveIsThrottledBySpeed() {
        assertTrue(player.move(Direction.DOWN, context));

        assertFalse(player.move(Direction.DOWN, context), "speed 1.0 = 1 tile per 4 tick");
        Sim.step(context, 3);
        assertFalse(player.move(Direction.DOWN, context));
        Sim.step(context, 1);
        assertTrue(player.move(Direction.DOWN, context));
    }

    @Test
    void speedUpShortensMoveInterval() {
        player.increaseSpeed();
        player.increaseSpeed();
        assertTrue(player.move(Direction.DOWN, context));

        Sim.step(context, 1);
        assertFalse(player.move(Direction.DOWN, context));
        Sim.step(context, 1);

        assertTrue(player.move(Direction.DOWN, context), "speed 2.0 = 1 tile per 2 tick");
    }

    @Test
    void timingFollowsConfiguredTicksPerSecond() {
        player.setTicksPerSecond(20);
        assertTrue(player.move(Direction.DOWN, context));

        Sim.step(context, 7);
        assertFalse(player.move(Direction.DOWN, context), "0,4 detik = 8 tick pada 20 tick/detik");
        Sim.step(context, 1);
        assertTrue(player.move(Direction.DOWN, context));

        assertTrue(player.placeBomb(context));
        assertEquals(60, context.getBombs().get(0).getFuseTicks(), "fuse 3 detik = 60 tick");
    }

    @Test
    void cannotWalkThroughDestructibleBlock() {
        player.setPosition(new Position(4, 1));

        assertFalse(player.move(Direction.RIGHT, context));
        assertEquals(new Position(4, 1), player.getPosition());
    }

    @Test
    void cannotWalkThroughEnemy() {
        context.getEnemies().add(new NormalEnemy(new Position(2, 1)));

        assertFalse(player.move(Direction.RIGHT, context));
        assertEquals(SPAWN, player.getPosition());
    }

    @Test
    void cannotMoveOutsideMap() {
        player.setPosition(new Position(0, 0));

        assertFalse(player.move(Direction.UP, context));
        assertFalse(player.move(Direction.LEFT, context));
    }

    // ---- F01.2.5 interaksi dengan bomb ----

    @Test
    void canLeaveBombTileButNotEnterItAgain() {
        assertTrue(player.placeBomb(context));

        assertTrue(player.move(Direction.RIGHT, context));
        Sim.step(context, 10);

        assertFalse(player.move(Direction.LEFT, context), "tile bomb aktif tidak boleh dimasuki");
        assertEquals(new Position(2, 1), player.getPosition());
    }

    @Test
    void placeBombIsLimitedByCapacity() {
        assertTrue(player.placeBomb(context));
        assertEquals(1, player.getActiveBombs());

        player.move(Direction.DOWN, context);
        assertFalse(player.placeBomb(context), "kapasitas awal hanya 1 bomb");
        assertEquals(1, context.getBombs().size());
    }

    @Test
    void cannotPlaceSecondBombOnSameTile() {
        player.increaseBombCapacity();
        assertTrue(player.placeBomb(context));

        assertFalse(player.placeBomb(context));
        assertEquals(1, context.getBombs().size());
    }

    @Test
    void bombCapacityReturnsOnlyAfterExplosionEnds() {
        player.placeBomb(context);

        Sim.step(context, 30); // fuse 3 detik habis, explosion mulai
        assertEquals(1, context.getExplosions().size());
        assertEquals(1, player.getActiveBombs(), "kapasitas belum kembali selama ledakan");

        Sim.step(context, 5); // explosion 0,5 detik selesai
        assertEquals(0, player.getActiveBombs());
        assertTrue(context.getExplosions().isEmpty());
    }

    // ---- F02.3.2 pilihan jenis bomb ----

    @Test
    void switchBombTypeSkipsRemoteUntilDetonatorIsOwned() {
        player.switchBombType();
        assertEquals(BombType.PUMPED, player.getSelectedBombType());

        player.switchBombType();
        assertEquals(BombType.NORMAL, player.getSelectedBombType());
    }

    @Test
    void switchBombTypeCyclesThroughRemoteWhenUnlocked() {
        player.unlockRemote();

        player.switchBombType();
        assertEquals(BombType.PUMPED, player.getSelectedBombType());
        player.switchBombType();
        assertEquals(BombType.REMOTE, player.getSelectedBombType());
        player.switchBombType();
        assertEquals(BombType.NORMAL, player.getSelectedBombType());
    }

    @Test
    void switchingTypeDoesNotChangeBombAlreadyPlaced() {
        player.placeBomb(context);
        Bomb placed = context.getBombs().get(0);

        player.switchBombType();

        assertEquals(BombType.NORMAL, placed.getType());
        assertEquals(BombType.PUMPED, player.getSelectedBombType());
    }

    // ---- F02.3.3 detonate ----

    @Test
    void detonateFailsWithoutRemoteBomb() {
        assertFalse(player.detonate(context));
    }

    @Test
    void detonateTriggersOnlyOwnRemoteBombs() {
        player.unlockRemote();
        player.increaseBombCapacity();
        player.switchBombType();
        player.switchBombType(); // REMOTE
        player.placeBomb(context);

        Player other = new Player(2, new Position(5, 3));
        context.getPlayers().add(other);
        other.unlockRemote();
        other.switchBombType();
        other.switchBombType();
        other.placeBomb(context);

        assertTrue(player.detonate(context));

        assertEquals(1, context.getExplosions().size());
        assertEquals(player, context.getExplosions().get(0).getOwner());
        assertEquals(1, context.getBombs().stream().filter(Bomb::isActive).count(),
                "Remote Bomb milik player lain tidak ikut meledak");
    }

    // ---- F01.2.2 nyawa dan F01.2.4 respawn ----

    @Test
    void damageCostsOneLifeAndRespawnsWithInvulnerability() {
        player.setPosition(new Position(3, 3));

        assertTrue(player.takeDamage(null, context));

        assertEquals(2, player.getLives());
        assertEquals(SPAWN, player.getPosition());
        assertTrue(player.isInvulnerable());
    }

    @Test
    void invulnerabilityLastsExactlyOneAndHalfSeconds() {
        player.takeDamage(null, context);

        Sim.step(context, 14);
        assertTrue(player.isInvulnerable());
        Sim.step(context, 1);
        assertFalse(player.isInvulnerable());
    }

    @Test
    void invulnerablePlayerIgnoresDamage() {
        player.takeDamage(null, context);

        assertFalse(player.takeDamage(null, context));
        assertEquals(2, player.getLives());
    }

    @Test
    void explosionStillHitsOnceInvulnerabilityEndsDuringIt() {
        player.takeDamage(null, context);
        Sim.step(context, 14);
        Explosion explosion = new Explosion(SPAWN, player, BombType.NORMAL, 1, 5);
        context.getExplosions().add(explosion);

        Sim.step(context, 1);
        assertEquals(2, player.getLives(), "masih invulnerable saat ledakan muncul");

        Sim.step(context, 1);
        assertEquals(1, player.getLives(), "ledakan yang sama mengenai setelah invulnerability habis");

        Sim.step(context, 3);
        assertEquals(1, player.getLives(), "satu ledakan hanya memberi damage sekali");
    }

    @Test
    void damageIsAcceptedAgainOnceInvulnerabilityEnds() {
        player.takeDamage(null, context);
        Sim.step(context, 15);

        assertTrue(player.takeDamage(null, context));
        assertEquals(1, player.getLives());
    }

    @Test
    void powerUpsSurviveLosingALife() {
        player.increaseBlastRange();
        player.increaseBombCapacity();
        player.increaseSpeed();
        player.unlockRemote();

        player.takeDamage(null, context);

        assertEquals(2, player.getBlastRange());
        assertEquals(2, player.getBombCapacity());
        assertEquals(1.5, player.getSpeed(), 1e-9);
        assertTrue(player.isRemoteUnlocked());
    }

    @Test
    void respawnUsesNearestFreeTileWhenSpawnIsOccupied() {
        player.setPosition(new Position(3, 3));
        context.getBombs().add(new NormalBomb(SPAWN, player, 30, 5));

        player.takeDamage(null, context);

        assertNotEquals(SPAWN, player.getPosition());
        assertEquals(1, player.getPosition().manhattanDistance(SPAWN));
    }

    @Test
    void losingLastLifeEndsGameWithLose() {
        for (int i = 0; i < 3; i++) {
            player.takeDamage(null, context);
            Sim.step(context, 15);
        }

        assertEquals(0, player.getLives());
        assertFalse(player.isAlive());
        assertEquals(GameState.LOSE, GameRules.evaluate(context).orElseThrow());
    }

    @Test
    void deadPlayerCannotAct() {
        for (int i = 0; i < 3; i++) {
            player.takeDamage(null, context);
            Sim.step(context, 15);
        }

        assertFalse(player.move(Direction.DOWN, context));
        assertFalse(player.placeBomb(context));
        assertFalse(player.detonate(context));
    }

    @Test
    void sameExplosionDamagesPlayerOnlyOnce() {
        Explosion explosion = new Explosion(SPAWN, player, BombType.NORMAL, 1, 5);

        assertTrue(player.hitByExplosion(explosion, context));
        Sim.step(context, 16); // invulnerability sudah habis

        assertFalse(player.hitByExplosion(explosion, context));
        assertEquals(2, player.getLives());
    }

    // ---- F00.4 restart ----

    @Test
    void resetRestoresInitialStats() {
        player.increaseBlastRange();
        player.increaseBombCapacity();
        player.unlockRemote();
        player.setPosition(new Position(4, 3));
        player.takeDamage(null, context);

        player.reset();

        assertEquals(SPAWN, player.getPosition());
        assertEquals(3, player.getLives());
        assertEquals(1, player.getBlastRange());
        assertEquals(1, player.getBombCapacity());
        assertFalse(player.isRemoteUnlocked());
        assertFalse(player.isInvulnerable());
        assertEquals(BombType.NORMAL, player.getSelectedBombType());
    }
}
