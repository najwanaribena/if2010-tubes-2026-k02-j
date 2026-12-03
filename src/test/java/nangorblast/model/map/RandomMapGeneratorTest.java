package nangorblast.model.map;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.Random;
import java.util.Set;

import org.junit.jupiter.api.Test;

import nangorblast.model.entity.Position;
import nangorblast.model.game.GameContext;
import nangorblast.model.game.GameInitializer;

/** Pengujian unit untuk B03 - {@link RandomMapGenerator}. */
class RandomMapGeneratorTest {

    @Test
    void generatedMapsAlwaysPassValidationAndInitializeCleanly() throws InvalidMapException {
        Set<String> uniqueLayouts = new HashSet<>();

        for (int seed = 1; seed <= 25; seed++) {
            RandomMapGenerator generator = new RandomMapGenerator(new Random(seed));
            GameMap map = generator.generate();

            assertDoesNotThrow(() -> MapValidator.validate(map));
            assertEquals(1, map.countSymbols(GameMap.PLAYER));
            assertEquals(5, map.countSymbols(GameMap.NORMAL_ENEMY));
            assertEquals(1, map.countSymbols(GameMap.BOSS));
            assertEquals(1, map.countSymbols(GameMap.EXIT));
            assertTrue(map.countSymbols(GameMap.REINFORCED) >= 2);
            assertTrue(map.countSymbols(GameMap.DESTRUCTIBLE) >= 1);

            // Tepi luar wajib dinding permanen '#'
            for (int x = 0; x < GameMap.WIDTH; x++) {
                assertEquals(GameMap.INDESTRUCTIBLE, map.getInitialSymbol(x, 0));
                assertEquals(GameMap.INDESTRUCTIBLE, map.getInitialSymbol(x, GameMap.HEIGHT - 1));
            }
            for (int y = 0; y < GameMap.HEIGHT; y++) {
                assertEquals(GameMap.INDESTRUCTIBLE, map.getInitialSymbol(0, y));
                assertEquals(GameMap.INDESTRUCTIBLE, map.getInitialSymbol(GameMap.WIDTH - 1, y));
            }

            // Enemy tidak boleh langsung menempel pada Player saat mulai
            Position player = map.getPlayerSpawn();
            for (Position enemy : map.getEnemySpawns()) {
                assertTrue(player.manhattanDistance(enemy) >= 3);
            }

            // Pastikan bisa diinisialisasi penuh lewat GameInitializer
            GameContext context = new GameContext();
            new GameInitializer(300).initialize(context, map);
            assertEquals(1, context.getPlayers().size());
            assertEquals(6, context.getEnemies().size());

            uniqueLayouts.add(String.join("\n", MapDraft.from(map).toRows()));
        }

        // Harus menghasilkan variasi layout yang berbeda antar seed
        assertTrue(uniqueLayouts.size() > 15, "Expected varied random layouts, got " + uniqueLayouts.size());
    }
}
