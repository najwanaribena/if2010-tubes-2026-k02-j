package nangorblast.model.game;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import nangorblast.model.bomb.Bomb;
import nangorblast.model.bomb.BombType;
import nangorblast.model.entity.Direction;
import nangorblast.model.entity.Position;
import nangorblast.model.map.GameMap;
import nangorblast.model.player.Player;
import nangorblast.model.player.PlayerCharacter;
import nangorblast.model.powerup.PowerUp;
import nangorblast.model.powerup.PowerUpType;
import nangorblast.testsupport.Sim;

/** B04 - Local Multiplayer (co-op dua pemain pada satu perangkat). */
class LocalMultiplayerTest {

    private static final Path MAP_A = Path.of("config", "maps", "map_a.txt");
    private static final Position EXIT = new Position(12, 1);
    /** Lebih dari fuse Normal Bomb (3 detik) ditambah durasi ledakan (0,5 detik). */
    private static final int BOMB_RESOLVE_TICKS = 40;

    private GameMap map;
    private GameContext context;
    private GameInitializer initializer;

    @BeforeEach
    void setUp() throws Exception {
        map = GameMap.load(MAP_A);
        context = new GameContext();
        initializer = new GameInitializer(300);
        initializer.setPlayerCount(2);
        initializer.initialize(context, map);
    }

    private Player player(int id) {
        return context.findPlayer(id).orElseThrow();
    }

    @Test
    void twoPlayerModeCreatesTwoPlayersWithOwnStatus() {
        assertEquals(2, context.getPlayers().size());
        Player p1 = player(1);
        Player p2 = player(2);

        assertEquals(map.getPlayerSpawn(), p1.getPosition());
        assertNotEquals(p1.getPosition(), p2.getPosition());
        assertEquals(GameMap.FLOOR, map.getInitialSymbol(p2.getPosition()));
        assertEquals(1, p1.getPosition().manhattanDistance(p2.getPosition()));
        assertEquals(Player.INITIAL_LIVES, p2.getLives());
        assertEquals(p1.getTicksPerSecond(), p2.getTicksPerSecond());
    }

    @Test
    void restartKeepsTwoPlayers() {
        player(2).setPosition(EXIT);
        initializer.restart(context);

        assertEquals(2, context.getPlayers().size());
        assertEquals(player(2).getSpawnPosition(), player(2).getPosition());
    }

    @Test
    void eachPlayerUsesOwnCharacterAndKeepsItAfterRestart() throws Exception {
        initializer.setCharacter(PlayerCharacter.MEBEL);
        initializer.setSecondCharacter(PlayerCharacter.PAMAN_FROD);
        initializer.initialize(context, map);

        assertEquals(PlayerCharacter.MEBEL, player(1).getCharacter());
        assertEquals(PlayerCharacter.PAMAN_FROD, player(2).getCharacter());
        assertEquals(PlayerCharacter.PAMAN_FROD.getBaseSpeed(), player(2).getSpeed());

        initializer.restart(context);
        assertEquals(PlayerCharacter.PAMAN_FROD, player(2).getCharacter());
    }

    @Test
    void singlePlayerModeStillHasOnePlayer() throws Exception {
        initializer.setPlayerCount(1);
        initializer.initialize(context, map);

        assertEquals(1, context.getPlayers().size());
    }

    @Test
    void playerCountMustBeOneOrTwo() {
        assertThrows(IllegalArgumentException.class, () -> initializer.setPlayerCount(0));
        assertThrows(IllegalArgumentException.class, () -> initializer.setPlayerCount(3));
    }

    @Test
    void powerUpOnlyAffectsThePlayerWhoCollectsIt() {
        Player p1 = player(1);
        Player p2 = player(2);
        Direction free = freeDirection(p2);
        Position target = p2.getPosition().move(free);
        context.getPowerUps().add(PowerUp.create(PowerUpType.BOMB_UP, target));

        assertTrue(p2.move(free, context));

        assertEquals(Player.INITIAL_BOMB_CAPACITY + 1, p2.getBombCapacity());
        assertEquals(Player.INITIAL_BOMB_CAPACITY, p1.getBombCapacity());
    }

    @Test
    void playersCannotStandOnTheSameTile() {
        Player p1 = player(1);
        Player p2 = player(2);
        Direction towardsP2 = p2.getPosition().x() > p1.getPosition().x() ? Direction.RIGHT : Direction.DOWN;

        assertFalse(p1.move(towardsP2, context));
    }

    @Test
    void gameContinuesWhileOnePlayerIsStillAlive() {
        knockOut(player(1));

        assertTrue(GameRules.evaluate(context).isEmpty());
    }

    @Test
    void loseWhenBothPlayersAreOut() {
        knockOut(player(1));
        knockOut(player(2));

        assertEquals(Optional.of(GameState.LOSE), GameRules.evaluate(context));
    }

    @Test
    void coopWinOnlyNeedsBossDefeatedAndOnePlayerAtExit() {
        context.getEnemies().stream().filter(e -> e.isBoss()).forEach(e -> e.setActive(false));
        player(2).setPosition(EXIT);

        assertTrue(GameRules.isExitOpen(context));
        assertEquals(Optional.of(GameState.WIN), GameRules.evaluate(context));
    }

    @Test
    void coopNotWinWhileBossIsAlive() {
        context.getEnemies().stream().filter(e -> !e.isBoss()).forEach(e -> e.setActive(false));
        player(1).setPosition(EXIT);

        assertFalse(GameRules.isExitOpen(context));
        assertTrue(GameRules.evaluate(context).isEmpty());
    }

    @Test
    void deadPlayerAtExitDoesNotWin() {
        context.getEnemies().forEach(e -> e.setActive(false));
        player(1).setPosition(EXIT);
        knockOut(player(1));

        assertTrue(GameRules.evaluate(context).isEmpty());
    }

    // ---- bomb antar pemain (B04 poin 3 & 6) ----

    @Test
    void explosionFromOnePlayerAlsoHurtsTheOther() {
        disableEnemies();
        assertTrue(player(1).placeBomb(context));

        Sim.step(context, BOMB_RESOLVE_TICKS);

        assertEquals(Player.INITIAL_LIVES - 1, player(2).getLives(), "ledakan bomb P1 melukai P2");
        assertEquals(Player.INITIAL_LIVES - 1, player(1).getLives(), "dan juga pemasangnya sendiri");
    }

    @Test
    void chainReactionReleasesEachOwnersBombSlot() {
        disableEnemies();
        Player p1 = player(1);
        Player p2 = player(2);
        selectRemote(p2);
        assertTrue(p2.placeBomb(context));
        assertTrue(p1.placeBomb(context));

        Sim.step(context, BOMB_RESOLVE_TICKS);

        assertTrue(context.getBombs().stream().noneMatch(Bomb::isActive), "Remote Bomb P2 ikut meledak berantai");
        assertEquals(0, p1.getActiveBombs());
        assertEquals(0, p2.getActiveBombs());
    }

    @Test
    void remoteBombOfKnockedOutPlayerCanStillBeCleared() {
        disableEnemies();
        Player p1 = player(1);
        Player p2 = player(2);
        selectRemote(p2);
        assertTrue(p2.placeBomb(context));
        knockOut(p2);

        assertFalse(p2.detonate(context), "pemain yang sudah habis nyawanya tidak bisa meledakkan bomb");

        // P1 tetap bisa membersihkan bomb itu lewat ledakan berantai, jadi jalan tidak buntu
        assertTrue(p1.placeBomb(context));
        Sim.step(context, BOMB_RESOLVE_TICKS);
        assertTrue(context.getBombs().stream().noneMatch(Bomb::isActive));
    }

    private void disableEnemies() {
        context.getEnemies().forEach(enemy -> enemy.setActive(false));
    }

    private static void selectRemote(Player player) {
        player.unlockRemote();
        while (player.getSelectedBombType() != BombType.REMOTE) {
            player.switchBombType();
        }
    }

    /** Arah dari {@code player} menuju lantai kosong yang tidak ditempati player lain. */
    private Direction freeDirection(Player player) {
        for (Direction dir : Direction.values()) {
            Position next = player.getPosition().move(dir);
            boolean taken = context.getPlayers().stream().anyMatch(p -> p.getPosition().equals(next));
            if (map.isInside(next) && map.getInitialSymbol(next) == GameMap.FLOOR && !taken) {
                return dir;
            }
        }
        throw new AssertionError("Tidak ada tile kosong di sekitar " + player.getPosition());
    }

    /** Menghabiskan semua nyawa player, menunggu invulnerability habis di antara hit. */
    private void knockOut(Player player) {
        while (player.isAlive()) {
            player.takeDamage(null, context);
            for (int i = 0; i < 100; i++) {
                context.incrementTick();
            }
        }
        assertFalse(player.isActive());
    }
}
