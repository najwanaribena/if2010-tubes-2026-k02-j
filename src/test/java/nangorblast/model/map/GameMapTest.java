package nangorblast.model.map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import nangorblast.model.entity.Position;

/**
 * Pengujian unit untuk F07 - Map (Green Garden).
 */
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
    void verifiesSymbolClassificationMethods() {
        assertTrue(GameMap.isBlockSymbol('#'));
        assertTrue(GameMap.isBlockSymbol('D'));
        assertTrue(GameMap.isBlockSymbol('R'));
        assertFalse(GameMap.isBlockSymbol('.'));
        assertFalse(GameMap.isBlockSymbol('P'));

        assertTrue(GameMap.isDestructibleSymbol('D'));
        assertTrue(GameMap.isDestructibleSymbol('R'));
        assertFalse(GameMap.isDestructibleSymbol('#'));

        assertTrue(GameMap.isWalkableSymbol('.'));
        assertTrue(GameMap.isWalkableSymbol('P'));
        assertTrue(GameMap.isWalkableSymbol('E'));
        assertTrue(GameMap.isWalkableSymbol('B'));
        assertTrue(GameMap.isWalkableSymbol('X'));
        assertTrue(GameMap.isWalkableSymbol('+'));
        assertFalse(GameMap.isWalkableSymbol('#'));
        assertFalse(GameMap.isWalkableSymbol('D'));
        assertFalse(GameMap.isWalkableSymbol('R'));
        assertFalse(GameMap.isWalkableSymbol('?'));
        assertFalse(GameMap.isWalkableSymbol('W'));
        assertFalse(GameMap.isWalkableSymbol('*'));
        assertFalse(GameMap.isWalkableSymbol('!'));

        assertTrue(GameMap.isValidInitialSymbol('#'));
        assertTrue(GameMap.isValidInitialSymbol('D'));
        assertTrue(GameMap.isValidInitialSymbol('R'));
        assertTrue(GameMap.isValidInitialSymbol('.'));
        assertTrue(GameMap.isValidInitialSymbol('r'));
        assertFalse(GameMap.isValidInitialSymbol('?'));
        assertFalse(GameMap.isValidInitialSymbol('W'));
    }

    @Test
    void rejectsUnknownSymbolsForPassabilityAndBombTraversability() throws InvalidMapException {
        List<String> rows = List.of(
                "##############",
                "#P?W........X#",
                "#............#",
                "#............#",
                "#....E..E....#",
                "#....E..E....#",
                "#....E..B....#",
                "#............#",
                "#............#",
                "##############"
        );
        GameMap map = new GameMap(rows);

        assertFalse(map.isPassableInitial(new Position(2, 1)));
        assertFalse(map.isTraversableWithBomb(new Position(2, 1)));
        assertFalse(map.isPassableInitial(new Position(3, 1)));
        assertFalse(map.isTraversableWithBomb(new Position(3, 1)));
    }

    @Test
    void verifiesTilePassabilityAndBombTraversability() throws InvalidMapException {
        GameMap map = GameMap.load(MAP_A);

        // (0,0) adalah Indestructible Block '#'
        assertFalse(map.isPassableInitial(new Position(0, 0)));
        assertFalse(map.isTraversableWithBomb(new Position(0, 0)));

        // (2,1) adalah Walkable Space '.'
        assertTrue(map.isPassableInitial(new Position(2, 1)));
        assertTrue(map.isTraversableWithBomb(new Position(2, 1)));

        // (4,1) adalah Destructible Block 'D'
        assertFalse(map.isPassableInitial(new Position(4, 1)));
        assertTrue(map.isTraversableWithBomb(new Position(4, 1)));

        // (4,4) adalah Reinforced Block 'R'
        assertFalse(map.isPassableInitial(new Position(4, 4)));
        assertTrue(map.isTraversableWithBomb(new Position(4, 4)));

        // Di luar batas map
        assertFalse(map.isPassableInitial(new Position(-1, 0)));
        assertFalse(map.isTraversableWithBomb(new Position(14, 10)));
    }

    @Test
    void countsSymbolsCorrectlyOnMapA() throws InvalidMapException {
        GameMap map = GameMap.load(MAP_A);

        assertEquals(1, map.countSymbols('P'));
        assertEquals(5, map.countSymbols('E'));
        assertEquals(1, map.countSymbols('B'));
        assertEquals(1, map.countSymbols('X'));
        assertEquals(2, map.countSymbols('R'));
        assertTrue(map.countSymbols('D') > 0);
        assertTrue(map.countSymbols('#') > 0);
    }

    @Test
    void layoutCopyIsDefensive() throws InvalidMapException {
        GameMap map = GameMap.load(MAP_A);
        char[][] copy = map.getLayoutCopy();

        assertNotNull(copy);
        assertEquals(GameMap.HEIGHT, copy.length);
        assertEquals(GameMap.WIDTH, copy[0].length);

        // Modifikasi copy tidak boleh merusak map asli
        copy[0][0] = 'Z';
        assertEquals('#', map.getInitialSymbol(new Position(0, 0)));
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
