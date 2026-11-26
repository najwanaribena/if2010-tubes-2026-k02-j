package nangorblast.model.enemy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import nangorblast.model.bomb.BombType;
import nangorblast.model.bomb.Explosion;
import nangorblast.model.block.IndestructibleBlock;
import nangorblast.model.enemy.attack.AttackPattern;
import nangorblast.model.enemy.attack.draco.Bite;
import nangorblast.model.enemy.attack.draco.FireBreath;
import nangorblast.model.enemy.attack.draco.Swoop;
import nangorblast.model.enemy.attack.draco.WingGust;
import nangorblast.model.entity.Position;
import nangorblast.model.event.GameEvent;
import nangorblast.model.game.GameContext;
import nangorblast.model.game.ScoreManager;
import nangorblast.model.map.GameMap;

/** Pengujian F05.3 Boss Enemy dan F05.3.2 Draco pada arena terbuka. */
class DracoTest {

    private static final int TPS = Enemy.DEFAULT_TICKS_PER_SECOND;
    private static final Position BOSS_SPAWN = new Position(7, 5);

    private GameContext context;
    private TestPlayer player;
    private Draco draco;

    @BeforeEach
    void setUp() throws Exception {
        List<String> rows = new ArrayList<>();
        rows.add("##############");
        for (int i = 0; i < 8; i++) {
            rows.add("#............#");
        }
        rows.add("##############");
        GameMap arena = new GameMap(rows);

        context = new GameContext();
        context.setCurrentMap(arena);
        for (int y = 0; y < GameMap.HEIGHT; y++) {
            for (int x = 0; x < GameMap.WIDTH; x++) {
                if (arena.getInitialSymbol(x, y) == '#') {
                    context.getBlocks().add(new IndestructibleBlock(new Position(x, y)));
                }
            }
        }
        player = new TestPlayer(new Position(2, 5));
        context.getPlayers().add(player);
        draco = new Draco(BOSS_SPAWN, new Random(42));
        context.getEnemies().add(draco);
    }

    private void tick(int times) {
        for (int i = 0; i < times; i++) {
            draco.tick(context);
        }
    }

    /** Menjalankan satu serangan penuh (warning + aktif) sampai boss masuk COOLDOWN. */
    private void runAttack(AttackPattern pattern) {
        draco.startAttack(pattern, player.getPosition(), context);
        int guard = 0;
        while (draco.getState() != BossState.COOLDOWN && guard++ < 100) {
            draco.tick(context);
        }
        assertEquals(BossState.COOLDOWN, draco.getState());
    }

    private void explode(BombType type) {
        Explosion explosion = new Explosion(draco.getPosition(), player, type, 1, 5);
        context.getExplosions().add(explosion);
        draco.hitByExplosion(explosion, context);
    }

    @Test
    void bossHasEightHealthAndIsWorthFiveHundred() {
        assertEquals(8, draco.getMaxHealth());
        assertEquals(500, draco.getScoreValue());
        assertTrue(draco.isBoss());
        assertEquals(1, draco.getCurrentPhase());
    }

    @Test
    void warningLastsOneSecondBeforeAttackActivates() {
        tick((int) (BossEnemy.INITIAL_DELAY_SECONDS * TPS));
        assertEquals(BossState.IDLE, draco.getState());

        draco.tick(context);
        assertEquals(BossState.WARNING, draco.getState());
        assertFalse(draco.getWarningTiles().isEmpty());

        tick(TPS - 1);
        assertEquals(BossState.WARNING, draco.getState());
        draco.tick(context);
        assertEquals(BossState.ATTACKING, draco.getState());
        assertTrue(draco.getWarningTiles().isEmpty());
        assertFalse(draco.getActiveAttackTiles().isEmpty());
    }

    @Test
    void fireBreathHitsAlignedPlayerExactlyOnce() {
        runAttack(new FireBreath());
        assertEquals(1, player.hits);
    }

    @Test
    void fireBreathStopsAtBlock() {
        context.getBlocks().add(new IndestructibleBlock(new Position(4, 5)));
        runAttack(new FireBreath());
        assertEquals(0, player.hits);
    }

    @Test
    void attackTargetIsLockedWhenWarningStarts() {
        draco.startAttack(new FireBreath(), player.getPosition(), context);
        player.setPosition(new Position(2, 8)); // kabur saat warning
        tick(30);
        assertEquals(0, player.hits);
    }

    @Test
    void bossIsInvulnerableOutsideVulnerableWindow() {
        explode(BombType.PUMPED);
        assertEquals(8, draco.getHealth());
    }

    @Test
    void bossIsVulnerableForFourSecondsAfterFireBreath() {
        runAttack(new FireBreath());
        assertTrue(draco.isVulnerable());

        explode(BombType.NORMAL);
        assertEquals(7, draco.getHealth());
        explode(BombType.PUMPED);
        assertEquals(5, draco.getHealth());

        tick((int) (BossEnemy.VULNERABLE_SECONDS * TPS));
        assertFalse(draco.isVulnerable());
        assertEquals(BossState.COOLDOWN, draco.getState(), "cooldown 5 detik belum habis");
        explode(BombType.PUMPED);
        assertEquals(5, draco.getHealth());

        tick((int) ((BossEnemy.COOLDOWN_SECONDS - BossEnemy.VULNERABLE_SECONDS) * TPS));
        assertNotEquals(BossState.COOLDOWN, draco.getState());
    }

    @Test
    void bossIsNotVulnerableAfterWingGustOrBite() {
        runAttack(new WingGust());
        assertFalse(draco.isVulnerable());
        player.setPosition(BOSS_SPAWN.move(nangorblast.model.entity.Direction.LEFT));
        runAttack(new Bite());
        assertFalse(draco.isVulnerable());
    }

    @Test
    void sameExplosionOnlyDamagesOnce() {
        runAttack(new FireBreath());
        Explosion explosion = new Explosion(draco.getPosition(), player, BombType.NORMAL, 1, 5);
        context.getExplosions().add(explosion);
        draco.tick(context);
        draco.tick(context);
        assertEquals(7, draco.getHealth());
    }

    @Test
    void entersPhaseTwoAtHalfHealth() {
        runAttack(new FireBreath());
        explode(BombType.PUMPED);
        assertEquals(1, draco.getCurrentPhase());
        explode(BombType.PUMPED);
        assertEquals(4, draco.getHealth());
        assertEquals(2, draco.getCurrentPhase());
    }

    @Test
    void publishesAttackDamageAndPhaseEvents() {
        List<Class<?>> events = new ArrayList<>();
        context.getEventBus().subscribe(GameEvent.class, event -> events.add(event.getClass()));

        runAttack(new FireBreath());
        explode(BombType.PUMPED);
        explode(BombType.PUMPED);

        assertEquals(List.of(
                GameEvent.BossAttackWarned.class,
                GameEvent.BossAttackStarted.class,
                GameEvent.EnemyDamaged.class,
                GameEvent.EnemyDamaged.class,
                GameEvent.BossPhaseChanged.class), events);
    }

    @Test
    void wingGustCoversEightTilesThenTwentyFourInPhaseTwo() {
        WingGust gust = new WingGust();
        assertEquals(8, gust.plan(draco, context, player.getPosition(), 1).tiles().size());
        assertEquals(24, gust.plan(draco, context, player.getPosition(), 2).tiles().size());
    }

    @Test
    void phaseTwoShortensFireBreathAndSwoop() {
        assertEquals(0.5, new FireBreath().plan(draco, context, player.getPosition(), 2).durationSeconds());
        assertEquals(0.5, new Swoop().plan(draco, context, player.getPosition(), 2).durationSeconds());
        assertEquals(1.0, new Swoop().plan(draco, context, player.getPosition(), 1).durationSeconds());
    }

    @Test
    void biteOnlyUsableWithinRange() {
        Bite bite = new Bite();
        assertFalse(bite.canUse(draco, context, new Position(5, 5), 1));
        assertTrue(bite.canUse(draco, context, new Position(6, 5), 1));
        assertTrue(bite.canUse(draco, context, new Position(5, 5), 2));
        assertFalse(bite.canUse(draco, context, new Position(6, 4), 2), "diagonal tidak bisa digigit");
    }

    @Test
    void swoopMovesTowardPlayerAndStopsBeforeHim() {
        runAttack(new Swoop());
        assertEquals(new Position(3, 5), draco.getPosition());
        assertEquals(1, player.hits);
        assertTrue(draco.isVulnerable());
    }

    @Test
    void swoopRequiresSameRowOrColumn() {
        assertFalse(new Swoop().canUse(draco, context, new Position(3, 3), 1));
        assertTrue(new Swoop().canUse(draco, context, new Position(7, 1), 1));
    }

    @Test
    void sameAttackIsNeverChosenTwiceInARow() {
        player.setPosition(new Position(6, 5)); // semua serangan bisa dipakai
        List<String> sequence = new ArrayList<>();
        AttackPattern last = null;
        for (int i = 0; i < 3000; i++) {
            draco.tick(context);
            player.setPosition(draco.getPosition().move(nangorblast.model.entity.Direction.LEFT));
            if (draco.getLastAttack() != last) {
                last = draco.getLastAttack();
                sequence.add(last.getName());
            }
        }
        assertTrue(sequence.size() > 5, "boss harus menyerang berkali-kali: " + sequence);
        for (int i = 1; i < sequence.size(); i++) {
            assertNotEquals(sequence.get(i - 1), sequence.get(i), "berulang: " + sequence);
        }
    }

    @Test
    void defeatingBossAddsFiveHundredPoints() {
        new ScoreManager(context);
        runAttack(new FireBreath());
        for (int i = 0; i < 4; i++) {
            explode(BombType.PUMPED);
        }
        assertFalse(draco.isActive());
        assertEquals(BossEnemy.SCORE_VALUE, context.getScore());
    }

    @Test
    void resetRestoresBossToInitialCondition() {
        runAttack(new Swoop());
        explode(BombType.PUMPED);
        draco.reset();
        assertEquals(BOSS_SPAWN, draco.getPosition());
        assertEquals(8, draco.getHealth());
        assertEquals(1, draco.getCurrentPhase());
        assertEquals(BossState.IDLE, draco.getState());
        assertFalse(draco.isVulnerable());
    }
}
