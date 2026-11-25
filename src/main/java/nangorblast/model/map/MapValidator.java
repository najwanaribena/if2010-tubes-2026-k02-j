package nangorblast.model.map;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.List;
import java.util.Queue;
import java.util.Set;

import nangorblast.model.entity.Direction;
import nangorblast.model.entity.Position;

/**
 * F00.3 - Validasi Map sebelum permainan dimulai.
 *
 * <p>Aturan yang divalidasi untuk kawasan Green Garden (F07.3.1):
 * <ol>
 *   <li>Ukuran grid tepat 14 x 10 tile.</li>
 *   <li>Hanya menggunakan simbol resmi Green Garden (F07.2).</li>
 *   <li>Tepat 1 Player ('P'), 5 Normal Enemy ('E'), 1 Boss ('B'), dan 1 Exit ('X'),
 *       serta memiliki Indestructible Block ('#') dan Destructible Block ('D').</li>
 *   <li>Seluruh titik spawn dan pintu keluar berada pada tile yang dapat dilalui dan tidak saling menempati.</li>
 *   <li>Player memiliki jalur menuju Boss, seluruh Normal Enemy, pintu keluar, dan sumber Remote Detonator,
 *       dengan memperhitungkan penghancuran Destructible Block ('D') maupun Reinforced Block ('R').
 *       Reinforced Block dianggap bisa dilalui karena Pumped Bomb tersedia sejak awal (F02.2.2),
 *       dan Green Garden tidak punya mekanisme lingkungan lain (F07.3.1).</li>
 * </ol>
 *
 * <p>Poin 3 (setiap spawn 'E' menghasilkan tepat satu Normal Enemy) dicek oleh
 * {@code GameInitializer} setelah entitas dibuat. Posisi pada pesan kesalahan ditulis
 * sebagai kolom dan baris mulai dari 1, sama seperti pada file map.
 */
public final class MapValidator {

    public static final int REQUIRED_PLAYERS = 1;
    public static final int REQUIRED_NORMAL_ENEMIES = 5;
    public static final int REQUIRED_BOSSES = 1;
    public static final int REQUIRED_EXITS = 1;

    private MapValidator() {
    }

    /**
     * Memvalidasi keseluruhan aturan F00.3 pada {@code map}.
     *
     * @throws InvalidMapException jika map tidak memenuhi salah satu aturan validasi
     */
    public static void validate(GameMap map) throws InvalidMapException {
        if (map == null) {
            throw new InvalidMapException("Map tidak boleh null");
        }
        validateSymbols(map);
        validateEntityCounts(map);
        validateSpawnPositions(map);
        validateReachability(map);
    }

    /**
     * Mencari seluruh posisi yang dapat dijangkau dari {@code start} dengan memperhitungkan
     * kemampuan menghancurkan Destructible ('D') dan Reinforced Block ('R') menggunakan bom.
     */
    public static Set<Position> findReachablePositions(GameMap map, Position start) {
        Set<Position> visited = new HashSet<>();
        if (map == null || start == null || !map.isTraversableWithBomb(start)) {
            return visited;
        }

        Queue<Position> queue = new ArrayDeque<>();
        visited.add(start);
        queue.add(start);

        while (!queue.isEmpty()) {
            Position current = queue.poll();
            for (Direction dir : Direction.values()) {
                Position next = current.move(dir);
                if (map.isTraversableWithBomb(next) && visited.add(next)) {
                    queue.add(next);
                }
            }
        }
        return visited;
    }

    private static void validateSymbols(GameMap map) throws InvalidMapException {
        for (int y = 0; y < GameMap.HEIGHT; y++) {
            for (int x = 0; x < GameMap.WIDTH; x++) {
                char symbol = map.getInitialSymbol(x, y);
                if (!GameMap.isValidInitialSymbol(symbol)) {
                    throw new InvalidMapException(
                            "Simbol tidak dikenal '" + symbol + "' pada kolom " + (x + 1) + ", baris " + (y + 1));
                }
            }
        }
    }

    private static void validateEntityCounts(GameMap map) throws InvalidMapException {
        requireExactCount(map, GameMap.PLAYER, REQUIRED_PLAYERS, "titik spawn Player ('P')");
        requireExactCount(map, GameMap.NORMAL_ENEMY, REQUIRED_NORMAL_ENEMIES, "titik spawn Normal Enemy ('E')");
        requireExactCount(map, GameMap.BOSS, REQUIRED_BOSSES, "titik spawn Boss ('B')");
        requireExactCount(map, GameMap.EXIT, REQUIRED_EXITS, "pintu keluar ('X')");

        if (map.countSymbols(GameMap.INDESTRUCTIBLE) < 1) {
            throw new InvalidMapException("Map harus memiliki minimal 1 Indestructible Block ('#')");
        }
        if (map.countSymbols(GameMap.DESTRUCTIBLE) < 1) {
            throw new InvalidMapException("Map harus memiliki minimal 1 Destructible Block ('D')");
        }
    }

    private static void requireExactCount(GameMap map, char symbol, int expected, String label)
            throws InvalidMapException {
        int actual = map.countSymbols(symbol);
        if (actual != expected) {
            throw new InvalidMapException(
                    "Map harus memiliki tepat " + expected + " " + label + ", ditemukan " + actual);
        }
    }

    private static void validateSpawnPositions(GameMap map) throws InvalidMapException {
        Position player = map.getPlayerSpawn();
        Position boss = map.getBossSpawn();
        Position exit = map.getExitPosition();
        List<Position> enemies = map.getEnemySpawns();

        Set<Position> occupied = new HashSet<>();
        checkSpawn(map, player, "Player", occupied);
        checkSpawn(map, boss, "Boss", occupied);
        checkSpawn(map, exit, "Exit", occupied);
        for (Position enemy : enemies) {
            checkSpawn(map, enemy, "Normal Enemy", occupied);
        }
    }

    private static void checkSpawn(GameMap map, Position pos, String label, Set<Position> occupied)
            throws InvalidMapException {
        if (pos == null || !map.isPassableInitial(pos)) {
            throw new InvalidMapException("Posisi " + label + " tidak valid atau tidak dapat dilalui: " + describe(pos));
        }
        if (!occupied.add(pos)) {
            throw new InvalidMapException("Posisi spawn saling menempati di " + describe(pos));
        }
    }

    private static void validateReachability(GameMap map) throws InvalidMapException {
        Position player = map.getPlayerSpawn();
        Set<Position> reachable = findReachablePositions(map, player);

        Position boss = map.getBossSpawn();
        if (!reachable.contains(boss)) {
            throw new InvalidMapException("Player tidak memiliki jalur untuk mencapai Boss pada " + describe(boss));
        }

        Position exit = map.getExitPosition();
        if (!reachable.contains(exit)) {
            throw new InvalidMapException(
                    "Player tidak memiliki jalur untuk mencapai pintu keluar pada " + describe(exit));
        }

        for (Position enemy : map.getEnemySpawns()) {
            if (!reachable.contains(enemy)) {
                throw new InvalidMapException(
                        "Player tidak memiliki jalur untuk mencapai Normal Enemy pada " + describe(enemy));
            }
        }

        boolean remoteReachable = map.findAll(GameMap.REMOTE_DETONATOR).stream().anyMatch(reachable::contains)
                || map.findAll(GameMap.DESTRUCTIBLE).stream().anyMatch(reachable::contains);
        if (!remoteReachable) {
            throw new InvalidMapException(
                    "Player tidak memiliki jalur untuk memperoleh Remote Detonator (F06.3.9)");
        }
    }

    /** Posisi dalam format yang sama dengan file map: kolom dan baris mulai dari 1. */
    static String describe(Position pos) {
        return pos == null ? "(tidak ada)" : "kolom " + (pos.x() + 1) + ", baris " + (pos.y() + 1);
    }
}
