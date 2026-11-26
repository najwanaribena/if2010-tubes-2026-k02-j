package nangorblast.model.achievement;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import nangorblast.model.bomb.BombType;
import nangorblast.model.bomb.Explosion;
import nangorblast.model.bomb.NormalBomb;
import nangorblast.model.bomb.PumpedBomb;
import nangorblast.model.bomb.RemoteBomb;
import nangorblast.model.enemy.Draco;
import nangorblast.model.enemy.NormalEnemy;
import nangorblast.model.entity.Position;
import nangorblast.model.event.GameEvent;
import nangorblast.model.game.GameContext;
import nangorblast.model.game.GameState;
import nangorblast.model.player.Player;
import nangorblast.model.powerup.PowerUpType;
import nangorblast.testsupport.Sim;

/** BX6 - Syarat setiap achievement diperiksa dari event permainan. */
class AchievementTrackerTest {

    private final AchievementStore store = AchievementStore.inMemory();
    private final List<Achievement> notified = new ArrayList<>();
    private GameContext context;
    private Player player;

    @BeforeEach
    void setUp() {
        context = Sim.newGame();
        player = context.getPlayer();
        new AchievementTracker(context, store);
        context.getEventBus().subscribe(GameEvent.AchievementUnlocked.class, e -> notified.add(e.achievement()));
        publish(new GameEvent.GameStarted());
    }

    // ---- enemy dan boss ----

    @Test
    void oneExplosionDefeatingTwoEnemiesIsMultiKill() {
        NormalEnemy first = enemyAt(12, 3);
        NormalEnemy second = enemyAt(12, 5);
        Explosion blast = explosionAt(12, 4);

        first.hitByExplosion(blast, context);
        assertEquals(List.of(Achievement.FIRST_BLOOD), notified);

        second.hitByExplosion(blast, context);
        assertEquals(List.of(Achievement.FIRST_BLOOD, Achievement.MULTI_KILL), notified);
    }

    @Test
    void twoSeparateExplosionsAreNotMultiKill() {
        enemyAt(12, 3).hitByExplosion(explosionAt(12, 3), context);
        enemyAt(12, 5).hitByExplosion(explosionAt(12, 5), context);
        assertEquals(List.of(Achievement.FIRST_BLOOD), notified);
    }

    @Test
    void bossPhaseAndDefeat() {
        Draco draco = new Draco(new Position(10, 7), new Random(1));
        publish(new GameEvent.BossPhaseChanged(draco, 2));
        publish(new GameEvent.EnemyDefeated(draco));
        assertEquals(List.of(Achievement.PHASE_TWO, Achievement.FIRST_BLOOD, Achievement.DRAGON_SLAYER), notified);
    }

    // ---- damage ----

    @Test
    void ownBombHurtingPlayerIsOops() {
        assertTrue(player.placeBomb(context));
        Sim.step(context, 40);
        assertTrue(notified.contains(Achievement.OOPS));
    }

    @Test
    void enemyContactIsNotOops() {
        player.takeDamage(new NormalEnemy(new Position(2, 1)), context);
        assertFalse(store.isUnlocked(Achievement.OOPS));
    }

    // ---- hasil akhir ----

    @Test
    void fastWinWithoutDamage() {
        context.setTimerSeconds(300 - 100);
        publish(new GameEvent.GameEnded(GameState.WIN));
        assertEquals(EnumSet.of(Achievement.UNTOUCHABLE, Achievement.SPEEDRUNNER), Set.copyOf(notified));
    }

    @Test
    void lastSecondWinWithOneLifeLeft() {
        player.takeDamage(null, context);
        Sim.step(context, 100);
        player.takeDamage(null, context);
        assertEquals(1, player.getLives());

        context.setTimerSeconds(AchievementTracker.LAST_SECOND_SECONDS);
        publish(new GameEvent.GameEnded(GameState.WIN));
        assertEquals(EnumSet.of(Achievement.CLUTCH, Achievement.LAST_SECOND), Set.copyOf(notified));
    }

    @Test
    void losingUnlocksNothing() {
        publish(new GameEvent.GameEnded(GameState.LOSE));
        assertTrue(notified.isEmpty());
    }

    @Test
    void restartForgetsDamageFromPreviousGame() {
        player.takeDamage(null, context);
        publish(new GameEvent.GameStarted());
        context.setTimerSeconds(100);
        publish(new GameEvent.GameEnded(GameState.WIN));
        assertTrue(store.isUnlocked(Achievement.UNTOUCHABLE));
    }

    // ---- bomb dan power-up ----

    @Test
    void allThreeBombTypesInOneGameIsArsenal() {
        Position pos = new Position(3, 3);
        publish(new GameEvent.BombPlaced(new NormalBomb(pos, player, 30, 5)));
        publish(new GameEvent.BombPlaced(new PumpedBomb(pos, player, 30, 5)));
        assertFalse(store.isUnlocked(Achievement.ARSENAL));

        publish(new GameEvent.GameStarted());
        publish(new GameEvent.BombPlaced(new RemoteBomb(pos, player, 5)));
        assertFalse(store.isUnlocked(Achievement.ARSENAL), "jenis bomb dihitung ulang setiap game");

        publish(new GameEvent.BombPlaced(new NormalBomb(pos, player, 30, 5)));
        publish(new GameEvent.BombPlaced(new PumpedBomb(pos, player, 30, 5)));
        assertTrue(store.isUnlocked(Achievement.ARSENAL));
    }

    @Test
    void bombsAreCountedAcrossGames() {
        for (int i = 1; i < AchievementTracker.PYROMANIAC_BOMBS; i++) {
            store.recordBombPlaced();
        }
        publish(new GameEvent.GameStarted());
        publish(new GameEvent.BombPlaced(new NormalBomb(new Position(3, 3), player, 30, 5)));
        assertEquals(List.of(Achievement.PYROMANIAC), notified);
    }

    @Test
    void collectorNeedsEveryPowerUpTypeAcrossGames() {
        PowerUpType[] types = PowerUpType.values();
        for (int i = 0; i < types.length; i++) {
            publish(new GameEvent.PowerUpCollected(player, types[i]));
            publish(new GameEvent.PowerUpCollected(player, types[0]));
            publish(new GameEvent.GameStarted());
            assertEquals(i == types.length - 1, store.isUnlocked(Achievement.COLLECTOR));
        }
    }

    // ---- sekali terbuka ----

    @Test
    void notificationOnlyTheFirstTime() {
        enemyAt(12, 3).hitByExplosion(explosionAt(12, 3), context);
        publish(new GameEvent.GameStarted());
        enemyAt(12, 5).hitByExplosion(explosionAt(12, 5), context);
        assertEquals(List.of(Achievement.FIRST_BLOOD), notified);
    }

    // ---- helper ----

    private void publish(GameEvent event) {
        context.write(() -> context.getEventBus().publish(event));
    }

    private NormalEnemy enemyAt(int x, int y) {
        NormalEnemy enemy = new NormalEnemy(new Position(x, y));
        context.getEnemies().add(enemy);
        return enemy;
    }

    private Explosion explosionAt(int x, int y) {
        return new Explosion(new Position(x, y), player, BombType.NORMAL, 1, 5);
    }
}
