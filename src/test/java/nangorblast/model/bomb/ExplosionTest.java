package nangorblast.model.bomb;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import nangorblast.model.enemy.NormalEnemy;
import nangorblast.model.entity.Direction;
import nangorblast.model.entity.Position;
import nangorblast.model.game.GameContext;
import nangorblast.model.player.Player;
import nangorblast.model.powerup.BombUp;
import nangorblast.testsupport.Sim;

/**
 * Pengujian unit untuk F03 - Explosion.
 */
class ExplosionTest {

    private GameContext context;
    private Player player;
    private Player attacker;

    @BeforeEach
    void setUp() {
        context = Sim.newGame();
        player = context.getPlayer();
        // pemilik ledakan terpisah supaya ledakan test tidak mengubah kapasitas player utama
        attacker = new Player(9, new Position(12, 7));
    }

    private Explosion explode(Position center, BombType type, int range) {
        Explosion explosion = new Explosion(center, attacker, type, range, 5);
        context.getExplosions().add(explosion);
        Sim.step(context, 1);
        return explosion;
    }

    // ---- F03.2.1 - F03.2.2 penyebaran ----

    @Test
    void spreadsInFourDirectionsFromCenter() {
        Explosion explosion = explode(new Position(4, 3), BombType.NORMAL, 2);

        assertTrue(explosion.getAffectedTiles().containsAll(List.of(
                new Position(4, 3),
                new Position(4, 2), new Position(4, 1),
                new Position(4, 4), new Position(4, 5),
                new Position(3, 3), new Position(2, 3),
                new Position(5, 3), new Position(6, 3))));
    }

    @Test
    void stopsAtIndestructibleBlockWithoutIncludingIt() {
        Explosion explosion = explode(new Position(1, 3), BombType.NORMAL, 3);

        assertFalse(explosion.getAffectedTiles().contains(new Position(0, 3)));
        assertFalse(explosion.getAffectedTiles().contains(new Position(1, 0)));
    }

    @Test
    void neverLeavesTheMap() {
        Explosion explosion = explode(new Position(1, 1), BombType.PUMPED, 7);

        assertTrue(explosion.getAffectedTiles().stream()
                .allMatch(t -> t.x() >= 0 && t.x() < 14 && t.y() >= 0 && t.y() < 10));
    }

    @Test
    void usesGivenRange() {
        Explosion explosion = explode(new Position(1, 3), BombType.NORMAL, 3);

        assertTrue(explosion.getAffectedTiles().contains(new Position(4, 3)));
        assertFalse(explosion.getAffectedTiles().contains(new Position(5, 3)));
    }

    // ---- F03.2.8 - F03.2.11 block ----

    @Test
    void destructibleBlockIsDestroyedAndExplosionStopsThere() {
        Explosion explosion = explode(new Position(3, 1), BombType.NORMAL, 4);

        assertFalse(Sim.blockAt(context, 5, 1).isActive());
        assertFalse(explosion.getAffectedTiles().contains(new Position(5, 1)), "tile block bukan area ledakan");
        assertFalse(explosion.getAffectedTiles().contains(new Position(6, 1)), "tidak menyebar setelah block");
        assertTrue(explosion.getAffectedTiles().contains(new Position(4, 1)));
    }

    @Test
    void reinforcedBlockSurvivesNormalAndRemoteBombsAndStopsExplosion() {
        for (BombType type : List.of(BombType.NORMAL, BombType.REMOTE)) {
            GameContext fresh = Sim.newGame();
            Explosion explosion = new Explosion(new Position(6, 1), attacker, type, 3, 5);
            fresh.getExplosions().add(explosion);
            Sim.step(fresh, 1);

            assertTrue(Sim.blockAt(fresh, 7, 1).isActive(), type + " tidak boleh menghancurkan Reinforced");
            assertFalse(explosion.getAffectedTiles().contains(new Position(7, 1)));
            assertFalse(explosion.getAffectedTiles().contains(new Position(8, 1)));
        }
    }

    @Test
    void pumpedBombDestroysReinforcedBlockAndStopsThere() {
        Explosion explosion = explode(new Position(6, 1), BombType.PUMPED, 3);

        assertFalse(Sim.blockAt(context, 7, 1).isActive());
        assertFalse(explosion.getAffectedTiles().contains(new Position(7, 1)));
        assertFalse(explosion.getAffectedTiles().contains(new Position(8, 1)));
    }

    // ---- F03.2.3 - F03.2.5 entitas ----

    @Test
    void ownBombHurtsPlayerStandingOnIt() {
        player.placeBomb(context);

        Sim.step(context, 30);

        assertEquals(2, player.getLives());
    }

    @Test
    void invulnerablePlayerIsNotHurtByOwnExplosion() {
        player.takeDamage(null, context);
        context.getBombs().add(new NormalBomb(player.getPosition(), player, 1, 5));

        Sim.step(context, 1);

        assertEquals(2, player.getLives());
    }

    @Test
    void playerWalkingIntoActiveExplosionIsHit() {
        explode(new Position(3, 3), BombType.NORMAL, 2); // area: (1,3)..(5,3) dst.
        player.setPosition(new Position(1, 4));

        assertTrue(player.move(Direction.UP, context)); // masuk (1,3) saat api masih menyala
        Sim.step(context, 1);

        assertEquals(2, player.getLives());
    }

    @Test
    void playerInsideExplosionIsHitOnlyOncePerExplosion() {
        player.setPosition(new Position(3, 3));
        explode(new Position(3, 3), BombType.NORMAL, 2);
        assertEquals(2, player.getLives());

        Sim.step(context, 20); // seluruh durasi ledakan dan masa kebal berlalu

        assertEquals(2, player.getLives());
    }

    @Test
    void normalEnemyDiesFromOneExplosion() {
        NormalEnemy enemy = new NormalEnemy(new Position(4, 3));
        context.getEnemies().add(enemy);

        explode(new Position(3, 3), BombType.NORMAL, 2);

        assertFalse(enemy.isActive());
    }

    @Test
    void powerUpInsideAreaIsNotAffected() {
        BombUp powerUp = new BombUp(new Position(4, 3));
        context.getPowerUps().add(powerUp);

        explode(new Position(3, 3), BombType.NORMAL, 2);

        assertTrue(powerUp.isActive());
    }

    // ---- F03.2.6 chain reaction ----

    @Test
    void chainReactionIgnoresBombsOutOfRange() {
        Player second = new Player(2, new Position(6, 3));
        context.getPlayers().add(second);
        player.setPosition(new Position(3, 3));
        player.placeBomb(context);
        second.placeBomb(context);
        Bomb far = context.getBombs().get(1);

        context.getBombs().get(0).detonate(context); // range 1, tidak sampai (6,3)
        Sim.step(context, 1);

        assertTrue(far.isActive());
        assertEquals(1, context.getExplosions().size());
    }

    @Test
    void chainReactionTriggersAdjacentBombAndReleasesBothSlots() {
        Player second = new Player(2, new Position(4, 3));
        context.getPlayers().add(second);
        player.setPosition(new Position(3, 3));
        player.placeBomb(context);
        second.placeBomb(context);

        context.getBombs().get(0).detonate(context);
        Sim.step(context, 1);

        assertTrue(context.getBombs().isEmpty(), "bomb kedua ikut meledak di tick yang sama");
        assertEquals(2, context.getExplosions().size());

        Sim.step(context, 6);

        assertEquals(0, player.getActiveBombs());
        assertEquals(0, second.getActiveBombs());
    }

    // ---- F03.2.1 durasi ----

    @Test
    void lastsHalfSecondThenDisappears() {
        Explosion explosion = new Explosion(new Position(4, 3), attacker, BombType.NORMAL, 1, 5);
        context.getExplosions().add(explosion);

        Sim.step(context, 4);
        assertTrue(explosion.isActive());
        Sim.step(context, 1);

        assertFalse(explosion.isActive());
        assertTrue(context.getExplosions().isEmpty());
    }

    @Test
    void releasesOwnerBombSlotExactlyOnce() {
        player.placeBomb(context);
        Sim.step(context, 30);
        assertEquals(1, player.getActiveBombs());

        Sim.step(context, 5);
        assertEquals(0, player.getActiveBombs());

        Sim.step(context, 10);
        assertEquals(0, player.getActiveBombs());
    }

    // ---- validasi ----

    @Test
    void rejectsInvalidArguments() {
        Position center = new Position(4, 3);
        assertThrows(IllegalArgumentException.class, () -> new Explosion(center, null, BombType.NORMAL, 1, 5));
        assertThrows(IllegalArgumentException.class, () -> new Explosion(center, attacker, null, 1, 5));
        assertThrows(IllegalArgumentException.class, () -> new Explosion(center, attacker, BombType.NORMAL, 0, 5));
        assertThrows(IllegalArgumentException.class, () -> new Explosion(center, attacker, BombType.NORMAL, 1, 0));
    }
}
