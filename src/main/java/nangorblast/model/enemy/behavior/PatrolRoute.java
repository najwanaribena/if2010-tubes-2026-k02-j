package nangorblast.model.enemy.behavior;

import java.util.ArrayList;
import java.util.List;

import nangorblast.model.enemy.EnemyNavigator;
import nangorblast.model.entity.Direction;
import nangorblast.model.entity.Position;
import nangorblast.model.map.GameMap;

/**
 * F05.2.1 - Jalur patrol berupa satu garis lurus (horizontal atau vertikal) yang dilalui
 * bolak-balik. Jalur disusun otomatis dari titik spawn: dipilih lorong lurus terpanjang
 * pada layout awal map, sehingga tidak perlu menulis waypoint manual di config.
 */
public final class PatrolRoute {

    private final List<Position> waypoints;

    public PatrolRoute(List<Position> waypoints) {
        if (waypoints.isEmpty()) {
            throw new IllegalArgumentException("Jalur patrol tidak boleh kosong");
        }
        this.waypoints = List.copyOf(waypoints);
    }

    /**
     * Menyusun jalur dari {@code spawn}: bandingkan lorong horizontal dan vertikal yang melewati
     * spawn, ambil yang lebih panjang (seri: horizontal).
     */
    public static PatrolRoute fromSpawn(GameMap map, Position spawn) {
        if (map == null) {
            return new PatrolRoute(List.of(spawn));
        }
        List<Position> horizontal = corridor(map, spawn, Direction.LEFT, Direction.RIGHT);
        List<Position> vertical = corridor(map, spawn, Direction.UP, Direction.DOWN);
        return new PatrolRoute(vertical.size() > horizontal.size() ? vertical : horizontal);
    }

    private static List<Position> corridor(GameMap map, Position spawn, Direction back, Direction forward) {
        Position start = spawn;
        while (EnemyNavigator.isStaticWalkable(map, start.move(back))) {
            start = start.move(back);
        }
        List<Position> tiles = new ArrayList<>();
        for (Position pos = start; EnemyNavigator.isStaticWalkable(map, pos); pos = pos.move(forward)) {
            tiles.add(pos);
        }
        return tiles;
    }

    public List<Position> waypoints() {
        return waypoints;
    }

    public int size() {
        return waypoints.size();
    }

    public Position get(int index) {
        return waypoints.get(index);
    }

    public int indexOf(Position pos) {
        return waypoints.indexOf(pos);
    }

    public boolean contains(Position pos) {
        return waypoints.contains(pos);
    }
}
