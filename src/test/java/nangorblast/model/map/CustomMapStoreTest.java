package nangorblast.model.map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Pengujian unit untuk B03 - {@link CustomMapStore}. */
class CustomMapStoreTest {

    private static final Path MAP_A = Path.of("config", "maps", "map_a.txt");

    @Test
    void savesListsLoadsAndDeletesValidMaps(@TempDir Path dir) throws InvalidMapException, IOException {
        CustomMapStore store = new CustomMapStore(dir.resolve("custom"));
        assertTrue(store.list().isEmpty());

        GameMap base = GameMap.load(MAP_A);
        MapDraft customDraft = MapDraft.from(base);
        customDraft.place(2, 1, GameMap.FIRE_UP);

        CustomMapStore.SavedMap saved = store.save("Arena Baru", customDraft.buildValidated());
        assertEquals("Arena_Baru", saved.name());
        assertTrue(Files.isRegularFile(saved.path()));

        store.save("alpha", base);
        assertEquals(List.of("alpha", "Arena_Baru"), store.listNames());

        GameMap loaded = store.load("Arena_Baru");
        assertEquals(GameMap.FIRE_UP, loaded.getInitialSymbol(2, 1));

        assertTrue(store.delete("Arena_Baru"));
        assertFalse(store.delete("Arena_Baru"));
        assertEquals(List.of("alpha"), store.listNames());
    }

    @Test
    void refusesToSaveInvalidMap(@TempDir Path dir) {
        CustomMapStore store = new CustomMapStore(dir);
        GameMap invalid = MapDraft.blank().toGameMap();

        assertThrows(InvalidMapException.class, () -> store.save("broken", invalid));
        assertTrue(store.list().isEmpty());
    }

    @Test
    void normalizesAndRejectsUnsafeNames() throws InvalidMapException {
        assertEquals("my_map_1", CustomMapStore.normalizeName("  my map 1.txt  "));
        assertEquals("ARENA-2", CustomMapStore.normalizeName("ARENA-2"));

        assertThrows(InvalidMapException.class, () -> CustomMapStore.normalizeName(""));
        assertThrows(InvalidMapException.class, () -> CustomMapStore.normalizeName("   "));
        assertThrows(InvalidMapException.class, () -> CustomMapStore.normalizeName("../hack"));
        assertThrows(InvalidMapException.class, () -> CustomMapStore.normalizeName("a/b"));
        assertThrows(InvalidMapException.class, () -> CustomMapStore.normalizeName("nama*aneh"));
        assertThrows(InvalidMapException.class,
                () -> CustomMapStore.normalizeName("abcdefghijklmnopqrstuvwxyz"));
    }

    @Test
    void rejectsMissingOrCorruptedFileOnLoad(@TempDir Path dir) throws IOException {
        CustomMapStore store = new CustomMapStore(dir);
        assertThrows(InvalidMapException.class, () -> store.load("tidak_ada"));

        Files.writeString(dir.resolve("rusak.txt"), "###\n#P#\n###\n");
        assertThrows(InvalidMapException.class, () -> store.load("rusak"));
    }
}
