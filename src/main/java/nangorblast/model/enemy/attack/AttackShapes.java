package nangorblast.model.enemy.attack;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import nangorblast.model.block.Block;
import nangorblast.model.enemy.EnemyNavigator;
import nangorblast.model.entity.Direction;
import nangorblast.model.entity.Position;
import nangorblast.model.game.GameContext;

/**
 * Bentuk area serangan boss. Serangan tidak merusak block, jadi serangan garis lurus berhenti
 * saat mengenai block jenis apa pun (F05.3.1 aturan umum poin 8).
 */
public final class AttackShapes {

    private AttackShapes() {
    }

    /** Posisi seluruh block yang masih aktif. */
    public static Set<Position> blockTiles(GameContext context) {
        Set<Position> tiles = new HashSet<>();
        for (Block block : context.getBlocks()) {
            if (block.isActive()) {
                tiles.add(block.getPosition());
            }
        }
        return tiles;
    }

    /**
     * Garis lurus dari tile di depan {@code origin} ke arah {@code dir}, paling jauh
     * {@code maxLength} tile, berhenti sebelum block atau batas map. Tile origin tidak termasuk.
     */
    public static List<Position> line(GameContext context, Position origin, Direction dir, int maxLength) {
        Set<Position> blocks = blockTiles(context);
        List<Position> tiles = new ArrayList<>();
        Position pos = origin.move(dir);
        while (tiles.size() < maxLength && EnemyNavigator.isInside(pos) && !blocks.contains(pos)) {
            tiles.add(pos);
            pos = pos.move(dir);
        }
        return tiles;
    }

    /**
     * Seluruh tile dalam radius {@code radius} (termasuk diagonal) di sekitar {@code center},
     * tanpa tile center. Radius 1 = 8 tile, radius 2 = 24 tile. Tile block dan di luar map
     * dibuang karena tidak mungkin ditempati player.
     */
    public static List<Position> ring(GameContext context, Position center, int radius) {
        Set<Position> blocks = blockTiles(context);
        List<Position> tiles = new ArrayList<>();
        for (int dy = -radius; dy <= radius; dy++) {
            for (int dx = -radius; dx <= radius; dx++) {
                Position pos = new Position(center.x() + dx, center.y() + dy);
                if ((dx != 0 || dy != 0) && EnemyNavigator.isInside(pos) && !blocks.contains(pos)) {
                    tiles.add(pos);
                }
            }
        }
        return tiles;
    }

    /**
     * Arah dari {@code from} menuju {@code to} berdasarkan selisih sumbu terbesar.
     * Jika posisinya sama, {@code fallback} dikembalikan.
     */
    public static Direction directionTowards(Position from, Position to, Direction fallback) {
        int dx = to.x() - from.x();
        int dy = to.y() - from.y();
        if (dx == 0 && dy == 0) {
            return fallback;
        }
        if (Math.abs(dx) >= Math.abs(dy)) {
            return dx > 0 ? Direction.RIGHT : Direction.LEFT;
        }
        return dy > 0 ? Direction.DOWN : Direction.UP;
    }

    /** true jika kedua posisi berada pada baris atau kolom yang sama (dan tidak sama persis). */
    public static boolean isAligned(Position a, Position b) {
        return !a.equals(b) && (a.x() == b.x() || a.y() == b.y());
    }
}
