package nangorblast.model.game;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Map;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import nangorblast.model.entity.Position;
import nangorblast.model.map.CustomMapStore;
import nangorblast.model.map.GameMap;
import nangorblast.model.map.InvalidMapException;
import nangorblast.model.map.MapDraft;
import nangorblast.model.powerup.PowerUp;
import nangorblast.model.powerup.PowerUpType;

/** BX1 &amp; B03 - Power-Up tambahan bisa ditaruh di map custom lewat Map Maker. */
class BonusPowerUpMapTest {

    private static final Path MAP_A = Path.of("config", "maps", "map_a.txt");

    @Test
    void customMapWithBonusSymbolsSpawnsBonusPowerUps(@TempDir Path dir)
            throws InvalidMapException, IOException {
        MapDraft draft = MapDraft.from(GameMap.load(MAP_A));
        draft.place(2, 1, GameMap.SHIELD);
        draft.place(3, 1, GameMap.PIERCE_BOMB);
        draft.place(5, 1, GameMap.DOUBLE_BOMB);
        draft.place(6, 1, GameMap.DIAGONAL_BLAST);

        // simpan lalu muat ulang supaya format file juga teruji
        CustomMapStore store = new CustomMapStore(dir);
        store.save("BONUS", draft.buildValidated());
        GameMap map = store.load("BONUS");

        GameContext context = new GameContext();
        new GameInitializer(300).initialize(context, map);

        Map<Position, PowerUpType> spawned = context.getPowerUps().stream()
                .collect(Collectors.toMap(PowerUp::getPosition, PowerUp::getType));
        assertEquals(PowerUpType.SHIELD, spawned.get(new Position(2, 1)));
        assertEquals(PowerUpType.PIERCE_BOMB, spawned.get(new Position(3, 1)));
        assertEquals(PowerUpType.DOUBLE_BOMB, spawned.get(new Position(5, 1)));
        assertEquals(PowerUpType.DIAGONAL_BLAST, spawned.get(new Position(6, 1)));
    }
}
