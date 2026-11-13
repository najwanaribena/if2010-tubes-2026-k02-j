package nangorblast.model.game;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import nangorblast.model.enemy.Enemy;
import nangorblast.model.entity.Position;
import nangorblast.model.map.GameMap;
import nangorblast.model.player.Player;

class GameRulesTest {

    private static final Position EXIT = new Position(12, 1);

    private GameContext context;

    @BeforeEach
    void setUp() throws Exception {
        context = new GameContext();
        new GameInitializer(300).initialize(context, GameMap.load(Path.of("config", "maps", "map_a.txt")));
    }

    @Test
    void freshGameIsStillRunning() {
        assertTrue(GameRules.evaluate(context).isEmpty());
    }

    @Test
    void loseWhenAllPlayersAreOutOfLives() {
        context.getPlayers().set(0, deadPlayer());

        assertEquals(Optional.of(GameState.LOSE), GameRules.evaluate(context));
    }

    @Test
    void loseWhenTimerRunsOut() {
        context.setTimerSeconds(0);

        assertEquals(Optional.of(GameState.LOSE), GameRules.evaluate(context));
    }

    @Test
    void winWhenAllEnemiesDefeatedAndPlayerAtExit() {
        defeatAllEnemies();
        context.getPlayer().setPosition(EXIT);

        assertEquals(Optional.of(GameState.WIN), GameRules.evaluate(context));
    }

    @Test
    void notWinWhileBossIsAlive() {
        context.getEnemies().stream().filter(e -> !e.isBoss()).forEach(e -> e.setActive(false));
        context.getPlayer().setPosition(EXIT);

        assertTrue(GameRules.evaluate(context).isEmpty());
    }

    @Test
    void notWinBeforeReachingExit() {
        defeatAllEnemies();

        assertTrue(GameRules.evaluate(context).isEmpty());
    }

    @Test
    void timeoutAtExitIsStillLose() {
        defeatAllEnemies();
        context.getPlayer().setPosition(EXIT);
        context.setTimerSeconds(0);

        assertEquals(Optional.of(GameState.LOSE), GameRules.evaluate(context));
    }

    private void defeatAllEnemies() {
        context.getEnemies().forEach(e -> e.setActive(false));
        assertTrue(context.getEnemies().stream().noneMatch(Enemy::isActive));
    }

    private static Player deadPlayer() {
        return new Player(1, new Position(1, 1)) {
            @Override
            public boolean isAlive() {
                return false;
            }
        };
    }
}
