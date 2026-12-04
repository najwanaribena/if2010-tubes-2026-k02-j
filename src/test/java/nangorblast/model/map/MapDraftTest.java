package nangorblast.model.map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;

import org.junit.jupiter.api.Test;

import nangorblast.model.entity.Position;

/** Pengujian unit untuk B03 - {@link MapDraft}. */
class MapDraftTest {

    private static final Path MAP_A = Path.of("config", "maps", "map_a.txt");

    @Test
    void blankDraftHasBorderWallsAndOpenInterior() {
        MapDraft draft = MapDraft.blank();

        assertEquals(GameMap.INDESTRUCTIBLE, draft.get(0, 0));
        assertEquals(GameMap.INDESTRUCTIBLE, draft.get(GameMap.WIDTH - 1, GameMap.HEIGHT - 1));
        assertEquals(GameMap.FLOOR, draft.get(1, 1));
        assertEquals(GameMap.FLOOR, draft.get(new Position(6, 5)));
        assertEquals(44, draft.count(GameMap.INDESTRUCTIBLE));
        assertTrue(draft.validate().isPresent());
    }

    @Test
    void fromCopiesExistingMapWithoutMutatingOriginal() throws InvalidMapException {
        GameMap original = GameMap.load(MAP_A);
        MapDraft draft = MapDraft.from(original);

        assertTrue(draft.validate().isEmpty());
        draft.set(2, 1, GameMap.DESTRUCTIBLE);

        assertEquals(GameMap.DESTRUCTIBLE, draft.get(2, 1));
        assertEquals(GameMap.FLOOR, original.getInitialSymbol(2, 1));
    }

    @Test
    void placeMovesSingletonEntitiesAutomatically() {
        MapDraft draft = MapDraft.blank();

        draft.place(1, 1, GameMap.PLAYER);
        draft.place(3, 3, GameMap.PLAYER);
        assertEquals(1, draft.count(GameMap.PLAYER));
        assertEquals(GameMap.FLOOR, draft.get(1, 1));
        assertEquals(GameMap.PLAYER, draft.get(3, 3));

        draft.place(5, 5, GameMap.BOSS);
        draft.place(8, 6, GameMap.BOSS);
        assertEquals(1, draft.count(GameMap.BOSS));
        assertEquals(GameMap.FLOOR, draft.get(5, 5));

        draft.place(12, 1, GameMap.EXIT);
        draft.place(12, 8, GameMap.EXIT);
        assertEquals(1, draft.count(GameMap.EXIT));
        assertEquals(GameMap.FLOOR, draft.get(12, 1));

        // Enemy dan Power-Up boleh lebih dari satu
        draft.place(2, 2, GameMap.NORMAL_ENEMY);
        draft.place(4, 2, GameMap.NORMAL_ENEMY);
        assertEquals(2, draft.count(GameMap.NORMAL_ENEMY));
    }

    @Test
    void rejectsOutOfBoundsAndInvalidSymbols() {
        MapDraft draft = MapDraft.blank();

        assertThrows(IllegalArgumentException.class, () -> draft.set(-1, 0, GameMap.FLOOR));
        assertThrows(IllegalArgumentException.class, () -> draft.set(GameMap.WIDTH, 0, GameMap.FLOOR));
        assertThrows(IllegalArgumentException.class, () -> draft.set(1, 1, 'W'));
        assertThrows(IllegalArgumentException.class, () -> draft.place(1, 1, '?'));
    }

    @Test
    void buildValidatedEnforcesMapValidatorRules() throws InvalidMapException {
        GameMap base = GameMap.load(MAP_A);
        MapDraft draft = MapDraft.from(base);

        // Menambahkan Power-Up di lantai tetap valid
        draft.place(2, 1, GameMap.BOMB_UP);
        GameMap built = draft.buildValidated();
        assertEquals(GameMap.BOMB_UP, built.getInitialSymbol(2, 1));

        // Menghapus Boss membuat validasi gagal
        draft.place(10, 7, GameMap.FLOOR);
        assertTrue(draft.validate().isPresent());
        assertThrows(InvalidMapException.class, draft::buildValidated);
    }
}
