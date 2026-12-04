package nangorblast.model.game;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.util.Random;

import org.junit.jupiter.api.Test;

import nangorblast.model.block.DestructibleBlock;
import nangorblast.model.enemy.BossEnemy;
import nangorblast.model.enemy.Enemy;
import nangorblast.model.enemy.NormalEnemy;
import nangorblast.model.enemy.behavior.ChaseBehavior;
import nangorblast.model.entity.Position;
import nangorblast.model.event.GameEvent;
import nangorblast.model.map.GameMap;
import nangorblast.model.powerup.PowerUp;

/** BX2 - Tingkat kesulitan EASY, NORMAL, HARD. */
class DifficultyTest {

    private static final Path MAP_A = Path.of("config", "maps", "map_a.txt");
    private static final int BASE_TIMER = 300;

    private GameContext start(Difficulty difficulty) throws Exception {
        GameContext context = new GameContext();
        GameInitializer initializer = new GameInitializer(BASE_TIMER);
        initializer.setDifficulty(difficulty);
        initializer.initialize(context, GameMap.load(MAP_A));
        return context;
    }

    private static BossEnemy boss(GameContext context) {
        return context.getEnemies().stream()
                .filter(BossEnemy.class::isInstance)
                .map(BossEnemy.class::cast)
                .findFirst()
                .orElseThrow();
    }

    private static Enemy normalEnemy(GameContext context) {
        return context.getEnemies().stream()
                .filter(NormalEnemy.class::isInstance)
                .findFirst()
                .orElseThrow();
    }

    @Test
    void normalUsesTheValuesFromTheSpecification() {
        Difficulty normal = Difficulty.NORMAL;

        assertEquals(Difficulty.NORMAL, Difficulty.defaultDifficulty());
        assertEquals(1.0, normal.getEnemySpeedMultiplier());
        assertEquals(ChaseBehavior.DETECTION_RANGE, normal.getChaseRange());
        assertEquals(BossEnemy.COOLDOWN_SECONDS, normal.getBossCooldownSeconds());
        assertEquals(PowerUp.DROP_CHANCE, normal.getDropChance());
        assertEquals(BASE_TIMER, normal.scaleTimer(BASE_TIMER));
        assertEquals(100, normal.scaleScore(100));
    }

    @Test
    void defaultGameIsNormal() throws Exception {
        GameContext context = new GameContext();
        new GameInitializer(BASE_TIMER).initialize(context, GameMap.load(MAP_A));

        assertEquals(Difficulty.NORMAL, context.getDifficulty());
        assertEquals(BASE_TIMER, context.getTimerSeconds());
        assertEquals(NormalEnemy.DEFAULT_SPEED, normalEnemy(context).getSpeed());
    }

    @Test
    void hardMakesEnemiesFasterAndTimerShorter() throws Exception {
        GameContext context = start(Difficulty.HARD);

        assertEquals(Difficulty.HARD, context.getDifficulty());
        assertEquals(225, context.getTimerSeconds());
        assertEquals(NormalEnemy.DEFAULT_SPEED * 1.5, normalEnemy(context).getSpeed());
        assertEquals(3.0, boss(context).getCooldownSeconds());
    }

    @Test
    void easyMakesEnemiesSlowerAndTimerLonger() throws Exception {
        GameContext context = start(Difficulty.EASY);

        assertEquals(450, context.getTimerSeconds());
        assertEquals(NormalEnemy.DEFAULT_SPEED * 0.75, normalEnemy(context).getSpeed());
        assertEquals(7.0, boss(context).getCooldownSeconds());
    }

    @Test
    void restartKeepsDifficultyWithoutStackingSpeed() throws Exception {
        GameContext context = new GameContext();
        GameInitializer initializer = new GameInitializer(BASE_TIMER);
        initializer.setDifficulty(Difficulty.HARD);
        initializer.initialize(context, GameMap.load(MAP_A));

        initializer.restart(context);
        initializer.restart(context);

        assertEquals(Difficulty.HARD, context.getDifficulty());
        assertEquals(NormalEnemy.DEFAULT_SPEED * 1.5, normalEnemy(context).getSpeed());
        assertEquals(225, context.getTimerSeconds());
    }

    @Test
    void scoreIsMultipliedByDifficulty() throws Exception {
        GameContext context = start(Difficulty.HARD);
        new ScoreManager(context);
        Enemy enemy = normalEnemy(context);

        context.getEventBus().publish(new GameEvent.EnemyDefeated(enemy, null));

        assertEquals(enemy.getScoreValue() * 2, context.getScore());
    }

    @Test
    void easyHalvesTheScore() throws Exception {
        GameContext context = start(Difficulty.EASY);
        new ScoreManager(context);
        Enemy enemy = normalEnemy(context);

        context.getEventBus().publish(new GameEvent.EnemyDefeated(enemy, null));

        assertEquals(enemy.getScoreValue() / 2, context.getScore());
    }

    @Test
    void winBonusIsMultipliedToo() throws Exception {
        GameContext context = start(Difficulty.HARD);
        ScoreManager score = new ScoreManager(context);
        context.setTimerSeconds(10);
        int lives = context.getPlayers().get(0).getLives();
        int base = lives * ScoreManager.POINTS_PER_LIFE + 10 * ScoreManager.POINTS_PER_SECOND;

        assertEquals(base * 2, score.applyWinBonus());
    }

    @Test
    void dropChanceFollowsTheGivenChance() {
        Random random = new Random(1);
        int alwaysDrops = 0;
        int neverDrops = 0;
        for (int i = 0; i < 50; i++) {
            if (new DestructibleBlock(new Position(1, 1)).destroy(random, 1.0).isPresent()) {
                alwaysDrops++;
            }
            if (new DestructibleBlock(new Position(1, 1)).destroy(random, 0.0).isPresent()) {
                neverDrops++;
            }
        }
        assertEquals(50, alwaysDrops);
        assertEquals(0, neverDrops);
    }

    @Test
    void hardDropsLessOftenThanEasy() {
        int easy = countDrops(Difficulty.EASY);
        int hard = countDrops(Difficulty.HARD);

        assertTrue(easy > hard, "EASY " + easy + " drop, HARD " + hard + " drop");
        assertFalse(hard == 0);
    }

    private static int countDrops(Difficulty difficulty) {
        Random random = new Random(42);
        int drops = 0;
        for (int i = 0; i < 1000; i++) {
            if (new DestructibleBlock(new Position(1, 1)).destroy(random, difficulty.getDropChance()).isPresent()) {
                drops++;
            }
        }
        return drops;
    }
}
