package nangorblast.model.game;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.nio.file.Path;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import nangorblast.model.enemy.Draco;
import nangorblast.model.enemy.Enemy;
import nangorblast.model.enemy.NormalEnemy;
import nangorblast.model.entity.Position;
import nangorblast.model.event.GameEvent;
import nangorblast.model.map.GameMap;

class ScoreManagerTest {

    private GameContext context;
    private ScoreManager scoreManager;

    @BeforeEach
    void setUp() throws Exception {
        context = new GameContext();
        scoreManager = new ScoreManager(context);
        new GameInitializer(300).initialize(context, GameMap.load(Path.of("config", "maps", "map_a.txt")));
    }

    @Test
    void normalEnemyIsWorth100() {
        defeat(new NormalEnemy(new Position(1, 1)));

        assertEquals(100, context.getScore());
    }

    @Test
    void bossIsWorth500() {
        defeat(new Draco(new Position(1, 1)));

        assertEquals(500, context.getScore());
    }

    @Test
    void scoresAccumulate() {
        defeat(new NormalEnemy(new Position(1, 1)));
        defeat(new NormalEnemy(new Position(2, 1)));
        defeat(new Draco(new Position(3, 1)));

        assertEquals(700, context.getScore());
    }

    @Test
    void otherEventsDoNotChangeScore() {
        context.getEventBus().publish(new GameEvent.PlayerDied(context.getPlayer()));
        context.getEventBus().publish(new GameEvent.PlayerReachedExit(context.getPlayer()));

        assertEquals(0, context.getScore());
    }

    @Test
    void winBonusCountsLivesAndRemainingTime() {
        defeat(new Draco(new Position(1, 1)));
        context.setTimerSeconds(120);

        int bonus = scoreManager.applyWinBonus();

        // 3 nyawa x 100 + 120 detik x 10
        assertEquals(1500, bonus);
        assertEquals(2000, context.getScore());
    }

    @Test
    void restartResetsScore() {
        defeat(new Draco(new Position(1, 1)));

        new GameInitializer(300).restart(context);
        defeat(new NormalEnemy(new Position(1, 1)));

        assertEquals(100, context.getScore());
    }

    private void defeat(Enemy enemy) {
        context.write(() -> context.getEventBus().publish(new GameEvent.EnemyDefeated(enemy)));
    }
}
