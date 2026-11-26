package nangorblast.model.game;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import nangorblast.model.block.Block;
import nangorblast.model.block.DestructibleBlock;
import nangorblast.model.enemy.Enemy;
import nangorblast.model.entity.Position;
import nangorblast.model.event.GameEvent;
import nangorblast.model.map.GameMap;
import nangorblast.model.map.InvalidMapException;
import nangorblast.model.powerup.PowerUpType;

class GameInitializerTest {

    private static final Path MAP_A = Path.of("config", "maps", "map_a.txt");
    private static final int TIMER = 300;

    private GameMap map;
    private GameContext context;
    private GameInitializer initializer;

    @BeforeEach
    void setUp() throws InvalidMapException {
        map = GameMap.load(MAP_A);
        context = new GameContext();
        initializer = new GameInitializer(TIMER);
    }

    @Test
    void initializeCreatesEntitiesFromMapA() throws Exception {
        initializer.initialize(context, map);

        assertInitialState();
        assertSame(map, context.getCurrentMap());
    }

    @Test
    void configuredTicksPerSecondReachesPlayersAndEnemies() throws Exception {
        new GameInitializer(TIMER, 20).initialize(context, map);

        context.getPlayers().forEach(player -> assertEquals(20, player.getTicksPerSecond()));
        context.getEnemies().forEach(enemy -> assertEquals(20, enemy.getTicksPerSecond()));
    }

    @Test
    void restartRestoresInitialState() throws Exception {
        initializer.initialize(context, map);

        context.setScore(700);
        context.setTimerSeconds(12);
        context.setGameState(GameState.PAUSED);
        context.getPlayer().setPosition(new Position(5, 5));
        context.getEnemies().remove(0);
        context.getBlocks().get(0).setActive(false);

        initializer.restart(context);

        assertInitialState();
    }

    /** BX6 - Tracker achievement mengulang state per game saat event ini diterima. */
    @Test
    void initializeAndRestartPublishGameStarted() throws Exception {
        List<GameState> statesSeen = new ArrayList<>();
        context.getEventBus().subscribe(GameEvent.GameStarted.class,
                e -> statesSeen.add(context.getGameState()));

        initializer.initialize(context, map);
        initializer.restart(context);

        assertEquals(List.of(GameState.PLAYING, GameState.PLAYING), statesSeen);
    }

    @Test
    void restartBeforeInitializeFails() {
        assertThrows(IllegalStateException.class, () -> initializer.restart(context));
    }

    @Test
    void unknownSymbolIsRejectedAndContextUntouched() throws InvalidMapException {
        List<String> rows = new ArrayList<>(readRows());
        rows.set(1, rows.get(1).replace('.', '?'));
        GameMap badMap = new GameMap(rows);

        assertThrows(InvalidMapException.class, () -> initializer.initialize(context, badMap));
        assertEquals(GameState.MENU, context.getGameState());
        assertTrue(context.getPlayers().isEmpty());
    }

    @Test
    void mapWithoutFloorRemoteDetonatorGuaranteesOneInDestructibleBlock() throws Exception {
        initializer.initialize(context, map);

        long guaranteedRemoteCount = context.getBlocks().stream()
                .filter(DestructibleBlock.class::isInstance)
                .map(DestructibleBlock.class::cast)
                .filter(db -> db.getGuaranteedDrop().orElse(null) == PowerUpType.REMOTE_DETONATOR)
                .count();

        assertEquals(1, guaranteedRemoteCount);
    }

    @Test
    void mapWithFloorRemoteDetonatorDoesNotDuplicateGuaranteedBlockDrop() throws Exception {
        List<String> rows = new ArrayList<>(readRows());
        rows.set(1, rows.get(1).replaceFirst("\\.", "r"));
        GameMap mapWithRemote = new GameMap(rows);

        initializer.initialize(context, mapWithRemote);

        long floorRemoteCount = context.getPowerUps().stream()
                .filter(pu -> pu.getType() == PowerUpType.REMOTE_DETONATOR)
                .count();
        long blockRemoteCount = context.getBlocks().stream()
                .filter(DestructibleBlock.class::isInstance)
                .map(DestructibleBlock.class::cast)
                .filter(db -> db.getGuaranteedDrop().orElse(null) == PowerUpType.REMOTE_DETONATOR)
                .count();

        assertEquals(1, floorRemoteCount);
        assertEquals(0, blockRemoteCount);
    }

    @Test
    void unplayableMapIsRejectedByValidatorAndContextUntouched() throws InvalidMapException {
        List<String> blockedExit = List.of(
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
        GameMap invalidMap = new GameMap(blockedExit);

        assertThrows(InvalidMapException.class, () -> initializer.initialize(context, invalidMap));
        assertEquals(GameState.MENU, context.getGameState());
        assertTrue(context.getPlayers().isEmpty());
    }

    @Test
    void spawnWithoutExactlyOneNormalEnemyIsRejectedAndContextUntouched() {
        EntityFactory droppingFactory = new EntityFactory() {
            @Override
            public Entities createAll(GameMap map) throws InvalidMapException {
                Entities entities = super.createAll(map);
                List<Enemy> enemies = new ArrayList<>(entities.enemies());
                enemies.remove(enemies.stream().filter(enemy -> !enemy.isBoss()).findFirst().orElseThrow());
                return new Entities(entities.players(), enemies, entities.blocks(), entities.powerUps());
            }
        };

        assertThrows(InvalidMapException.class,
                () -> new GameInitializer(droppingFactory, TIMER).initialize(context, map));
        assertEquals(GameState.MENU, context.getGameState());
        assertTrue(context.getPlayers().isEmpty());
    }

    private void assertInitialState() {
        assertEquals(1, context.getPlayers().size());
        assertEquals(new Position(1, 1), context.getPlayer().getPosition());
        assertEquals(3, context.getPlayer().getLives());

        List<Enemy> enemies = context.getEnemies();
        assertEquals(6, enemies.size());
        assertEquals(1, enemies.stream().filter(Enemy::isBoss).count());
        assertTrue(enemies.stream().allMatch(Enemy::isActive));

        assertEquals(countSymbols("#DR"), context.getBlocks().size());
        assertTrue(context.getBlocks().stream().allMatch(Block::isActive));

        assertTrue(context.getBombs().isEmpty());
        assertTrue(context.getExplosions().isEmpty());
        assertTrue(context.getPowerUps().isEmpty());
        assertEquals(0, context.getScore());
        assertEquals(TIMER, context.getTimerSeconds());
        assertEquals(GameState.PLAYING, context.getGameState());
    }

    private static long countSymbols(String symbols) {
        return readRows().stream()
                .flatMapToInt(String::chars)
                .filter(c -> symbols.indexOf(c) >= 0)
                .count();
    }

    private static List<String> readRows() {
        try {
            return Files.readAllLines(MAP_A).stream().filter(line -> !line.isBlank()).toList();
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }
}
