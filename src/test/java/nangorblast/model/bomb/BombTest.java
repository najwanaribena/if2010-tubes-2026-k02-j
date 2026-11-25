package nangorblast.model.bomb;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import nangorblast.model.entity.Position;
import nangorblast.model.game.GameContext;
import nangorblast.model.player.Player;
import nangorblast.testsupport.Sim;

/**
 * Pengujian unit untuk F02 - Bomb.
 */
class BombTest {

    private GameContext context;
    private Player player;

    @BeforeEach
    void setUp() {
        context = Sim.newGame();
        player = context.getPlayer();
    }

    private Bomb placed() {
        assertTrue(player.placeBomb(context));
        return context.getBombs().get(context.getBombs().size() - 1);
    }

    // ---- F02.2.1 Normal Bomb ----

    @Test
    void normalBombUsesPlayerRangeAndThreeSecondFuse() {
        player.increaseBlastRange();

        Bomb bomb = placed();

        assertInstanceOf(NormalBomb.class, bomb);
        assertEquals(BombType.NORMAL, bomb.getType());
        assertEquals(2, bomb.getBlastRange());
        assertEquals(30, bomb.getFuseTicks());
        assertEquals(player, bomb.getOwner());
        assertEquals(player.getPosition(), bomb.getPosition());
        assertTrue(bomb.isActive());
    }

    @Test
    void normalBombExplodesExactlyWhenFuseEnds() {
        Bomb bomb = placed();

        Sim.step(context, 29);
        assertTrue(context.getExplosions().isEmpty());
        assertFalse(bomb.hasDetonated());

        Sim.step(context, 1);
        assertEquals(1, context.getExplosions().size());
        assertTrue(bomb.hasDetonated());
        assertFalse(bomb.isActive());
        assertTrue(context.getBombs().isEmpty(), "bomb dihapus setelah meledak");
    }

    // ---- F02.2.2 Pumped Bomb ----

    @Test
    void pumpedBombAddsTwoRangeAndUsesFourAndHalfSecondFuse() {
        player.switchBombType();

        Bomb bomb = placed();

        assertInstanceOf(PumpedBomb.class, bomb);
        assertEquals(BombType.PUMPED, bomb.getType());
        assertEquals(3, bomb.getBlastRange(), "range 1 + 2");
        assertEquals(45, bomb.getFuseTicks());
    }

    @Test
    void pumpedBombRangeIsCappedAtSeven() {
        for (int i = 0; i < 10; i++) {
            player.increaseBlastRange();
        }

        PumpedBomb bomb = new PumpedBomb(new Position(1, 1), player, 45, 5);

        assertEquals(7, bomb.getBlastRange());
    }

    // ---- F02.2.3 Remote Bomb ----

    @Test
    void remoteBombCannotBePlacedBeforeDetonatorIsOwned() {
        player.switchBombType();
        player.switchBombType(); // tanpa detonator kembali ke NORMAL

        assertEquals(BombType.NORMAL, player.getSelectedBombType());
    }

    @Test
    void remoteBombNeverExplodesByFuse() {
        player.unlockRemote();
        player.switchBombType();
        player.switchBombType();

        Bomb bomb = placed();
        Sim.step(context, 600);

        assertInstanceOf(RemoteBomb.class, bomb);
        assertTrue(bomb.isActive());
        assertTrue(context.getExplosions().isEmpty());
    }

    @Test
    void remoteBombUsesPlayerRangeAndExplodesOnDetonate() {
        player.unlockRemote();
        player.increaseBlastRange();
        player.switchBombType();
        player.switchBombType();
        Bomb bomb = placed();

        assertEquals(2, bomb.getBlastRange());
        assertTrue(player.detonate(context));

        assertEquals(1, context.getExplosions().size());
        assertEquals(BombType.REMOTE, context.getExplosions().get(0).getSourceType());
    }

    // ---- F02.3 aturan bomb ----

    @Test
    void bombProducesOnlyOneExplosion() {
        Bomb bomb = placed();

        assertTrue(bomb.detonate(context));
        assertFalse(bomb.detonate(context));
        Sim.step(context, 1);

        assertEquals(1, context.getExplosions().size());
    }

    @Test
    void bombRequiresOwner() {
        assertThrows(IllegalArgumentException.class,
                () -> new NormalBomb(new Position(1, 1), null, 30, 5));
    }

    @Test
    void explosionCarriesBombTypeRangeAndOwner() {
        player.switchBombType();
        Bomb bomb = placed();
        bomb.detonate(context);

        Explosion explosion = context.getExplosions().get(0);

        assertEquals(BombType.PUMPED, explosion.getSourceType());
        assertEquals(3, explosion.getBlastRange());
        assertEquals(player, explosion.getOwner());
        assertEquals(bomb.getPosition(), explosion.getPosition());
    }
}
