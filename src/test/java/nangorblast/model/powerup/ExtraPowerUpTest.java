package nangorblast.model.powerup;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.EnumSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import nangorblast.model.bomb.Bomb;
import nangorblast.model.bomb.BombType;
import nangorblast.model.bomb.Explosion;
import nangorblast.model.entity.Position;
import nangorblast.model.game.GameContext;
import nangorblast.model.player.Player;
import nangorblast.testsupport.Sim;

/**
 * BX1 - Power-Up tambahan: Shield, Pierce Bomb, Double Bomb, Diagonal Blast.
 *
 * <p>Map uji ({@link Sim#ROWS}) baris 1: {@code #P...D.R.....#}, jadi Destructible Block di
 * (5,1) dan Reinforced Block di (7,1).
 */
class ExtraPowerUpTest {

    private GameContext context;
    private Player player;
    private Player attacker;

    @BeforeEach
    void setUp() {
        context = Sim.newGame();
        player = context.getPlayer();
        attacker = new Player(9, new Position(12, 7));
    }

    private Explosion explode(Position center, BombType type, int range, int pierce, boolean diagonal) {
        Explosion explosion = new Explosion(center, attacker, type, range, 5, pierce, diagonal);
        context.getExplosions().add(explosion);
        Sim.step(context, 1);
        return explosion;
    }

    // ---- Pierce Bomb ----

    @Test
    void withoutPierceDestructibleBlockStopsTheFire() {
        Explosion explosion = explode(new Position(3, 1), BombType.NORMAL, 4, 0, false);

        assertFalse(Sim.blockAt(context, 5, 1).isActive());
        assertFalse(explosion.getAffectedTiles().contains(new Position(6, 1)));
    }

    @Test
    void pierceLevelOneGoesThroughDestroyedBlockUpToBlastRange() {
        Explosion explosion = explode(new Position(3, 1), BombType.NORMAL, 4, 1, false);

        assertFalse(Sim.blockAt(context, 5, 1).isActive());
        assertTrue(explosion.getAffectedTiles().containsAll(List.of(new Position(5, 1), new Position(6, 1))));
        // Reinforced Block tidak hancur oleh Normal Bomb, jadi tetap menghentikan api
        assertTrue(Sim.blockAt(context, 7, 1).isActive());
        assertFalse(explosion.getAffectedTiles().contains(new Position(7, 1)));
    }

    @Test
    void pierceWithPumpedBombAlsoGoesThroughReinforcedBlock() {
        Explosion explosion = explode(new Position(4, 1), BombType.PUMPED, 4, 1, false);

        assertFalse(Sim.blockAt(context, 7, 1).isActive());
        assertTrue(explosion.getAffectedTiles().contains(new Position(8, 1)));
    }

    @Test
    void pierceLevelTwoReachesTheEdgeOfTheMap() {
        Explosion explosion = explode(new Position(1, 3), BombType.NORMAL, 1, 2, false);

        assertTrue(explosion.getAffectedTiles().contains(new Position(12, 3)));
        // dinding luar adalah Indestructible Block: tetap menghentikan api
        assertFalse(explosion.getAffectedTiles().contains(new Position(13, 3)));
    }

    @Test
    void pierceLevelIsCappedAtTwo() {
        for (int i = 0; i < 5; i++) {
            PowerUp.create(PowerUpType.PIERCE_BOMB, player.getPosition()).applyTo(player);
        }
        assertEquals(Player.MAX_PIERCE_LEVEL, player.getPierceLevel());
    }

    @Test
    void bombKeepsThePierceLevelItWasPlacedWith() {
        assertTrue(player.placeBomb(context));
        Bomb bomb = context.getBombs().get(0);

        player.increasePierceLevel();

        assertEquals(0, bomb.getPierceLevel());
    }

    // ---- Diagonal Blast ----

    @Test
    void diagonalBlastAddsFourDiagonalDirections() {
        Explosion explosion = explode(new Position(3, 3), BombType.NORMAL, 2, 0, true);

        assertTrue(explosion.getAffectedTiles().containsAll(List.of(
                new Position(4, 2), new Position(4, 4), new Position(5, 5))));
        // (2,2) adalah Indestructible Block
        assertFalse(explosion.getAffectedTiles().contains(new Position(2, 2)));
    }

    @Test
    void normalExplosionHasNoDiagonal() {
        Explosion explosion = explode(new Position(3, 3), BombType.NORMAL, 2, 0, false);

        assertFalse(explosion.getAffectedTiles().contains(new Position(4, 4)));
    }

    // ---- Shield ----

    @Test
    void shieldBlocksOneHitWithoutLosingLifeOrMoving() {
        Position before = player.getPosition();
        PowerUp.create(PowerUpType.SHIELD, before).applyTo(player);

        assertFalse(player.takeDamage(null, context));

        assertEquals(Player.INITIAL_LIVES, player.getLives());
        assertEquals(before, player.getPosition());
        assertFalse(player.hasShield());
        assertTrue(player.isInvulnerable());
    }

    @Test
    void afterShieldIsGoneTheNextHitCostsALife() {
        player.giveShield();
        player.takeDamage(null, context);
        Sim.step(context, 30);

        assertTrue(player.takeDamage(null, context));
        assertEquals(Player.INITIAL_LIVES - 1, player.getLives());
    }

    // ---- Double Bomb ----

    @Test
    void doubleBombPlacesASecondBombInFront() {
        player.unlockDoubleBomb();
        player.increaseBombCapacity();
        Position front = player.getPosition().move(player.getDirection());

        assertTrue(player.placeBomb(context));

        assertEquals(2, context.getBombs().size());
        assertTrue(context.getBombs().stream().anyMatch(b -> b.getPosition().equals(player.getPosition())));
        assertTrue(context.getBombs().stream().anyMatch(b -> b.getPosition().equals(front)));
        assertEquals(2, player.getActiveBombs());
    }

    @Test
    void doubleBombNeedsAFreeSlotForTheSecondBomb() {
        player.unlockDoubleBomb();

        assertTrue(player.placeBomb(context));

        assertEquals(1, context.getBombs().size());
    }

    // ---- Drop acak ----

    @Test
    void randomDropCanProduceEveryPowerUpType() {
        Random random = new Random(7);
        Set<PowerUpType> seen = EnumSet.noneOf(PowerUpType.class);
        for (int i = 0; i < 500; i++) {
            seen.add(PowerUp.random(new Position(1, 1), random).getType());
        }
        assertEquals(EnumSet.allOf(PowerUpType.class), seen);
    }
}
