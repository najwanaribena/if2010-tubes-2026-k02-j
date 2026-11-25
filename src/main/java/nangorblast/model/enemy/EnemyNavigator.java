package nangorblast.model.enemy;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Queue;
import java.util.Set;
import java.util.function.Predicate;

import nangorblast.model.block.Block;
import nangorblast.model.bomb.Bomb;
import nangorblast.model.entity.Direction;
import nangorblast.model.entity.Position;
import nangorblast.model.game.GameContext;
import nangorblast.model.map.GameMap;

/**
 * Utilitas navigasi grid untuk enemy: cek tile yang bisa dilalui dan pencarian jalur BFS.
 *
 * <p>Semua method dipanggil dari dalam tick() sehingga write lock GameContext sudah dipegang.
 */
public final class EnemyNavigator {

    private EnemyNavigator() {
    }

    /**
     * Tile yang sedang tidak bisa dimasuki {@code self}: block aktif, bomb aktif, dan enemy lain.
     * Player sengaja TIDAK dimasukkan, supaya jalur menuju player tetap bisa dicari;
     * langkah ke tile player diperlakukan sebagai kontak (lihat {@link Enemy#tryStep}).
     */
    public static Set<Position> obstacles(GameContext context, Enemy self) {
        Set<Position> blocked = new HashSet<>();
        for (Block block : context.getBlocks()) {
            if (block.blocksMovement()) {
                blocked.add(block.getPosition());
            }
        }
        for (Bomb bomb : context.getBombs()) {
            if (bomb.isActive()) {
                blocked.add(bomb.getPosition());
            }
        }
        for (Enemy enemy : context.getEnemies()) {
            if (enemy != self && enemy.isActive()) {
                blocked.add(enemy.getPosition());
            }
        }
        return blocked;
    }

    /** Predikat "tile bisa dilalui" berdasarkan kondisi map saat ini. */
    public static Predicate<Position> passable(GameContext context, Enemy self) {
        Set<Position> blocked = obstacles(context, self);
        return pos -> isInside(pos) && !blocked.contains(pos);
    }

    /** Tile layout awal yang bukan block ('#', 'D', 'R'). Dipakai untuk menyusun jalur patrol. */
    public static boolean isStaticWalkable(GameMap map, Position pos) {
        return map != null && map.isInside(pos) && GameMap.isWalkableSymbol(map.getInitialSymbol(pos));
    }

    public static boolean isInside(Position pos) {
        return pos.x() >= 0 && pos.x() < GameMap.WIDTH && pos.y() >= 0 && pos.y() < GameMap.HEIGHT;
    }

    /**
     * Mencari langkah pertama dari jalur terpendek (BFS) dari {@code from} menuju tile yang
     * memenuhi {@code goal}. Tile tujuan boleh tidak passable (misalnya tile player).
     *
     * @return tile tetangga yang harus dituju, atau kosong jika tidak ada jalur
     */
    public static Optional<Position> nextStepTowards(Position from, Predicate<Position> goal,
                                                     Predicate<Position> passable) {
        if (goal.test(from)) {
            return Optional.empty();
        }
        Map<Position, Position> cameFrom = new HashMap<>();
        Queue<Position> queue = new ArrayDeque<>();
        cameFrom.put(from, from);
        queue.add(from);

        while (!queue.isEmpty()) {
            Position current = queue.poll();
            for (Direction dir : Direction.values()) {
                Position next = current.move(dir);
                if (cameFrom.containsKey(next) || !isInside(next)) {
                    continue;
                }
                boolean isGoal = goal.test(next);
                if (!isGoal && !passable.test(next)) {
                    continue;
                }
                cameFrom.put(next, current);
                if (isGoal) {
                    return Optional.of(firstStep(cameFrom, from, next));
                }
                queue.add(next);
            }
        }
        return Optional.empty();
    }

    private static Position firstStep(Map<Position, Position> cameFrom, Position start, Position end) {
        Position step = end;
        while (!cameFrom.get(step).equals(start)) {
            step = cameFrom.get(step);
        }
        return step;
    }
}
