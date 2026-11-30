package nangorblast.model.map;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Random;
import java.util.Set;

import nangorblast.model.entity.Direction;
import nangorblast.model.entity.Position;

/**
 * B03 - Generator map acak untuk kawasan Green Garden (14 x 10).
 *
 * <p>Setiap map yang dihasilkan dijamin memenuhi seluruh aturan {@link MapValidator}:
 * tepi luar berupa Indestructible Block ('#'), memiliki tepat 1 Player ('P'), 5 Normal Enemy ('E'),
 * 1 Boss ('B'), 1 Exit ('X'), Reinforced Block ('R'), dan Destructible Block ('D'), serta memiliki
 * area aman awal di sekitar Player dan jalur penuh menuju seluruh target.
 */
public final class RandomMapGenerator {

    private static final int MAX_ATTEMPTS = 100;
    private static final int MIN_INTERIOR_WALLS = 10;
    private static final int MAX_INTERIOR_WALLS = 18;
    private static final int MIN_REINFORCED = 2;
    private static final int MAX_REINFORCED = 4;
    private static final int MIN_DESTRUCTIBLE = 9;
    private static final int MAX_DESTRUCTIBLE = 16;

    private static final char[] OPTIONAL_POWER_UPS = {
        GameMap.BOMB_UP,
        GameMap.FIRE_UP,
        GameMap.SPEED_UP,
        GameMap.HEART
    };

    private static final List<Position> CORNERS = List.of(
            new Position(1, 1),
            new Position(GameMap.WIDTH - 2, 1),
            new Position(1, GameMap.HEIGHT - 2),
            new Position(GameMap.WIDTH - 2, GameMap.HEIGHT - 2)
    );

    private final Random random;

    public RandomMapGenerator() {
        this(new Random());
    }

    public RandomMapGenerator(Random random) {
        this.random = Objects.requireNonNull(random, "random tidak boleh null");
    }

    /** Menghasilkan {@link GameMap} acak yang telah lolos {@link MapValidator#validate(GameMap)}. */
    public GameMap generate() {
        for (int attempt = 0; attempt < MAX_ATTEMPTS; attempt++) {
            MapDraft candidate = tryBuildCandidate();
            if (candidate != null && candidate.validate().isEmpty()) {
                return candidate.toGameMap();
            }
        }
        return fallbackMap();
    }

    /** Menghasilkan {@link MapDraft} acak yang valid untuk diedit lebih lanjut di Map Maker. */
    public MapDraft generateDraft() {
        return MapDraft.from(generate());
    }

    private MapDraft tryBuildCandidate() {
        MapDraft draft = MapDraft.blank();

        Position playerPos = CORNERS.get(random.nextInt(CORNERS.size()));
        Set<Position> playerSafeZone = computeSafeZone(playerPos);

        // 1. Tempatkan dinding permanen '#' di bagian dalam secara acak (menjaga konektivitas)
        int wallCount = MIN_INTERIOR_WALLS + random.nextInt(MAX_INTERIOR_WALLS - MIN_INTERIOR_WALLS + 1);
        List<Position> interior = interiorPositions();
        Collections.shuffle(interior, random);

        int placedWalls = 0;
        for (Position pos : interior) {
            if (placedWalls >= wallCount) {
                break;
            }
            if (playerSafeZone.contains(pos)) {
                continue;
            }
            draft.set(pos.x(), pos.y(), GameMap.INDESTRUCTIBLE);
            if (!allOpenTilesConnected(draft, playerPos)) {
                draft.set(pos.x(), pos.y(), GameMap.FLOOR);
            } else {
                placedWalls++;
            }
        }

        // 2. Kumpulkan seluruh tile interior yang masih kosong ('.') dan terjangkau dari playerPos
        Set<Position> reachable = MapValidator.findReachablePositions(draft.toGameMap(), playerPos);
        List<Position> open = new ArrayList<>();
        for (Position pos : interior) {
            if (draft.get(pos) == GameMap.FLOOR && reachable.contains(pos)) {
                open.add(pos);
            }
        }
        if (open.size() < 25) {
            return null;
        }

        // 3. Tempatkan Player 'P'
        draft.set(playerPos.x(), playerPos.y(), GameMap.PLAYER);
        open.remove(playerPos);

        // 4. Tempatkan Exit 'X' jauh dari Player
        Position exitPos = pickFarPosition(open, playerPos, 8);
        if (exitPos == null) {
            return null;
        }
        draft.set(exitPos.x(), exitPos.y(), GameMap.EXIT);
        open.remove(exitPos);

        // 5. Tempatkan Boss 'B' jauh dari Player
        Position bossPos = pickFarPosition(open, playerPos, 6);
        if (bossPos == null) {
            return null;
        }
        draft.set(bossPos.x(), bossPos.y(), GameMap.BOSS);
        open.remove(bossPos);

        // 6. Tempatkan 5 Normal Enemy 'E' di luar area aman awal Player
        List<Position> enemyCandidates = new ArrayList<>();
        for (Position pos : open) {
            if (pos.manhattanDistance(playerPos) >= 3) {
                enemyCandidates.add(pos);
            }
        }
        if (enemyCandidates.size() < MapValidator.REQUIRED_NORMAL_ENEMIES) {
            return null;
        }
        Collections.shuffle(enemyCandidates, random);
        for (int i = 0; i < MapValidator.REQUIRED_NORMAL_ENEMIES; i++) {
            Position enemyPos = enemyCandidates.get(i);
            draft.set(enemyPos.x(), enemyPos.y(), GameMap.NORMAL_ENEMY);
            open.remove(enemyPos);
        }

        // 7. Sisakan minimal 2 tetangga langsung Player sebagai lantai agar bisa menghindar bom
        Set<Position> reservedForPlayer = new HashSet<>();
        for (Direction dir : Direction.values()) {
            Position adj = playerPos.move(dir);
            if (open.contains(adj)) {
                reservedForPlayer.add(adj);
            }
        }

        List<Position> blockCandidates = new ArrayList<>();
        for (Position pos : open) {
            if (!reservedForPlayer.contains(pos)) {
                blockCandidates.add(pos);
            }
        }
        Collections.shuffle(blockCandidates, random);

        int idx = 0;
        int reinforcedCount = MIN_REINFORCED + random.nextInt(MAX_REINFORCED - MIN_REINFORCED + 1);
        for (int i = 0; i < reinforcedCount && idx < blockCandidates.size(); i++, idx++) {
            Position p = blockCandidates.get(idx);
            draft.set(p.x(), p.y(), GameMap.REINFORCED);
        }

        int destructibleCount = MIN_DESTRUCTIBLE + random.nextInt(MAX_DESTRUCTIBLE - MIN_DESTRUCTIBLE + 1);
        for (int i = 0; i < destructibleCount && idx < blockCandidates.size(); i++, idx++) {
            Position p = blockCandidates.get(idx);
            draft.set(p.x(), p.y(), GameMap.DESTRUCTIBLE);
        }

        // 8. Opsional 0..2 Power-Up langsung di lantai
        int floorPowerUps = random.nextInt(3);
        for (int i = 0; i < floorPowerUps && idx < blockCandidates.size(); i++, idx++) {
            Position p = blockCandidates.get(idx);
            char powerUp = OPTIONAL_POWER_UPS[random.nextInt(OPTIONAL_POWER_UPS.length)];
            draft.set(p.x(), p.y(), powerUp);
        }

        return draft;
    }

    /** Area 2 langkah di sekitar spawn Player agar awal permainan aman. */
    private static Set<Position> computeSafeZone(Position playerPos) {
        Set<Position> zone = new HashSet<>();
        zone.add(playerPos);
        for (Direction dir : Direction.values()) {
            Position one = playerPos.move(dir);
            if (isInterior(one)) {
                zone.add(one);
                Position two = one.move(dir);
                if (isInterior(two)) {
                    zone.add(two);
                }
            }
        }
        return zone;
    }

    private Position pickFarPosition(List<Position> candidates, Position origin, int minDistance) {
        List<Position> far = new ArrayList<>();
        for (Position pos : candidates) {
            if (pos.manhattanDistance(origin) >= minDistance) {
                far.add(pos);
            }
        }
        if (!far.isEmpty()) {
            return far.get(random.nextInt(far.size()));
        }
        if (candidates.isEmpty()) {
            return null;
        }
        return candidates.get(random.nextInt(candidates.size()));
    }

    private static boolean allOpenTilesConnected(MapDraft draft, Position start) {
        GameMap snapshot = draft.toGameMap();
        Set<Position> reachable = MapValidator.findReachablePositions(snapshot, start);
        for (int y = 1; y < GameMap.HEIGHT - 1; y++) {
            for (int x = 1; x < GameMap.WIDTH - 1; x++) {
                if (draft.get(x, y) != GameMap.INDESTRUCTIBLE && !reachable.contains(new Position(x, y))) {
                    return false;
                }
            }
        }
        return true;
    }

    private static List<Position> interiorPositions() {
        List<Position> positions = new ArrayList<>();
        for (int y = 1; y < GameMap.HEIGHT - 1; y++) {
            for (int x = 1; x < GameMap.WIDTH - 1; x++) {
                positions.add(new Position(x, y));
            }
        }
        return positions;
    }

    private static boolean isInterior(Position pos) {
        return pos.x() >= 1 && pos.x() < GameMap.WIDTH - 1
                && pos.y() >= 1 && pos.y() < GameMap.HEIGHT - 1;
    }

    /** Fallback deterministik jika seluruh percobaan acak gagal (secara praktis tidak pernah tercapai). */
    private static GameMap fallbackMap() {
        List<String> rows = List.of(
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
        try {
            GameMap map = new GameMap(rows);
            MapValidator.validate(map);
            return map;
        } catch (InvalidMapException e) {
            throw new IllegalStateException("Fallback random map tidak valid", e);
        }
    }
}
