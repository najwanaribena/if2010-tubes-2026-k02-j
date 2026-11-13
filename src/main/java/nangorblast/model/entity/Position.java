package nangorblast.model.entity;

/**
 * Koordinat tile pada grid map. Immutable: setiap perpindahan menghasilkan Position baru.
 * x = kolom (0..13), y = baris (0..9), titik (0,0) di kiri atas.
 */
public record Position(int x, int y) {

    /** Posisi tetangga satu tile ke arah {@code dir}. */
    public Position move(Direction dir) {
        return new Position(x + dir.dx(), y + dir.dy());
    }

    /** Posisi sejauh {@code distance} tile ke arah {@code dir}. */
    public Position move(Direction dir, int distance) {
        return new Position(x + dir.dx() * distance, y + dir.dy() * distance);
    }

    /** Jarak Manhattan, berguna untuk deteksi chase enemy. */
    public int manhattanDistance(Position other) {
        return Math.abs(x - other.x) + Math.abs(y - other.y);
    }
}
