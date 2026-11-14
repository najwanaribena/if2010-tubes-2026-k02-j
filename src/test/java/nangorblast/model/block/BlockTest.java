package nangorblast.model.block;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;
import java.util.Random;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import nangorblast.model.bomb.BombType;
import nangorblast.model.entity.Position;
import nangorblast.model.game.GameContext;
import nangorblast.model.powerup.PowerUp;
import nangorblast.model.powerup.PowerUpType;
import nangorblast.model.powerup.RemoteDetonator;

/**
 * Pengujian unit untuk F04 - Block.
 */
class BlockTest {

    private Position pos;

    @BeforeEach
    void setUp() {
        pos = new Position(2, 3);
    }

    // ---- F04.2.1 Indestructible Block ----

    @Test
    void indestructibleBlockResistsAllBombTypesAndStaysActive() {
        IndestructibleBlock block = new IndestructibleBlock(pos);

        assertEquals('#', block.getSymbol());
        assertFalse(block.isDestructible());
        assertTrue(block.stopsExplosion());
        assertTrue(block.blocksMovement());

        // Tidak dapat dihancurkan oleh Normal Bomb
        assertFalse(block.canBeDestroyedBy(BombType.NORMAL));
        assertFalse(block.onExplosion(BombType.NORMAL));
        assertTrue(block.isActive());

        // Tidak dapat dihancurkan oleh Pumped Bomb
        assertFalse(block.canBeDestroyedBy(BombType.PUMPED));
        assertFalse(block.onExplosion(BombType.PUMPED));
        assertTrue(block.isActive());

        // Tidak dapat dihancurkan oleh Remote Bomb
        assertFalse(block.canBeDestroyedBy(BombType.REMOTE));
        assertFalse(block.onExplosion(BombType.REMOTE));
        assertTrue(block.isActive());
    }

    // ---- F04.2.2 Destructible Block ----

    @Test
    void destructibleBlockDestroyedByAnyBombType() {
        for (BombType type : BombType.values()) {
            DestructibleBlock block = new DestructibleBlock(pos);
            assertEquals('D', block.getSymbol());
            assertTrue(block.isDestructible());
            assertTrue(block.canBeDestroyedBy(type));

            boolean destroyed = block.onExplosion(type);
            assertTrue(destroyed);
            assertFalse(block.isActive());
            assertFalse(block.stopsExplosion());
            assertFalse(block.blocksMovement());
        }
    }

    @Test
    void destructibleBlockDropsGuaranteedPowerUp() {
        GameContext context = new GameContext();
        DestructibleBlock block = new DestructibleBlock(pos, PowerUpType.REMOTE_DETONATOR);

        assertEquals(Optional.of(PowerUpType.REMOTE_DETONATOR), block.getGuaranteedDrop());

        boolean destroyed = block.onExplosion(BombType.NORMAL, context);
        assertTrue(destroyed);
        assertFalse(block.isActive());

        // Power-Up harus otomatis ditambahkan ke context
        assertEquals(1, context.getPowerUps().size());
        PowerUp dropped = context.getPowerUps().get(0);
        assertInstanceOf(RemoteDetonator.class, dropped);
        assertEquals(pos, dropped.getPosition());
    }

    @Test
    void destructibleBlockDropsRandomPowerUpWithChance() {
        // Random < 0.30 -> muncul Power-Up
        Random lucky = new Random() {
            @Override
            public double nextDouble() {
                return 0.15;
            }
        };
        DestructibleBlock luckyBlock = new DestructibleBlock(pos);
        Optional<PowerUp> dropped = luckyBlock.destroy(lucky);
        assertTrue(dropped.isPresent());
        assertEquals(pos, dropped.get().getPosition());

        // Random >= 0.30 -> tidak muncul Power-Up
        Random unlucky = new Random() {
            @Override
            public double nextDouble() {
                return 0.50;
            }
        };
        DestructibleBlock unluckyBlock = new DestructibleBlock(pos);
        Optional<PowerUp> notDropped = unluckyBlock.destroy(unlucky);
        assertTrue(notDropped.isEmpty());
    }

    // ---- F04.2.3 Reinforced Block ----

    @Test
    void reinforcedBlockResistsNormalAndRemoteBombs() {
        ReinforcedBlock block = new ReinforcedBlock(pos);

        assertEquals('R', block.getSymbol());
        assertTrue(block.isDestructible());
        assertTrue(block.stopsExplosion());
        assertTrue(block.blocksMovement());

        // Normal Bomb tidak mempan (F04.2.3.2)
        assertFalse(block.canBeDestroyedBy(BombType.NORMAL));
        assertFalse(block.onExplosion(BombType.NORMAL));
        assertTrue(block.isActive());

        // Remote Bomb tidak mempan (F04.2.3.2)
        assertFalse(block.canBeDestroyedBy(BombType.REMOTE));
        assertFalse(block.onExplosion(BombType.REMOTE));
        assertTrue(block.isActive());
    }

    @Test
    void reinforcedBlockDestroyedOnlyByPumpedBomb() {
        ReinforcedBlock block = new ReinforcedBlock(pos);

        // Pumped Bomb dapat menghancurkan (F04.2.3.1)
        assertTrue(block.canBeDestroyedBy(BombType.PUMPED));
        assertTrue(block.onExplosion(BombType.PUMPED));

        assertFalse(block.isActive());
        assertFalse(block.stopsExplosion());
        assertFalse(block.blocksMovement());
    }

    // ---- General Block Behavior ----

    @Test
    void nullBombTypeDoesNotDestroyBlocks() {
        DestructibleBlock destructible = new DestructibleBlock(pos);
        ReinforcedBlock reinforced = new ReinforcedBlock(pos);
        IndestructibleBlock indestructible = new IndestructibleBlock(pos);

        assertFalse(destructible.canBeDestroyedBy(null));
        assertFalse(destructible.onExplosion(null));
        assertTrue(destructible.isActive());

        assertFalse(reinforced.canBeDestroyedBy(null));
        assertFalse(reinforced.onExplosion(null));
        assertTrue(reinforced.isActive());

        assertFalse(indestructible.canBeDestroyedBy(null));
        assertFalse(indestructible.onExplosion(null));
        assertTrue(indestructible.isActive());
    }

    @Test
    void alreadyInactiveBlockDoesNotRespondToExplosion() {
        DestructibleBlock block = new DestructibleBlock(pos);
        block.setActive(false);

        assertFalse(block.onExplosion(BombType.NORMAL));
    }

    @Test
    void resetRestoresBlockActiveState() {
        DestructibleBlock block = new DestructibleBlock(pos);
        block.destroy();
        assertFalse(block.isActive());

        block.reset();
        assertTrue(block.isActive());
        assertEquals(pos, block.getPosition());
    }
}
