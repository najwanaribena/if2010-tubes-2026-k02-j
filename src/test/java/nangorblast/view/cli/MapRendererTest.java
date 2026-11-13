package nangorblast.view.cli;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import nangorblast.model.bomb.Bomb;
import nangorblast.model.bomb.BombType;
import nangorblast.model.bomb.Explosion;
import nangorblast.model.entity.Position;
import nangorblast.model.game.GameContext;
import nangorblast.model.game.GameInitializer;
import nangorblast.model.map.GameMap;
import nangorblast.model.player.Player;

class MapRendererTest {

    private static final Path MAP_A = Path.of("config", "maps", "map_a.txt");

    private final MapRenderer renderer = new MapRenderer();
    private GameContext context;

    @BeforeEach
    void setUp() throws Exception {
        context = new GameContext();
        new GameInitializer(300).initialize(context, GameMap.load(MAP_A));
    }

    @Test
    void initialFrameMatchesMapFile() throws IOException {
        String expected = String.join("\n", Files.readAllLines(MAP_A).stream()
                .filter(line -> !line.isBlank()).toList());

        assertEquals(expected, renderer.renderMap(context));
    }

    @Test
    void destroyedBlockBecomesFloor() {
        context.getBlocks().stream()
                .filter(b -> b.getPosition().equals(new Position(4, 1)))
                .findFirst().orElseThrow()
                .setActive(false);

        assertEquals('.', symbolAt(4, 1));
    }

    @Test
    void drawsBombAndExplosionArea() {
        Player player = context.getPlayer();
        context.getBombs().add(new Bomb(new Position(2, 1), player, 1, 30) {
            @Override
            public BombType getType() {
                return BombType.NORMAL;
            }

            @Override
            public void tick(GameContext ctx) {
                // tidak dipakai di test
            }
        });
        context.getExplosions().add(new Explosion(new Position(3, 1), player, BombType.NORMAL, 1, 5));

        assertEquals('O', symbolAt(2, 1));
        assertEquals('*', symbolAt(3, 1));
    }

    @Test
    void statusShowsLivesBombScoreAndTime() {
        String status = renderer.renderStatus(context);

        assertTrue(status.contains("Lives: 3"), status);
        assertTrue(status.contains("Bomb: NORMAL"), status);
        assertTrue(status.contains("Score: 0"), status);
        assertTrue(status.contains("Time: 300"), status);
    }

    private char symbolAt(int x, int y) {
        return renderer.renderMap(context).split("\n")[y].charAt(x);
    }
}
