package nangorblast.model.bomb;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import nangorblast.model.entity.Direction;
import nangorblast.model.entity.Position;
import nangorblast.model.game.GameContext;
import nangorblast.model.player.Player;
import nangorblast.model.player.PlayerCharacter;
import nangorblast.testsupport.Sim;

/**
 * Pengujian unit untuk B02 - Bomb Kick (map kecil dari {@link Sim}).
 *
 * <pre>
 *   x: 0123456789ABCD
 * y=1  #P...D.R.....#   D = Destructible (5,1)
 * y=3  #............#   baris kosong
 * </pre>
 */
class BombKickTest {

    private GameContext context;
    private Player player;

    @BeforeEach
    void setUp() {
        context = Sim.newGame();
        player = context.getPlayer();
    }

    /** Pasang bomb di (x,y), lalu Player mundur satu tile ke kiri supaya siap menendang ke kanan. */
    private Bomb bombRightOfPlayer(int x, int y) {
        player.setPosition(new Position(x, y));
        assertTrue(player.placeBomb(context));
        Bomb bomb = context.getBombs().get(context.getBombs().size() - 1);
        assertTrue(player.move(Direction.LEFT, context));
        Sim.step(context, 5); // tunggu jeda gerak
        return bomb;
    }

    @Test
    void walkingIntoBombKicksItUntilItHitsABlock() {
        Bomb bomb = bombRightOfPlayer(2, 1);

        assertFalse(player.move(Direction.RIGHT, context), "Player tidak masuk ke tile bomb");
        assertTrue(bomb.isSliding());
        assertEquals(new Position(1, 1), player.getPosition());

        Sim.step(context, 10);

        // (3,1) -> (4,1), lalu berhenti tepat sebelum Destructible Block di (5,1)
        assertEquals(new Position(4, 1), bomb.getPosition());
        assertFalse(bomb.isSliding());
        assertTrue(bomb.isActive(), "fuse 3 detik belum habis");
    }

    @Test
    void fuseKeepsRunningWhileSliding() {
        Bomb bomb = bombRightOfPlayer(2, 3);
        int fuseBeforeKick = bomb.getFuseTicks();
        player.move(Direction.RIGHT, context);

        Sim.step(context, fuseBeforeKick - 1);
        assertTrue(bomb.isActive());
        Sim.step(context, 1);
        assertTrue(bomb.hasDetonated(), "bomb tetap meledak sesuai jadwal fuse walau sedang meluncur");
        assertEquals(BombType.NORMAL, context.getExplosions().get(0).getSourceType());
        assertEquals(bomb.getPosition(), context.getExplosions().get(0).getPosition(),
                "ledakan muncul di posisi terakhir bomb, bukan posisi awal");
    }

    @Test
    void kickedBombStopsBeforeAnotherBomb() {
        Bomb bomb = bombRightOfPlayer(2, 3);
        context.getBombs().add(new NormalBomb(new Position(5, 3), player, 30, 5));

        player.move(Direction.RIGHT, context);
        Sim.step(context, 10);

        assertEquals(new Position(4, 3), bomb.getPosition());
    }

    @Test
    void bombAgainstWallCannotBeKicked() {
        // bomb di (12,3); tepat di belakangnya (13,3) adalah tembok '#'
        Bomb nearWall = new NormalBomb(new Position(12, 3), player, 30, 5);
        context.getBombs().add(nearWall);
        player.setPosition(new Position(11, 3));

        assertFalse(player.move(Direction.RIGHT, context));
        assertFalse(nearWall.isSliding());
        assertEquals(new Position(11, 3), player.getPosition());
    }

    @Test
    void characterWithoutKickCannotKick() {
        player.setCharacter(PlayerCharacter.MEBEL);
        Bomb bomb = bombRightOfPlayer(2, 3);

        player.move(Direction.RIGHT, context);
        Sim.step(context, 5);

        assertFalse(bomb.isSliding());
        assertEquals(new Position(2, 3), bomb.getPosition());
    }

    @Test
    void strongKickSlidesOneTilePerTick() {
        player.setCharacter(PlayerCharacter.PAMAN_FROD);
        Bomb bomb = bombRightOfPlayer(2, 3);

        player.move(Direction.RIGHT, context);
        Sim.step(context, 3);

        assertEquals(new Position(5, 3), bomb.getPosition());
    }

    @Test
    void remoteBombCanBeKickedAndStillWaitsForDetonate() {
        player.unlockRemote();
        player.switchBombType();
        player.switchBombType();
        Bomb bomb = bombRightOfPlayer(2, 3);
        assertEquals(BombType.REMOTE, bomb.getType());

        player.move(Direction.RIGHT, context);
        Sim.step(context, 100);

        assertTrue(bomb.isActive(), "Remote Bomb tidak meledak sendiri walau ditendang");
        assertEquals(new Position(12, 3), bomb.getPosition(), "meluncur sampai sebelum tembok kanan");
        assertTrue(player.detonate(context));
    }

    @Test
    void slidingIntoActiveExplosionTriggersBomb() {
        player.unlockRemote();
        player.switchBombType();
        player.switchBombType();
        Bomb bomb = bombRightOfPlayer(2, 3);

        Player other = new Player(2, new Position(12, 5));
        Explosion fire = new Explosion(new Position(5, 3), other, BombType.NORMAL, 1, 10);
        context.getExplosions().add(fire);
        Sim.step(context, 1); // api menyala di (4,3), (5,3), (6,3)

        player.move(Direction.RIGHT, context);
        Sim.step(context, 4);

        assertTrue(bomb.hasDetonated(), "F02.3 poin 7 tetap berlaku untuk bomb yang meluncur");
    }
}
