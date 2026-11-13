package nangorblast.model.map;

import nangorblast.model.entity.Position;

/**
 * F07 - Map.
 *
 * <p>Grid 14 x 10 tile. Layout Map A (Green Garden) dimuat dari {@code config/maps/map_a.txt}.
 * Dinamai GameMap (bukan Map) supaya tidak bentrok dengan java.util.Map.
 *
 * <p>TODO: representasi tile, loader dari file, titik spawn, posisi exit,
 * validasi map (F00.3) yang melempar {@link InvalidMapException}.
 */
public class GameMap {

    public static final int WIDTH = 14;
    public static final int HEIGHT = 10;

    public boolean isInside(Position pos) {
        return pos.x() >= 0 && pos.x() < WIDTH && pos.y() >= 0 && pos.y() < HEIGHT;
    }
}
