package nangorblast.model.bomb;

import nangorblast.model.block.Block;
import nangorblast.model.enemy.Enemy;
import nangorblast.model.entity.Direction;
import nangorblast.model.entity.Entity;
import nangorblast.model.entity.Position;
import nangorblast.model.entity.Tickable;
import nangorblast.model.event.GameEvent;
import nangorblast.model.game.GameContext;
import nangorblast.model.map.GameMap;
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
 *
 * <p><b>Penjelasan sederhana:</b> bomb adalah benda yang dipasang Player. Setelah dipasang,
 * bomb "menghitung mundur" (fuse). Saat hitungan habis, bomb hilang dan digantikan objek
 * {@link Explosion} (ledakan api) yang menyebar ke 4 arah.
 *
 * <p><b>Kesesuaian dengan spesifikasi F02.1</b> (atribut wajib): position &amp; active
 * (dari {@link Entity}), type ({@link #getType()}), owner, fuseTime ({@code fuseTicks},
 * dalam tick; 10 tick = 1 detik pada config bawaan), blastRange.
 *
 * <p><b>Aturan F02.3 yang ditangani di class ini:</b>
 * <ul>
 *   <li>poin 6 - bomb tidak bisa dipindah, KECUALI lewat bonus B02 Bomb Kick ({@link #kick}).</li>
 *   <li>poin 7 - bomb yang terkena Explosion lain langsung terpicu ({@link #detonate}, dipanggil Explosion).</li>
 *   <li>poin 8 - satu bomb hanya menghasilkan satu Explosion (penanda {@code detonated}).</li>
 *   <li>poin 9 - fuse berjalan real-time: dikurangi setiap tick oleh thread bomb-map-loop,
 *       dan ikut berhenti saat pause karena thread-nya dihentikan.</li>
 * </ul>
 *
 * <p>Ini contoh <b>Inheritance + Polymorphism</b>: NormalBomb, PumpedBomb, dan RemoteBomb
 * mewarisi Bomb, dan game loop cukup memanggil {@code tick()} tanpa peduli jenis bombnya.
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
     * BX1 - Level Pierce Bomb dan Diagonal Blast milik owner saat bomb dipasang. Sama seperti
     * jenis bomb, kemampuan ini "terkunci" saat bomb dibuat, jadi Power-Up yang diambil
     * setelah bomb dipasang hanya berlaku untuk bomb berikutnya.
     */
    private final int pierceLevel;
    private final boolean diagonalBlast;

    /**
     * Sisa waktu sebelum bomb meledak, dihitung dalam tick.
     * Nilai -1 digunakan untuk Remote Bomb yang tidak meledak otomatis.
     */
    private int fuseTicks;

    /** Lama ledakan bertahan sebelum menghilang, dalam satuan tick. */
    private final int explosionDurationTicks;

    /** Menandakan apakah bomb sudah pernah diledakkan. */
    private boolean detonated;

    // ---- B02 Bomb Kick ----

    /**
     * Arah luncuran bomb setelah ditendang. {@code null} artinya bomb sedang diam
     * (kondisi normal sesuai F02.3 poin 6: bomb yang dipasang tidak berpindah).
     */
    private Direction slideDirection;

    /** Jumlah tick yang dibutuhkan bomb untuk maju 1 tile saat meluncur. */
    private int slideStepTicks;

    /** Hitung mundur sampai bomb maju 1 tile lagi. */
    private int slideCountdown;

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
        this.pierceLevel = owner.getPierceLevel();
        this.diagonalBlast = owner.hasDiagonalBlast();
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
     * secara otomatis dan harus diledakkan oleh player (F02.2.3 poin 2).
     *
     * <p>B02: jika bomb sedang ditendang, bomb maju dulu satu langkah, lalu fuse tetap
     * dikurangi seperti biasa. Jadi bomb yang meluncur tetap mengikuti aturan waktu ledak
     * (persis seperti yang diminta spesifikasi B02).
     *
     * @param context kondisi dan data game yang sedang berjalan
     */
    @Override
    public void tick(GameContext context) {
        // Bomb yang sudah tidak aktif atau sudah meledak tidak perlu diproses.
        if (!isActive() || detonated) {
            return;
        }

        // B02 - gerakkan bomb yang sedang meluncur (berlaku untuk semua jenis bomb).
        slide(context);

        // Bomb bisa langsung meledak ketika meluncur masuk ke area Explosion.
        // Remote Bomb (fuse -1) tidak punya hitung mundur.
        if (!isActive() || fuseTicks < 0) {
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

    // ---- B02 Bomb Kick ----

    /**
     * B02 - Menendang bomb ke arah tertentu.
     *
     * <p><b>Penjelasan sederhana:</b> method ini tidak langsung memindahkan bomb. Ia hanya
     * "memberi dorongan" (menyimpan arah). Perpindahan tile demi tile dilakukan oleh
     * {@link #tick(GameContext)}, sehingga bomb terlihat meluncur, bukan teleport.
     *
     * <p>Tendangan ditolak jika bomb sudah meledak, sedang meluncur, atau tile pertama di
     * depannya sudah terhalang (bomb mepet tembok tidak bisa ditendang).
     *
     * @param direction arah tendangan (arah gerak Player)
     * @param stepTicks tick yang dibutuhkan untuk maju 1 tile (kecepatan luncur, dari karakter BX3)
     * @param context   kondisi game
     * @return true jika bomb mulai meluncur
     */
    public boolean kick(Direction direction, int stepTicks, GameContext context) {
        if (direction == null || context == null || !isActive() || detonated || isSliding()) {
            return false;
        }
        if (!canSlideInto(getPosition().move(direction), context)) {
            return false;
        }
        slideDirection = direction;
        slideStepTicks = Math.max(1, stepTicks);
        // langkah pertama terjadi pada tick berikutnya supaya tendangan terasa responsif
        slideCountdown = 1;
        return true;
    }

    /** @return true jika bomb sedang meluncur karena ditendang (B02). */
    public boolean isSliding() {
        return slideDirection != null;
    }

    /** @return arah luncuran bomb, atau null jika bomb diam. */
    public Direction getSlideDirection() {
        return slideDirection;
    }

    /**
     * B02 - Memajukan bomb satu tile jika sudah waktunya.
     *
     * <p>Sesuai spesifikasi B02, bomb berhenti ketika "menabrak penghalang, mencapai batas
     * map, atau bertemu objek lain". Bomb berhenti TEPAT SEBELUM penghalang (tidak menimpa).
     */
    private void slide(GameContext context) {
        if (slideDirection == null) {
            return;
        }
        slideCountdown--;
        if (slideCountdown > 0) {
            return;
        }
        slideCountdown = slideStepTicks;

        Position next = getPosition().move(slideDirection);
        if (!canSlideInto(next, context)) {
            // ada penghalang di depan: bomb berhenti dan kembali diam di tempatnya sekarang
            slideDirection = null;
            return;
        }
        setPosition(next);

        // F02.3 poin 7 tetap berlaku saat meluncur: jika bomb masuk ke area Explosion
        // yang masih menyala, bomb langsung terpicu (chain reaction).
        if (isInsideActiveExplosion(next, context)) {
            slideDirection = null;
            detonate(context);
        }
    }

    /**
     * B02 - Memeriksa apakah bomb boleh meluncur masuk ke {@code target}.
     *
     * <p>Interaksi dengan entitas lain (yang diminta spesifikasi B02):
     * <ul>
     *   <li>batas map dan tembok permanen ('#') - berhenti</li>
     *   <li>block yang masih ada (Destructible / Reinforced) - berhenti</li>
     *   <li>bomb lain - berhenti (bomb tidak saling menumpuk, F02.3 poin 5)</li>
     *   <li>enemy / boss - berhenti di depannya</li>
     *   <li>player - berhenti di depannya</li>
     *   <li>Power-Up dan pintu keluar - boleh dilewati (bukan penghalang)</li>
     * </ul>
     */
    private boolean canSlideInto(Position target, GameContext context) {
        GameMap map = context.getCurrentMap();
        if (map == null || !map.isInside(target) || !map.isTraversableWithBomb(target)) {
            return false;
        }
        for (Block block : context.getBlocks()) {
            if (block.blocksMovement() && block.getPosition().equals(target)) {
                return false;
            }
        }
        for (Bomb other : context.getBombs()) {
            if (other != this && other.isActive() && other.getPosition().equals(target)) {
                return false;
            }
        }
        for (Enemy enemy : context.getEnemies()) {
            if (enemy.isActive() && enemy.getPosition().equals(target)) {
                return false;
            }
        }
        for (Player player : context.getPlayers()) {
            if (player.isActive() && player.isAlive() && player.getPosition().equals(target)) {
                return false;
            }
        }
        return true;
    }

    /** @return true jika {@code tile} sedang berada di dalam area Explosion yang masih aktif. */
    private static boolean isInsideActiveExplosion(Position tile, GameContext context) {
        for (Explosion explosion : context.getExplosions()) {
            if (explosion.isActive() && explosion.getAffectedTiles().contains(tile)) {
                return true;
            }
        }
        return false;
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
        // F02.3 poin 8: karena penanda ini, bomb yang sama tidak mungkin meledak dua kali.
        detonated = true;
        setActive(false);
        slideDirection = null;

        // Buat objek Explosion berdasarkan posisi, pemilik,
        // jenis bomb, jangkauan, dan durasi ledakannya.
        Explosion explosion = new Explosion(
                getPosition(),
                owner,
                getType(),
                blastRange,
                explosionDurationTicks,
                pierceLevel,
                diagonalBlast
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

    /** BX1 - Level Pierce Bomb bomb ini (0 = tidak menembus). */
    public int getPierceLevel() {
        return pierceLevel;
    }

    /** BX1 - Apakah ledakan bomb ini juga menyebar diagonal. */
    public boolean hasDiagonalBlast() {
        return diagonalBlast;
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
