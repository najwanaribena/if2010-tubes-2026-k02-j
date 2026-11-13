package nangorblast.model.entity;

/**
 * Kelas dasar semua objek yang berada di grid map
 * (Player, Enemy, Bomb, Explosion, Block, PowerUp).
 *
 * <p>Aturan MVC: kelas di package {@code model} TIDAK BOLEH mencetak ke layar
 * (tidak ada System.out). Gunakan logger SLF4J untuk debug, dan biarkan View
 * yang menentukan cara entitas ditampilkan.
 */
public abstract class Entity {

    private final Position spawnPosition;
    private Position position;
    private boolean active;

    protected Entity(Position spawnPosition) {
        this.spawnPosition = spawnPosition;
        this.position = spawnPosition;
        this.active = true;
    }

    public Position getPosition() {
        return position;
    }

    public void setPosition(Position position) {
        this.position = position;
    }

    /** Posisi awal entitas, dipakai untuk respawn dan restart (F00.4). */
    public Position getSpawnPosition() {
        return spawnPosition;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    /**
     * Mengembalikan entitas ke kondisi awal (F00.4 Restart).
     * Subclass yang punya state tambahan (nyawa, health, dll) WAJIB override
     * dan memanggil {@code super.reset()}.
     */
    public void reset() {
        this.position = spawnPosition;
        this.active = true;
    }
}
