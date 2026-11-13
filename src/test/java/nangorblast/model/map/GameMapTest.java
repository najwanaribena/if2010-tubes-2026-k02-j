package nangorblast.model.map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import nangorblast.model.entity.Position;

class GameMapTest {

    private static final Path MAP_A = Path.of("config", "maps", "map_a.txt");

    @Test
    void loadsSpawnsAndExitFromMapA() throws InvalidMapException {
        GameMap map = GameMap.load(MAP_A);

        assertEquals(new Position(1, 1), map.getPlayerSpawn());
        assertEquals(new Position(10, 7), map.getBossSpawn());
        assertEquals(new Position(12, 1), map.getExitPosition());
        assertEquals(List.of(
                new Position(9, 3),
                new Position(11, 5),
                new Position(2, 6),
                new Position(1, 8),
                new Position(12, 8)), map.getEnemySpawns());
    }

    @Test
    void readsInitialSymbols() throws InvalidMapException {
        GameMap map = GameMap.load(MAP_A);

        assertEquals('#', map.getInitialSymbol(new Position(0, 0)));
        assertEquals('D', map.getInitialSymbol(new Position(4, 1)));
        assertEquals('R', map.getInitialSymbol(new Position(4, 4)));
        assertEquals('.', map.getInitialSymbol(new Position(2, 1)));
    }

    @Test
    void rejectsWrongSize(@TempDir Path dir) throws IOException {
        Path file = dir.resolve("small.txt");
        Files.writeString(file, "#####\n#P.X#\n#####\n");

        assertThrows(InvalidMapException.class, () -> GameMap.load(file));
    }

    @Test
    void rejectsMissingFile() {
        assertThrows(InvalidMapException.class, () -> GameMap.load(Path.of("tidak-ada.txt")));
    }
}
