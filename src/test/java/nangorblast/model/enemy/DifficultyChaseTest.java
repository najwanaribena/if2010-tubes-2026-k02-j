package nangorblast.model.enemy;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import nangorblast.model.entity.Position;
import nangorblast.model.game.Difficulty;
import nangorblast.model.game.GameContext;
import nangorblast.model.game.GameInitializer;
import nangorblast.model.map.GameMap;

/** BX2 - Jarak deteksi Chase Enemy mengikuti tingkat kesulitan. */
class DifficultyChaseTest {

    private static final Path MAP_A = Path.of("config", "maps", "map_a.txt");

    private GameContext context;
    private TestPlayer player;

    @BeforeEach
    void setUp() throws Exception {
        context = new GameContext();
        new GameInitializer(300).initialize(context, GameMap.load(MAP_A));
        player = new TestPlayer(new Position(1, 1));
        context.getPlayers().clear();
        context.getPlayers().add(player);
    }

    private NormalEnemy chaseEnemy() {
        return context.getEnemies().stream()
                .filter(e -> e instanceof NormalEnemy && e.getSpawnPosition().equals(new Position(9, 3)))
                .map(NormalEnemy.class::cast)
                .findFirst()
                .orElseThrow();
    }

    private boolean chasesPlayerAt(Difficulty difficulty, Position playerPosition) {
        context.setDifficulty(difficulty);
        player.setPosition(playerPosition);
        NormalEnemy enemy = chaseEnemy();
        for (int i = 0; i < 12; i++) {
            enemy.tick(context);
        }
        return enemy.isChasing();
    }

    @Test
    void hardDetectsPlayerFourTilesAway() {
        assertTrue(chasesPlayerAt(Difficulty.HARD, new Position(7, 1)));
    }

    @Test
    void normalIgnoresPlayerFourTilesAway() {
        assertFalse(chasesPlayerAt(Difficulty.NORMAL, new Position(7, 1)));
    }

    @Test
    void easyIgnoresPlayerThreeTilesAway() {
        assertFalse(chasesPlayerAt(Difficulty.EASY, new Position(8, 1)));
    }

    @Test
    void normalDetectsPlayerThreeTilesAway() {
        assertTrue(chasesPlayerAt(Difficulty.NORMAL, new Position(8, 1)));
    }
}
