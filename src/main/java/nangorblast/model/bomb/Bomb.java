package nangorblast.model.bomb;

import nangorblast.model.entity.Entity;
import nangorblast.model.entity.Position;
import nangorblast.model.entity.Tickable;
import nangorblast.model.event.GameEvent;
import nangorblast.model.game.GameContext;
import nangorblast.model.player.Player;

/**
 * F02 - Abstract class untuk seluruh jenis bomb.
 *
 * <p>Class ini menjadi dasar bagi semua jenis bomb, seperti Normal Bomb,
 * Pumped Bomb, dan Remote Bomb.
 *
 * <p>Setiap bomb memiliki pemilik, jangkauan ledakan, waktu tunggu sebelum
 * meledak (fuse), dan durasi ledakan. Perhitungan waktu dilakukan berdasarkan
 * jumlah tick dari game.
 */
public abstract class Bomb extends Entity implements Tickable {

    /**
     * Durasi default ledakan, yaitu 5 tick atau sekitar 0,5 detik
     * jika game berjalan dengan 10 tick per detik.
     */
    private static final int DEFAULT_EXPLOSION_DURATION_TICKS = 5;

    /** Player yang memasang bomb ini. */
    private final Player owner;

    /** Jangkauan ledakan bomb dalam satuan tile. */
    private final int blastRange;

    /**
     * Sisa waktu sebelum bomb meledak, dihitung dalam tick.
     * Nilai -1 digunakan untuk Remote Bomb yang tidak meledak otomatis.
     */
    private int fuseTicks;

    /** Lama ledakan bertahan sebelum menghilang, dalam satuan tick. */
    private final int explosionDurationTicks;

    /** Menandakan apakah bomb sudah pernah diledakkan. */
    private boolean detonated;

    /**
     * Constructor dengan durasi ledakan default.
     *
     * @param position posisi awal bomb di dalam map
     * @param owner player yang memasang bomb
     * @param blastRange jangkauan ledakan bomb
     * @param fuseTicks waktu tunggu sebelum bomb meledak
     */
    protected Bomb(Position position, Player owner, int blastRange, int fuseTicks) {
        this(position, owner, blastRange, fuseTicks,
                DEFAULT_EXPLOSION_DURATION_TICKS);
    }

    /**
     * Constructor dengan durasi ledakan yang dapat ditentukan.
     *
     * @param position posisi awal bomb di dalam map
     * @param owner player yang memasang bomb
     * @param blastRange jangkauan ledakan bomb
     * @param fuseTicks waktu tunggu sebelum bomb meledak
     * @param explosionDurationTicks lama ledakan bertahan
     */
    protected Bomb(
            Position position,
            Player owner,
            int blastRange,
            int fuseTicks,
            int explosionDurationTicks
    ) {
        super(position);

        // Pastikan bomb memiliki pemilik dan nilai atribut yang valid.
        if (owner == null) {
            throw new IllegalArgumentException("Owner bomb tidak boleh null");
        }
        if (blastRange < 1) {
            throw new IllegalArgumentException("Blast range minimal 1");
        }
        if (fuseTicks < -1) {
            throw new IllegalArgumentException("Fuse ticks tidak valid");
        }
        if (explosionDurationTicks < 1) {
            throw new IllegalArgumentException("Durasi explosion minimal 1 tick");
        }

        this.owner = owner;
        this.blastRange = blastRange;
        this.fuseTicks = fuseTicks;
        this.explosionDurationTicks = explosionDurationTicks;
        this.detonated = false;
    }

    /**
     * Memastikan owner tidak null sebelum subclass membaca blastRange-nya.
     * Dipakai di constructor subclass karena argumen super(...) dievaluasi lebih dulu
     * daripada validasi di constructor {@link Bomb}.
     */
    protected static Player requireOwner(Player owner) {
        if (owner == null) {
            throw new IllegalArgumentException("Owner bomb tidak boleh null");
        }
        return owner;
    }

    /**
     * Mengembalikan jenis bomb yang digunakan.
     * Setiap subclass harus menentukan jenis bomb-nya sendiri.
     *
     * @return jenis bomb
     */
    public abstract BombType getType();

    /**
     * F02.2 - Memperbarui waktu tunggu bomb setiap tick.
     *
     * <p>Selama bomb masih aktif dan memiliki fuse, waktu tunggunya
     * akan terus berkurang. Ketika mencapai 0, bomb akan meledak.
     *
     * <p>Remote Bomb memiliki fuseTicks -1 sehingga tidak meledak
     * secara otomatis dan harus diledakkan oleh player.
     *
     * @param context kondisi dan data game yang sedang berjalan
     */
    @Override
    public void tick(GameContext context) {
        // Bomb yang sudah tidak aktif atau sudah meledak tidak perlu diproses.
        if (!isActive() || detonated || fuseTicks < 0) {
            return;
        }

        // Kurangi sisa waktu tunggu bomb.
        if (fuseTicks > 0) {
            fuseTicks--;
        }

        // Jika waktu tunggu habis, picu ledakan.
        if (fuseTicks <= 0) {
            detonate(context);
        }
    }

    /**
     * Memicu ledakan bomb dan membuat objek Explosion.
     *
     * <p>Method ini digunakan untuk ledakan otomatis, Remote Bomb,
     * maupun chain reaction ketika bomb terkena ledakan bomb lain.
     *
     * <p>Bomb langsung dinonaktifkan agar tidak dapat meledak lebih dari
     * satu kali. Slot kapasitas bomb milik player akan dikembalikan
     * setelah objek Explosion selesai menjalankan durasinya.
     *
     * @param context kondisi dan data game yang sedang berjalan
     * @return true jika bomb berhasil diledakkan, false jika tidak
     */
    public boolean detonate(GameContext context) {
        // Cegah bomb meledak jika sudah tidak aktif, sudah meledak,
        // atau tidak memiliki akses ke kondisi game.
        if (!isActive() || detonated || context == null) {
            return false;
        }

        // Tandai bomb sudah meledak dan nonaktifkan objek bomb.
        detonated = true;
        setActive(false);

        // Buat objek Explosion berdasarkan posisi, pemilik,
        // jenis bomb, jangkauan, dan durasi ledakannya.
        Explosion explosion = new Explosion(
                getPosition(),
                owner,
                getType(),
                blastRange,
                explosionDurationTicks
        );

        // Masukkan ledakan ke dalam game agar dapat diproses oleh GameLoop.
        context.getExplosions().add(explosion);
        context.getEventBus().publish(new GameEvent.BombExploded(this));
        return true;
    }

    /** @return player yang memasang bomb ini */
    public Player getOwner() {
        return owner;
    }

    /** @return jangkauan ledakan bomb dalam tile */
    public int getBlastRange() {
        return blastRange;
    }

    /** @return sisa waktu tunggu bomb dalam tick */
    public int getFuseTicks() {
        return fuseTicks;
    }

    /**
     * Mengubah waktu tunggu bomb.
     * Digunakan oleh subclass jika perlu menyesuaikan fuse.
     *
     * @param fuseTicks waktu tunggu baru dalam tick
     */
    protected void setFuseTicks(int fuseTicks) {
        this.fuseTicks = fuseTicks;
    }

    /** @return true jika bomb sudah pernah diledakkan */
    public boolean hasDetonated() {
        return detonated;
    }
}
