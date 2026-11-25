package nangorblast.model.map;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import nangorblast.model.block.DestructibleBlock;
import nangorblast.model.entity.Position;
import nangorblast.model.game.EntityFactory;
import nangorblast.model.powerup.PowerUpType;

/**
 * Pengujian unit untuk F00.3 - Validasi Map.
 */
class MapValidatorTest {

    private static final Path MAP_A = Path.of("config", "maps", "map_a.txt");

    @Test
    void validMapAPassesValidation() throws InvalidMapException {
        GameMap map = GameMap.load(MAP_A);
        assertDoesNotThrow(map::validate);
        assertDoesNotThrow(() -> MapValidator.validate(map));
    }

    @Test
    void rejectsNullMapAndInvalidDimensions() {
        assertThrows(InvalidMapException.class, () -> MapValidator.validate(null));
        assertThrows(InvalidMapException.class, () -> new GameMap(null));

        List<String> nineRows = validBaseRows().subList(0, 9);
        assertThrows(InvalidMapException.class, () -> new GameMap(nineRows));

        List<String> shortRow = new ArrayList<>(validBaseRows());
        shortRow.set(1, shortRow.get(1).substring(0, 13));
        assertThrows(InvalidMapException.class, () -> new GameMap(shortRow));
    }

    @Test
    void rejectsUnknownOrForeignMapSymbols(@TempDir Path dir) throws InvalidMapException, IOException {
        List<String> withQuestion = new ArrayList<>(validBaseRows());
        withQuestion.set(1, withQuestion.get(1).replaceFirst("\\.", "?"));
        GameMap unknownSymbolMap = new GameMap(withQuestion);
        assertThrows(InvalidMapException.class, unknownSymbolMap::validate);

        List<String> withWater = new ArrayList<>(validBaseRows());
        withWater.set(1, withWater.get(1).replaceFirst("\\.", "W"));
        Path invalidFile = dir.resolve("invalid_symbol.txt");
        Files.write(invalidFile, withWater);
        assertThrows(InvalidMapException.class, () -> GameMap.load(invalidFile));
    }

    @Test
    void rejectsMissingOrDuplicatePlayerSpawn() throws InvalidMapException {
        List<String> noPlayer = new ArrayList<>(validBaseRows());
        noPlayer.set(1, noPlayer.get(1).replace('P', '.'));
        assertThrows(InvalidMapException.class, () -> MapValidator.validate(new GameMap(noPlayer)));

        List<String> twoPlayers = new ArrayList<>(validBaseRows());
        twoPlayers.set(1, twoPlayers.get(1).replaceFirst("\\.", "P"));
        assertThrows(InvalidMapException.class, () -> MapValidator.validate(new GameMap(twoPlayers)));
    }

    @Test
    void rejectsWrongNormalEnemyCount() throws InvalidMapException {
        List<String> fourEnemies = new ArrayList<>(validBaseRows());
        fourEnemies.set(3, fourEnemies.get(3).replaceFirst("E", "."));
        assertThrows(InvalidMapException.class, () -> MapValidator.validate(new GameMap(fourEnemies)));

        List<String> sixEnemies = new ArrayList<>(validBaseRows());
        sixEnemies.set(1, sixEnemies.get(1).replaceFirst("\\.", "E"));
        assertThrows(InvalidMapException.class, () -> MapValidator.validate(new GameMap(sixEnemies)));
    }

    @Test
    void rejectsMissingOrDuplicateBoss() throws InvalidMapException {
        List<String> noBoss = new ArrayList<>(validBaseRows());
        noBoss.set(7, noBoss.get(7).replace('B', '.'));
        assertThrows(InvalidMapException.class, () -> MapValidator.validate(new GameMap(noBoss)));

        List<String> twoBosses = new ArrayList<>(validBaseRows());
        twoBosses.set(1, twoBosses.get(1).replaceFirst("\\.", "B"));
        assertThrows(InvalidMapException.class, () -> MapValidator.validate(new GameMap(twoBosses)));
    }

    @Test
    void rejectsMissingOrDuplicateExit() throws InvalidMapException {
        List<String> noExit = new ArrayList<>(validBaseRows());
        noExit.set(1, noExit.get(1).replace('X', '.'));
        assertThrows(InvalidMapException.class, () -> MapValidator.validate(new GameMap(noExit)));

        List<String> twoExits = new ArrayList<>(validBaseRows());
        twoExits.set(1, twoExits.get(1).replaceFirst("\\.", "X"));
        assertThrows(InvalidMapException.class, () -> MapValidator.validate(new GameMap(twoExits)));
    }

    @Test
    void rejectsMapWithoutRequiredBlocks() throws InvalidMapException {
        List<String> noIndestructible = List.of(
                "..............",
                ".P..D...D...X.",
                "..........D...",
                ".........E....",
                ".D..R...R.....",
                "...........E..",
                "..E.D.........",
                "..........B...",
                ".E....D.....E.",
                ".............."
        );
        assertThrows(InvalidMapException.class, () -> MapValidator.validate(new GameMap(noIndestructible)));

        List<String> noDestructible = validBaseRows().stream()
                .map(row -> row.replace('D', '.'))
                .toList();
        assertThrows(InvalidMapException.class, () -> MapValidator.validate(new GameMap(noDestructible)));
    }

    @Test
    void rejectsUnreachableBoss() throws InvalidMapException {
        List<String> boxedBoss = List.of(
                "##############",
                "#P..D...D...X#",
                "#............#",
                "#........E...#",
                "#D..R...R....#",
                "#..........E.#",
                "#.E......###.#",
                "#........#B#.#",
                "#E.......###E#",
                "##############"
        );
        assertThrows(InvalidMapException.class, () -> MapValidator.validate(new GameMap(boxedBoss)));
    }

    @Test
    void rejectsUnreachableExit() throws InvalidMapException {
        List<String> boxedExit = List.of(
                "##############",
                "#P..D...D..#X#",
                "#.#.###.#.D###",
                "#.#...#..E##.#",
                "#D..R...R....#",
                "###.###.###E.#",
                "#.E.D...#....#",
                "#.###.#...B..#",
                "#E....D.....E#",
                "##############"
        );
        InvalidMapException e = assertThrows(InvalidMapException.class,
                () -> MapValidator.validate(new GameMap(boxedExit)));
        assertTrue(e.getMessage().endsWith("kolom 13, baris 2"), e.getMessage());
    }

    @Test
    void rejectsUnreachableNormalEnemy() throws InvalidMapException {
        List<String> boxedEnemy = List.of(
                "##############",
                "#P..D...D...X#",
                "#.#.###.#.D..#",
                "#.#...#..E##.#",
                "#D..R...R....#",
                "###.###.###E.#",
                "#.E.D...#....#",
                "#.###.#...B.##",
                "#E....D....#E#",
                "##############"
        );
        assertThrows(InvalidMapException.class, () -> MapValidator.validate(new GameMap(boxedEnemy)));
    }

    @Test
    void acceptsMapRequiringBombThroughDestructibleAndReinforcedBlocks() throws InvalidMapException {
        List<String> gatedByBlocks = List.of(
                "##############",
                "#P...#......X#",
                "#....#.......#",
                "#..E.#...E...#",
                "#....D...E...#",
                "#....#.......#",
                "#..E.#.......#",
                "#....R...B...#",
                "#E...#.......#",
                "##############"
        );
        GameMap map = new GameMap(gatedByBlocks);
        assertDoesNotThrow(() -> MapValidator.validate(map));

        Set<Position> reachable = MapValidator.findReachablePositions(map, map.getPlayerSpawn());
        assertTrue(reachable.contains(map.getBossSpawn()));
        assertTrue(reachable.contains(map.getExitPosition()));
    }

    @Test
    void rejectsMapWhenOnlyDestructibleBlockIsUnreachableAndNoFloorRemoteDetonator()
            throws InvalidMapException {
        List<String> unreachableRemoteSource = List.of(
                "##############",
                "#P..........X#",
                "#............#",
                "#........E...#",
                "#...R...R....#",
                "#..........E.#",
                "#.E......###.#",
                "#...B....#D#.#",
                "#E.......###E#",
                "##############"
        );
        assertThrows(InvalidMapException.class,
                () -> MapValidator.validate(new GameMap(unreachableRemoteSource)));
    }

    @Test
    void entityFactoryPlacesGuaranteedRemoteDetonatorInReachableDestructibleBlock()
            throws InvalidMapException {
        List<String> mixedDestructibles = List.of(
                "##############",
                "#P..D.......X#",
                "#............#",
                "#........E...#",
                "#...R...R....#",
                "#..........E.#",
                "#.E......###.#",
                "#...B....#D#.#",
                "#E.......###E#",
                "##############"
        );
        GameMap map = new GameMap(mixedDestructibles);
        MapValidator.validate(map);

        Position reachableDestructible = new Position(4, 1);
        for (int seed = 0; seed < 10; seed++) {
            EntityFactory factory = new EntityFactory(new Random(seed));
            EntityFactory.Entities entities = factory.createAll(map);

            List<DestructibleBlock> guaranteed = entities.blocks().stream()
                    .filter(DestructibleBlock.class::isInstance)
                    .map(DestructibleBlock.class::cast)
                    .filter(db -> db.getGuaranteedDrop().orElse(null) == PowerUpType.REMOTE_DETONATOR)
                    .toList();

            assertEquals(1, guaranteed.size());
            assertEquals(reachableDestructible, guaranteed.get(0).getPosition());
        }
    }

    private static List<String> validBaseRows() {
        return List.of(
                "##############",
                "#P..D...D...X#",
                "#.#.###.#.D..#",
                "#.#...#..E##.#",
                "#D..R...R....#",
                "###.###.###E.#",
                "#.E.D...#....#",
                "#.###.#...B..#",
                "#E....D.....E#",
                "##############"
        );
    }
}
