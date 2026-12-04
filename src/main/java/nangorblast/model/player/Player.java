package nangorblast.model.player;

import java.util.ArrayDeque;
import java.util.Collections;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Queue;
import java.util.Set;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import nangorblast.model.bomb.Bomb;
import nangorblast.model.bomb.BombType;
import nangorblast.model.bomb.Explosion;
import nangorblast.model.bomb.NormalBomb;
import nangorblast.model.bomb.PumpedBomb;
import nangorblast.model.bomb.RemoteBomb;
import nangorblast.model.entity.Damageable;
import nangorblast.model.entity.Direction;
import nangorblast.model.entity.Entity;
import nangorblast.model.entity.Position;
import nangorblast.model.event.GameEvent;
import nangorblast.model.game.GameContext;
import nangorblast.model.map.GameMap;
import nangorblast.model.powerup.PowerUp;

/**
 * F01 - Player.
 *
 * <p><b>Penjelasan sederhana:</b> class ini adalah "Deeper", tokoh yang digerakkan pemain.
 * Di sini diatur semua yang bisa dilakukan Player: berjalan (F01.2.1), kehilangan nyawa dan
 * muncul kembali (F01.2.2 &amp; F01.2.4), memasang/mengganti/meledakkan bomb (F01.2.5 &amp; F02.3),
 * menendang bomb (bonus B02), serta menerima efek Power-Up (F06).
 *
 * <p><b>Kesesuaian dengan spesifikasi F01.1</b> (atribut wajib):
 * position &amp; active (diwarisi dari {@link Entity}), direction, lives, bombCapacity,
 * activeBombs, blastRange, speed, invulnerable, remoteUnlocked. Semuanya ada di bawah.
 * Nilai awal sesuai spesifikasi: 3 nyawa, kapasitas bomb 1, jangkauan ledakan 1 tile;
 * maksimum 5 nyawa, kapasitas 3, jangkauan 5 tile.
 *
 * <p>Atribut sesuai F01.1. {@code id} dipakai untuk membedakan player 1 dan player 2
 * (persiapan bonus B04 Local Multiplayer). {@code character} adalah karakter pilihan pemain
 * (bonus BX3); karakter hanya mengubah kecepatan awal dan kemampuan menendang bomb.
 *
 * <p>PENTING: {@link #reset()} hanya untuk RESTART (F00.4) karena mengembalikan semua stat.
 * Respawn setelah kehilangan nyawa (F01.2.4) TIDAK boleh memanggil reset(), sebab efek
 * Power-Up tetap berlaku setelah kehilangan nyawa (F06.3.5). Cukup pindahkan posisi ke spawn.
 *
 * <p>Method aksi ({@link #move}, {@link #placeBomb}, {@link #switchBombType}, {@link #detonate})
 * dipanggil oleh game loop sambil memegang write lock GameContext. Signature-nya jangan diubah
 * tanpa koordinasi; isi badannya bebas.
 *
 */
public class Player extends Entity implements Damageable {

    private static final Logger log = LoggerFactory.getLogger(Player.class);

    // ---- Konfigurasi awal dan batas maksimum atribut Player ----

    /** Jumlah nyawa yang dimiliki Player saat pertama kali bermain. */
    public static final int INITIAL_LIVES = 3;
    /** Jumlah nyawa maksimum yang dapat dimiliki Player. */
    public static final int MAX_LIVES = 5;
    /** Jumlah bomb yang dapat dipasang secara bersamaan saat awal permainan. */
    public static final int INITIAL_BOMB_CAPACITY = 1;
    /** Batas maksimum jumlah bomb yang dapat dipasang secara bersamaan. */
    public static final int MAX_BOMB_CAPACITY = 3;
    /** Jarak ledakan bomb saat awal permainan, dihitung dalam tile. */
    public static final int INITIAL_BLAST_RANGE = 1;
    /** Batas maksimum jarak ledakan bomb, dihitung dalam tile. */
    public static final int MAX_BLAST_RANGE = 5;
    /** BX1 - Level Pierce Bomb maksimum (1 = tembus block, 2 = sampai ujung map). */
    public static final int MAX_PIERCE_LEVEL = 2;
    /**
     * Kecepatan awal Player standar (karakter DEEPER), sebagai pengali dari
     * {@link #BASE_MOVE_SECONDS}. Karakter lain (BX3) bisa punya kecepatan awal berbeda.
     */
    public static final double INITIAL_SPEED = 1.0;

    /**
     * F06.2 Speed Up: +50% per Power-Up, maksimum +100% dari kecepatan awal.
     * Konstanta ini adalah batas untuk karakter standar (1.0 x 2 = 2.0); untuk karakter
     * lain batasnya dihitung oleh {@link #getMaxSpeed()}.
     */
    public static final double MAX_SPEED = 2.0;

    /** Pengali batas kecepatan: kecepatan maksimum = 2 x kecepatan awal (+100%). */
    private static final double MAX_SPEED_MULTIPLIER = 2.0;

    /** Tambahan kecepatan setiap Speed Up: 50% dari kecepatan awal. */
    private static final double SPEED_UP_FRACTION = 0.5;

    // ---- Konfigurasi waktu ----
    /**
     * Jumlah tick per detik bawaan (tick.ms=100). Nilai sebenarnya diatur lewat
     * {@link #setTicksPerSecond(int)} sesuai config.
     */
    public static final int DEFAULT_TICKS_PER_SECOND = 10;

    /**
     * Jeda antargerakan satu tile pada speed 1.0, dalam detik (2,5 tile per detik).
     * Speed Up memperpendek jeda ini: speed 1.5 menjadi sekitar 3,3 tile per detik dan
     * speed 2.0 menjadi 5 tile per detik.
     */
    public static final double BASE_MOVE_SECONDS = 0.4;

    /** Lama perlindungan Player setelah respawn (F01.2.4): 1,5 detik. */
    private static final double INVULNERABILITY_SECONDS = 1.5;

    /** Lama Explosion tetap aktif (F03.2.1): 0,5 detik. */
    private static final double EXPLOSION_SECONDS = 0.5;

    // ---- Atribut Player ----
    /** Identitas Player untuk membedakan Player 1 dan Player 2. */
    private final int id;
    /**
     * BX3 - Karakter yang dipilih pemain. Diisi sebelum resetStats() dipanggil (field
     * initializer berjalan lebih dulu daripada isi constructor), dan TIDAK direset saat
     * restart supaya pemain tidak perlu memilih ulang.
     */
    private PlayerCharacter character = PlayerCharacter.defaultCharacter();
    /** Jumlah tick dalam satu detik, dipakai untuk mengubah durasi detik menjadi tick. */
    private int ticksPerSecond = DEFAULT_TICKS_PER_SECOND;
    /** Arah terakhir yang dihadapi Player. */
    private Direction direction;
    /** Jumlah nyawa Player yang masih tersisa. */
    private int lives;
    /**
     * Jumlah maksimum bomb yang boleh dimiliki secara bersamaan.
     * Nilai ini dapat bertambah setelah mengambil Bomb Up.
     */
    private int bombCapacity;
    /**
     * Jumlah bomb milik Player yang masih aktif.
     * Nilai bertambah saat memasang bomb dan berkurang setelah
     * durasi ledakan bomb selesai.
     */
    private int activeBombs;
    /** Jarak maksimum ledakan bomb milik Player. */
    private int blastRange;
    /** Kecepatan pergerakan Player. */
    private double speed;
    /** Menandakan apakah Player sedang mendapatkan perlindungan damage. */
    private boolean invulnerable;

    /**
     * Tick ketika perlindungan damage Player berakhir.
     * Digunakan agar durasi invulnerability dapat dihitung berdasarkan
     * waktu permainan, bukan berdasarkan jumlah pemanggilan method.
     */
    private long invulnerableUntilTick;

    /**
     * Tick paling awal ketika Player boleh bergerak kembali.
     * Digunakan untuk mengatur jarak waktu antargerakan sesuai speed.
     */
    private long nextMoveTick;
    /** Menandakan apakah Player sudah pernah bergerak sejak permainan dimulai atau respawn. */
    private boolean hasMoved;
    /** Menandakan apakah Player sudah mendapatkan Remote Detonator. */
    private boolean remoteUnlocked;

    // ---- BX1 - Power-Up tambahan ----
    /** Shield aktif: damage berikutnya ditahan dan Shield hilang. */
    private boolean shield;
    /** Level Pierce Bomb: 0 (tidak ada), 1 (tembus block), 2 (sampai ujung map). */
    private int pierceLevel;
    /** Double Bomb: satu tombol memasang dua bomb. */
    private boolean doubleBomb;
    /** Diagonal Blast: ledakan juga menyebar ke empat arah diagonal. */
    private boolean diagonalBlast;

    /**
     * Jenis bomb yang akan dipasang berikutnya.
     * Player dapat menggantinya melalui switchBombType().
     */
    private BombType selectedBombType;

    /**
     * Menyimpan kondisi game terakhir yang diterima Player.
     * Digunakan untuk mendapatkan informasi game saat menerima damage
     * melalui method yang tidak menerima GameContext secara langsung.
     */
    private GameContext lastContext;

    /**
     * Menyimpan identitas Explosion yang sudah pernah memberikan damage
     * kepada Player. Tujuannya agar satu ledakan tidak memberikan damage
     * berulang kali kepada Player yang sama.
     *
     * IdentityHashMap digunakan agar setiap objek Explosion dibedakan
     * berdasarkan identitas objeknya, bukan berdasarkan isi atributnya.
     */
    private final Set<Explosion> explosionsTaken =
            Collections.newSetFromMap(new IdentityHashMap<>());

    /**
     * Membuat Player baru dengan identitas dan posisi awal tertentu.
     *
     * @param id identitas Player
     * @param spawnPosition posisi awal Player pada map
     */
    public Player(int id, Position spawnPosition) {
        super(spawnPosition);
        this.id = id;
        resetStats();
    }

    /**
     * Mengatur ulang Player ketika permainan dimulai ulang.
     * Posisi dan status aktif diatur kembali oleh reset() milik Entity,
     * sedangkan atribut khusus Player dikembalikan melalui resetStats().
     */
    @Override
    public void reset() {
        super.reset();
        resetStats();
    }

    /**
     * Mengembalikan seluruh atribut Player ke kondisi awal permainan.
     *
     * Method ini dipisahkan agar pengaturan atribut awal tidak perlu
     * ditulis berulang kali. Dipanggil saat Player dibuat dan saat restart.
     */
    private void resetStats() {
        direction = Direction.DOWN;
        // F01.1: mulai dengan 3 nyawa, kapasitas bomb 1, jangkauan ledakan 1 tile.
        lives = INITIAL_LIVES;
        bombCapacity = INITIAL_BOMB_CAPACITY;
        activeBombs = 0;
        blastRange = INITIAL_BLAST_RANGE;
        // BX3: kecepatan awal mengikuti karakter (DEEPER = 1.0 = standar).
        speed = character.getBaseSpeed();
        invulnerable = false;
        invulnerableUntilTick = 0L;
        nextMoveTick = 0L;
        hasMoved = false;
        remoteUnlocked = false;
        shield = false;
        pierceLevel = 0;
        doubleBomb = false;
        diagonalBlast = false;
        // F02.3 poin 1: Normal Bomb adalah jenis bomb default saat permainan dimulai.
        selectedBombType = BombType.NORMAL;
        lastContext = null;
        explosionsTaken.clear();
    }

    /**
     * BX3 - Memasang karakter pilihan pemain.
     *
     * <p>Dipanggil satu kali oleh GameInitializer tepat setelah Player dibuat (sebelum
     * permainan berjalan), sehingga kecepatan langsung disesuaikan dengan karakter.
     *
     * @param character karakter yang dipilih; null berarti karakter standar
     */
    public void setCharacter(PlayerCharacter character) {
        this.character = character == null ? PlayerCharacter.defaultCharacter() : character;
        this.speed = this.character.getBaseSpeed();
        log.info("Player {} memakai karakter {}", id, this.character);
    }

    /** BX3 - Karakter yang sedang dipakai Player. */
    public PlayerCharacter getCharacter() {
        return character;
    }

    // ---- aksi player (dipanggil dari Command) ----

    /**
     * F01.2.1 - Menggerakkan Player satu tile ke arah tertentu.
     *
     * <p><b>Sesuai spesifikasi:</b>
     * <ul>
     *   <li>F01.2.1 poin 1 - bisa bergerak ke atas/bawah/kiri/kanan (WASD) secara real-time.</li>
     *   <li>F01.2.1 poin 2 - tidak bisa menembus block, enemy, bomb aktif, atau batas map.</li>
     *   <li>F01.2.1 poin 3 - jarak waktu antarlangkah mengikuti {@code speed}.</li>
     *   <li>F01.2.5 poin 2 - boleh meninggalkan tile bomb, tapi tidak boleh masuk lagi.</li>
     *   <li>F06.3 poin 1 - Power-Up diambil saat Player masuk ke tile-nya.</li>
     *   <li>B02 Bomb Kick - jika tile tujuan berisi bomb dan karakter bisa menendang,
     *       bomb ditendang ke arah gerakan. Player sendiri tetap di tempat.</li>
     * </ul>
     *
     * Sebelum bergerak, method ini memeriksa apakah:
     * - Player masih aktif dan memiliki nyawa.
     * - Waktu untuk bergerak kembali sudah terpenuhi.
     * - Tile tujuan berada di dalam map dan dapat dilewati.
     * - Tile tujuan tidak ditempati block, bomb aktif, atau Enemy.
     * - Tile tujuan tidak ditempati Player lain.
     *
     * Jika seluruh pemeriksaan berhasil, posisi Player diperbarui.
     * Jika terdapat Power-Up pada tile tujuan, Power-Up langsung diambil.
     *
     * @param dir arah pergerakan Player
     * @param context kondisi game saat ini
     * @return true jika Player berhasil berpindah tile
     */
    public boolean move(Direction dir, GameContext context) {
        if (dir == null || context == null || !isActive() || !isAlive()) {
            return false;
        }

        lastContext = context;

        // Arah Player mengikuti input terakhir,
        // meskipun pergerakannya tidak berhasil.
        this.direction = dir;

        GameMap map = context.getCurrentMap();
        if (map == null) {
            return false;
        }

        // Mengambil tick permainan saat ini untuk mengatur waktu pergerakan.
        long currentTick = context.getTickCount();

        // Menghitung jarak waktu minimum antargerakan berdasarkan kecepatan.
        // Contoh (10 tick/detik): speed 1.0 berarti bergerak setiap 4 tick (0,4 detik).
        //                         speed 2.0 berarti bergerak setiap 2 tick (0,2 detik).
        int movementInterval = ticks(BASE_MOVE_SECONDS / speed);

        // Jika belum waktunya bergerak kembali, Player tetap di posisi sekarang.
        if (hasMoved && currentTick < nextMoveTick) {
            return false;
        }

        // Menghitung posisi satu tile di depan sesuai arah gerakan.
        Position next = getPosition().move(dir);

        // Memastikan posisi tujuan tidak melewati batas map.
        if (!map.isInside(next)) {
            return false;
        }

        // Memastikan tile tujuan dapat dilewati, termasuk aturan Gate
        // dan tile khusus yang diatur oleh GameMap.
        if (!map.isTraversableWithBomb(next)) {
            return false;
        }

        // Memeriksa apakah terdapat block aktif yang menghalangi jalan.
        boolean blockedByBlock = context.getBlocks().stream()
                .anyMatch(block -> block.isActive()
                        && block.blocksMovement()
                        && block.getPosition().equals(next));

        if (blockedByBlock) {
            return false;
        }

        // F01.2.5 poin 2: Player tidak dapat memasuki tile yang masih ditempati bomb aktif.
        Bomb bombAhead = context.getBombs().stream()
                .filter(bomb -> bomb.isActive() && bomb.getPosition().equals(next))
                .findFirst()
                .orElse(null);

        if (bombAhead != null) {
            // B02 Bomb Kick: bukannya diam saja, Player menendang bomb di depannya.
            // Player TETAP tidak masuk ke tile bomb (aturan F01.2.5 poin 2 tetap dipatuhi);
            // yang berpindah hanya bombnya.
            if (tryKick(bombAhead, dir, context)) {
                // Tendangan memakai "jatah langkah", supaya menahan tombol tidak
                // menendang berkali-kali dalam satu kedipan mata.
                hasMoved = true;
                nextMoveTick = currentTick + movementInterval;
            }
            return false;
        }

        // Enemy aktif dianggap sebagai penghalang pergerakan Player.
        boolean blockedByEnemy = context.getEnemies().stream()
                .anyMatch(enemy -> enemy.isActive()
                        && enemy.getPosition().equals(next));

        if (blockedByEnemy) {
            return false;
        }

        // Mencegah dua Player berada pada tile yang sama.
        // Pemeriksaan player != this memastikan Player tidak memeriksa dirinya sendiri.
        boolean blockedByPlayer = context.getPlayers().stream()
                .anyMatch(player -> player != this
                        && player.isActive()
                        && player.isAlive()
                        && player.getPosition().equals(next));

        if (blockedByPlayer) {
            return false;
        }

        // Jika seluruh pemeriksaan berhasil, pindahkan Player ke tile tujuan.
        setPosition(next);
        // Menandakan bahwa Player sudah melakukan pergerakan.
        hasMoved = true;
        // Menentukan tick paling awal untuk pergerakan berikutnya.
        nextMoveTick = currentTick + movementInterval;

        // Memeriksa apakah terdapat Power-Up pada posisi baru Player.
        // Jika ada, Power-Up langsung dikumpulkan dan efeknya diterapkan.
        PowerUp collected = PowerUp.collectIfPresent(this, context.getPowerUps());

        if (collected != null) {
            log.info("Player {} mengambil Power-Up {}", id, collected.getType());
            context.getEventBus().publish(new GameEvent.PowerUpCollected(this, collected.getType()));
        }

        log.debug("Player {} move {} to {}", id, dir, getPosition());
        return true;
    }

    /**
     * B02 - Bomb Kick: menendang bomb yang ada tepat di depan Player.
     *
     * <p><b>Cara kerja (bahasa sederhana):</b> pemain cukup berjalan ke arah bomb. Kalau
     * karakternya bisa menendang, bomb akan meluncur lurus ke arah itu sampai menabrak
     * sesuatu. Selama meluncur, sumbu bomb (fuse) tetap berjalan seperti biasa, jadi bomb
     * bisa meledak di tengah jalan. Perpindahan bombnya sendiri diatur oleh
     * {@link Bomb#kick(Direction, int, GameContext)} dan {@link Bomb#tick(GameContext)}.
     *
     * @return true jika bomb berhasil ditendang
     */
    private boolean tryKick(Bomb bomb, Direction dir, GameContext context) {
        // BX3: tidak semua karakter bisa menendang (contoh: MEBEL tidak bisa).
        if (!character.canKickBombs()) {
            return false;
        }
        boolean kicked = bomb.kick(dir, character.getKickStepTicks(), context);
        if (kicked) {
            log.info("Player {} menendang {} ke arah {}", id, bomb.getType(), dir);
            context.getEventBus().publish(new GameEvent.BombKicked(bomb, this, dir));
        }
        return kicked;
    }

    /**
     * F02.3.1 - Memasang bomb pada posisi Player saat ini.
     *
     * Bomb yang dibuat bergantung pada jenis bomb yang sedang dipilih:
     * - NORMAL: bomb biasa dengan waktu fuse normal.
     * - PUMPED: bomb dengan waktu fuse dan daya ledakan khusus.
     * - REMOTE: bomb yang dapat diledakkan melalui perintah detonate().
     *
     * Sebelum memasang bomb, method ini memastikan Player masih hidup,
     * kapasitas bomb tersedia, jenis bomb dapat digunakan, dan tile
     * tempat pemasangan tidak ditempati block atau bomb aktif.
     *
     * <p><b>Sesuai spesifikasi:</b>
     * <ul>
     *   <li>F01.2.5 poin 1 - bomb dipasang di tile tempat Player berdiri, jika kapasitas masih ada.</li>
     *   <li>F01.2.5 poin 5 &amp; F02.2.3 poin 1 - Remote Bomb hanya bisa dipakai setelah punya Remote Detonator.</li>
     *   <li>F02.3 poin 5 - hanya di tile yang bisa dilalui dan belum ada bomb aktif lain.</li>
     *   <li>F02.2.2 poin 8 &amp; F02.2.3 poin 6 - setiap bomb (jenis apa pun) memakai 1 kapasitas.</li>
     *   <li>F02.3.1 - Output: bomb muncul di tile Player dan kapasitas berkurang satu.</li>
     * </ul>
     *
     * @param context kondisi game saat ini
     * @return true jika bomb berhasil dipasang
     */
    public boolean placeBomb(GameContext context) {
        if (context == null || !isActive() || !isAlive()) {
            return false;
        }

        lastContext = context;

        // Memastikan jumlah bomb aktif belum mencapai kapasitas maksimum.
        if (activeBombs >= bombCapacity) {
            log.debug("Player {} gagal memasang bomb: kapasitas penuh", id);
            return false;
        }

        // Remote Bomb hanya dapat digunakan jika Player sudah mendapatkan
        // Power-Up Remote Detonator.
        if (selectedBombType == BombType.REMOTE && !remoteUnlocked) {
            log.debug("Player {} belum membuka Remote Bomb", id);
            return false;
        }

        // Bomb pertama selalu di posisi Player saat ini.
        if (!placeBombAt(getPosition(), context)) {
            return false;
        }

        // BX1 Double Bomb: bomb kedua di tile depan (arah hadap), jika masih ada slot
        // kapasitas dan tile itu kosong. Kalau tidak bisa, cukup bomb pertama saja.
        if (doubleBomb && activeBombs < bombCapacity) {
            Position front = getPosition().move(direction);
            if (isFreeForSecondBomb(front, context)) {
                placeBombAt(front, context);
            }
        }
        return true;
    }

    /**
     * Membuat bomb dengan jenis yang sedang dipilih pada tile {@code tile}.
     *
     * @return true jika bomb berhasil dipasang
     */
    private boolean placeBombAt(Position tile, GameContext context) {
        GameMap map = context.getCurrentMap();

        // Memastikan map tersedia dan posisi berada di dalam map.
        if (map == null || !map.isInside(tile)) {
            return false;
        }

        // Memeriksa apakah tile ditempati block aktif.
        boolean occupiedByBlock = context.getBlocks().stream()
                .anyMatch(block -> block.isActive()
                        && block.blocksMovement()
                        && block.getPosition().equals(tile));

        // Memeriksa apakah sudah ada bomb aktif pada posisi yang sama.
        boolean occupiedByBomb = context.getBombs().stream()
                .anyMatch(bomb -> bomb.isActive()
                        && bomb.getPosition().equals(tile));

        if (!map.isTraversableWithBomb(tile) || occupiedByBlock || occupiedByBomb) {
            log.debug("Player {} gagal memasang bomb: tile {} tidak dapat ditempati", id, tile);
            return false;
        }

        // Mengubah waktu fuse dari detik menjadi tick.
        // Fuse adalah waktu tunggu sebelum bomb meledak secara otomatis.
        int normalFuseTicks = ticks(NormalBomb.FUSE_SECONDS);
        int pumpedFuseTicks = ticks(PumpedBomb.FUSE_SECONDS);
        int explosionTicks = ticks(EXPLOSION_SECONDS);

        // Membuat objek bomb sesuai jenis yang dipilih Player.
        Bomb bomb = switch (selectedBombType) {
            case NORMAL -> new NormalBomb(
                    tile, this, normalFuseTicks, explosionTicks
            );
            case PUMPED -> new PumpedBomb(
                    tile, this, pumpedFuseTicks, explosionTicks
            );
            case REMOTE -> new RemoteBomb(
                    tile, this, explosionTicks
            );
        };

        // Mendaftarkan bomb ke GameContext agar dapat diproses oleh game loop.
        context.getBombs().add(bomb);
        // Menambah jumlah bomb aktif milik Player sehingga kapasitasnya terpakai.
        activeBombs++;
        context.getEventBus().publish(new GameEvent.BombPlaced(bomb));

        log.info("Player {} memasang {} di {} ({}/{})",
                id, selectedBombType, tile, activeBombs, bombCapacity);

        return true;
    }

    /**
     * BX1 Double Bomb - Bomb kedua tidak boleh ditaruh di atas player lain atau musuh,
     * supaya tidak ada entity yang langsung terjebak di atas bomb.
     */
    private boolean isFreeForSecondBomb(Position tile, GameContext context) {
        boolean occupiedByPlayer = context.getPlayers().stream()
                .anyMatch(player -> player.isActive() && player.getPosition().equals(tile));
        boolean occupiedByEnemy = context.getEnemies().stream()
                .anyMatch(enemy -> enemy.isActive() && enemy.getPosition().equals(tile));
        return !occupiedByPlayer && !occupiedByEnemy;
    }

    /**
     * F02.3.2 - Mengganti jenis bomb yang akan dipasang berikutnya.
     *
     * Urutan pergantian:
     * NORMAL -> PUMPED -> REMOTE -> NORMAL.
     *
     * Jika Player belum memiliki Remote Detonator, urutannya menjadi:
     * NORMAL -> PUMPED -> NORMAL.
     *
     * Pergantian jenis bomb tidak memengaruhi bomb yang sudah terpasang.
     *
     * <p><b>Sesuai spesifikasi:</b> F02.3.2 (tombol E memilih Pumped Bomb), F02.2.1 poin 2
     * (Normal Bomb bisa dipilih lagi kapan saja), F02.3 poin 2 (pilihan berlaku untuk
     * pemasangan berikutnya sampai diganti/restart), F02.3 poin 4 (bomb yang sudah terpasang
     * tidak ikut berubah, karena jenisnya sudah "terkunci" saat objek bomb dibuat).
     * Jenis yang dipilih ditampilkan di layar (F02.3 poin 3) oleh GameScene.
     */
    public void switchBombType() {
        if (selectedBombType == BombType.NORMAL) {
            selectedBombType = BombType.PUMPED;
        } else if (selectedBombType == BombType.PUMPED) {
            selectedBombType = remoteUnlocked
                    ? BombType.REMOTE
                    : BombType.NORMAL;
        } else {
            selectedBombType = BombType.NORMAL;
        }

        log.info("Player {} memilih {} untuk bomb berikutnya", id, selectedBombType);
    }

    /**
     * F02.3.3 - Meledakkan seluruh Remote Bomb aktif milik Player.
     *
     * Method ini mencari semua bomb yang masih aktif, dimiliki oleh Player
     * yang memanggil method ini, dan memiliki jenis REMOTE.
     * Setiap bomb yang memenuhi kondisi tersebut akan diperintahkan meledak.
     *
     * <p><b>Sesuai spesifikasi F02.3.3:</b> tombol Q memicu SELURUH Remote Bomb aktif milik
     * Player ini (bomb milik Player lain tidak ikut). Gagal jika tidak ada Remote Bomb aktif.
     *
     * @param context kondisi game saat ini
     * @return true jika setidaknya satu Remote Bomb berhasil diledakkan
     */
    public boolean detonate(GameContext context) {
        if (context == null || !isActive() || !isAlive()) {
            return false;
        }

        lastContext = context;
        boolean detonated = false;

        // Membuat salinan daftar bomb agar aman ketika proses detonasi
        // menambahkan Explosion ke daftar objek dalam GameContext.
        for (Bomb bomb : List.copyOf(context.getBombs())) {
            if (bomb.isActive()
                    && bomb.getOwner() == this
                    && bomb.getType() == BombType.REMOTE) {
                detonated |= bomb.detonate(context);
            }
        }

        if (!detonated) {
            log.debug("Player {} tidak memiliki Remote Bomb aktif", id);
        }

        return detonated;
    }

    /**
     * Mengembalikan satu slot kapasitas bomb kepada Player.
     *
     * Method ini dipanggil oleh Explosion setelah durasi ledakan selesai.
     * Dengan begitu, Player tidak dapat memasang bomb baru selama bomb
     * sebelumnya masih dalam proses meledak.
     */
    public void releaseBomb() {
        if (activeBombs > 0) {
            activeBombs--;
        }
    }

    // ---- Damage, nyawa, dan respawn ----

    /**
     * Menerima damage dari sumber tertentu.
     *
     * Method ini merupakan implementasi dari Damageable.
     * Jika sumber damage adalah Explosion, digunakan hitByExplosion()
     * agar ledakan yang sama tidak memberikan damage berulang.
     *
     * Untuk sumber damage lain, GameContext terakhir digunakan sebagai
     * referensi kondisi permainan.
     *
     * @param source objek yang menyebabkan Player menerima damage
     * @return true jika Player berhasil menerima damage
     */
    @Override
    public boolean takeDamage(Entity source) {
        // Jika sumber damage adalah Explosion, gunakan mekanisme deduplikasi.
        if (source instanceof Explosion explosion) {
            return hitByExplosion(explosion, lastContext);
        }

        return takeDamage(source, lastContext);
    }

    /**
     * Versi penerimaan damage yang menerima GameContext secara langsung.
     *
     * Method ini mengurangi nyawa Player jika Player tidak sedang
     * invulnerable. Jika masih memiliki nyawa, Player dipindahkan
     * kembali ke spawn atau tile kosong terdekat.
     *
     * Efek Power-Up tidak dihapus ketika respawn.
     *
     * <p><b>Sesuai spesifikasi:</b> F01.2.2 poin 1 (kehilangan 1 nyawa), poin 3 (kebal saat
     * invulnerable), poin 4 &amp; F01.2.4 (respawn di titik spawn + kebal 1,5 detik),
     * poin 5 (nyawa habis = Player kalah, GameRules lalu menetapkan LOSE),
     * F06.3 poin 5 (Power-Up tidak hilang saat kehilangan nyawa).
     *
     * @param source sumber damage
     * @param context kondisi game saat damage diterima
     * @return true jika damage berhasil diterapkan
     */
    public boolean takeDamage(Entity source, GameContext context) {
        if (context != null) {
            lastContext = context;
        }

        if (!isActive() || !isAlive() || isInvulnerable()) {
            return false;
        }

        // BX1 Shield: damage ditahan, Shield hilang, dan Player kebal sebentar supaya
        // sumber damage yang sama (misalnya musuh yang masih menempel) tidak langsung
        // mengenai lagi. Nyawa dan posisi tidak berubah.
        if (shield) {
            shield = false;
            long now = context == null ? 0L : context.getTickCount();
            invulnerable = true;
            invulnerableUntilTick = now + ticks(INVULNERABILITY_SECONDS);
            log.info("Player {} menahan damage dengan Shield", id);
            return false;
        }

        lives--;

        log.info("Player {} terkena damage dari {}; sisa nyawa {}",
                id,
                source == null ? "hazard" : source.getClass().getSimpleName(),
                lives);
        if (context != null) {
            context.getEventBus().publish(new GameEvent.PlayerDamaged(this, lives, source));
        }

        // Jika nyawa habis, Player dinonaktifkan dan tidak dapat melanjutkan permainan.
        if (lives <= 0) {
            setActive(false);
            invulnerable = false;
            invulnerableUntilTick = 0L;

            log.info("Player {} kehabisan nyawa", id);
            if (context != null) {
                context.getEventBus().publish(new GameEvent.PlayerDied(this));
            }
            return true;
        }

        // Respawn hanya memindahkan posisi, bukan mengembalikan seluruh atribut.
        // Dengan demikian, Power-Up yang sudah dikumpulkan tetap berlaku.
        setPosition(findRespawnPosition(context));

        // Memberikan perlindungan agar Player tidak langsung terkena damage lagi.
        // Perlindungan berakhir 1,5 detik (dalam tick) setelah respawn.
        long currentTick = context == null ? 0L : context.getTickCount();
        invulnerable = true;
        invulnerableUntilTick = currentTick + ticks(INVULNERABILITY_SECONDS);

        // Mengatur ulang jadwal pergerakan agar Player dapat bergerak
        // kembali setelah respawn tanpa harus menunggu interval sebelumnya.
        hasMoved = false;
        nextMoveTick = currentTick;

        log.info("Player {} respawn di {} dengan invulnerability 1,5 detik",
                id, getPosition());

        return true;
    }

    /**
     * Menangani damage yang berasal dari Explosion.
     *
     * Sebelum memberikan damage, method ini memeriksa apakah Explosion
     * tersebut sudah pernah memberikan damage kepada Player.
     * Identitas Explosion disimpan agar satu ledakan hanya dihitung sekali.
     *
     * <p><b>Sesuai spesifikasi:</b> F01.2.2 poin 2 (tidak kena damage berulang dari
     * aktivasi yang sama walau tetap berdiri di area ledakan) dan F03.2 poin 4 (bomb milik
     * sendiri tetap melukai, kecuali sedang invulnerable).
     *
     * @param explosion objek ledakan yang mengenai Player
     * @param context kondisi game saat ledakan terjadi
     * @return true jika Player menerima damage
     */
    public boolean hitByExplosion(Explosion explosion, GameContext context) {
        if (context != null) {
            lastContext = context;
        }

        // Ledakan yang sudah selesai tidak akan dicek lagi, jadi tidak perlu disimpan.
        explosionsTaken.removeIf(taken -> !taken.isActive());

        if (explosion == null || explosionsTaken.contains(explosion)) {
            return false;
        }

        // Player yang sedang kebal tidak mencatat ledakan ini, sehingga ledakan yang
        // masih berlangsung tetap bisa mengenai Player setelah invulnerability habis.
        if (!isActive() || !isAlive() || isInvulnerable()) {
            return false;
        }

        // Mencatat Explosion sebelum memproses damage agar tidak dihitung ulang.
        explosionsTaken.add(explosion);

        return takeDamage((Entity) explosion, context);
    }

    /**
     * Memeriksa apakah Player masih memiliki perlindungan dari damage.
     *
     * Perlindungan berakhir ketika tick permainan mencapai invulnerableUntilTick.
     * Method ini hanya membaca state, sehingga aman dipanggil oleh view
     * yang hanya memegang read lock.
     *
     * @return true jika Player masih kebal terhadap damage
     */
    public boolean isInvulnerable() {
        if (!invulnerable) {
            return false;
        }

        // Mengambil waktu permainan terakhir yang diketahui Player.
        long currentTick = lastContext == null
                ? 0L
                : lastContext.getTickCount();

        return currentTick < invulnerableUntilTick;
    }

    // ---- Waktu ----

    /**
     * Mengatur jumlah tick per detik sesuai config.
     *
     * @param ticksPerSecond jumlah tick dalam satu detik, harus positif
     */
    public void setTicksPerSecond(int ticksPerSecond) {
        if (ticksPerSecond <= 0) {
            throw new IllegalArgumentException("ticksPerSecond harus positif, didapat: " + ticksPerSecond);
        }
        this.ticksPerSecond = ticksPerSecond;
    }

    /** Mengambil jumlah tick per detik yang dipakai Player. */
    public int getTicksPerSecond() {
        return ticksPerSecond;
    }

    /** Mengubah durasi dalam detik menjadi tick, minimal 1 tick. */
    private int ticks(double seconds) {
        return Math.max(1, (int) Math.round(seconds * ticksPerSecond));
    }

    /**
     * Mencari posisi respawn yang dapat ditempati Player.
     *
     * Pencarian dimulai dari spawn menggunakan algoritma BFS
     * (Breadth-First Search), yaitu memeriksa posisi terdekat terlebih dahulu.
     *
     * Setiap posisi diperiksa apakah:
     * - Berada di dalam map.
     * - Dapat dilewati.
     * - Tidak ditempati block aktif.
     * - Tidak ditempati bomb aktif.
     * - Tidak ditempati Enemy aktif.
     * - Tidak ditempati Player lain.
     *
     * Jika spawn terhalang, BFS akan mencari tile kosong terdekat.
     * Ini adalah aturan F01.2.4 poin 3.
     *
     * @param context kondisi game saat respawn
     * @return posisi yang dapat digunakan untuk respawn
     */
    private Position findRespawnPosition(GameContext context) {
        Position spawn = getSpawnPosition();

        // Jika informasi map tidak tersedia, gunakan posisi spawn awal.
        if (context == null || context.getCurrentMap() == null) {
            return spawn;
        }

        GameMap map = context.getCurrentMap();
        // Queue menyimpan posisi yang akan diperiksa.
        Queue<Position> queue = new ArrayDeque<>();
        // Set visited menyimpan posisi yang sudah diperiksa
        // agar posisi yang sama tidak diproses berulang kali.
        Set<Position> visited = new HashSet<>();

        // Pencarian dimulai dari posisi spawn.
        queue.add(spawn);
        visited.add(spawn);

        // Selama masih ada posisi yang perlu diperiksa.
        while (!queue.isEmpty()) {
            Position candidate = queue.remove();

            // Jika posisi saat ini kosong dan dapat ditempati,
            // posisi tersebut digunakan sebagai tempat respawn.
            if (isRespawnTileAvailable(candidate, map, context)) {
                return candidate;
            }

            // Memasukkan tile di sekitar posisi saat ini ke antrean.
            // BFS akan memeriksa tile yang jaraknya lebih dekat terlebih dahulu.
            for (Direction dir : Direction.values()) {
                Position next = candidate.move(dir);

                // Hanya memasukkan posisi yang berada di dalam map
                // dan belum pernah diperiksa.
                if (map.isInside(next) && visited.add(next)) {
                    queue.add(next);
                }
            }
        }

        // Jika tidak ditemukan tile kosong, gunakan spawn sebagai fallback.
        return spawn;
    }

    /**
     * Memeriksa apakah suatu posisi dapat digunakan sebagai tempat respawn.
     *
     * Posisi harus berada di dalam map, dapat dilewati, dan tidak ditempati
     * oleh objek lain yang menghalangi Player.
     *
     * @param position posisi yang ingin diperiksa
     * @param map map permainan
     * @param context kondisi objek dalam permainan
     * @return true jika posisi tersedia untuk respawn
     */
    private boolean isRespawnTileAvailable(
            Position position,
            GameMap map,
            GameContext context
    ) {
        // Memastikan posisi berada di dalam map dan dapat dilewati.
        if (!map.isInside(position) || !map.isTraversableWithBomb(position)) {
            return false;
        }

        // Memeriksa keberadaan block aktif pada posisi tersebut.
        boolean block = context.getBlocks().stream()
                .anyMatch(b -> b.isActive()
                        && b.blocksMovement()
                        && b.getPosition().equals(position));

        // Memeriksa keberadaan bomb yang masih aktif.
        boolean bomb = context.getBombs().stream()
                .anyMatch(b -> b.isActive()
                        && b.getPosition().equals(position));

        // Memeriksa keberadaan Enemy yang masih aktif.
        boolean enemy = context.getEnemies().stream()
                .anyMatch(e -> e.isActive()
                        && e.getPosition().equals(position));

        // Memeriksa keberadaan Player lain pada posisi yang sama.
        boolean otherPlayer = context.getPlayers().stream()
                .anyMatch(p -> p != this
                        && p.isActive()
                        && p.isAlive()
                        && p.getPosition().equals(position));

        // Posisi hanya tersedia jika tidak ada penghalang di atas.
        return !block && !bomb && !enemy && !otherPlayer;
    }

    // ---- Getters ----
    // Method getter digunakan class lain untuk membaca atribut Player
    // tanpa mengubah nilainya secara langsung.

    /** Mengambil identitas Player. */
    public int getId() {
        return id;
    }

    /** Mengambil arah terakhir yang dihadapi Player. */
    public Direction getDirection() {
        return direction;
    }

    /** Mengambil jumlah nyawa Player saat ini. */
    public int getLives() {
        return lives;
    }

    /** Mengambil kapasitas maksimum bomb Player. */
    public int getBombCapacity() {
        return bombCapacity;
    }

    /** Mengambil jumlah bomb Player yang masih aktif. */
    public int getActiveBombs() {
        return activeBombs;
    }

    /** Mengambil jarak ledakan bomb Player. */
    public int getBlastRange() {
        return blastRange;
    }

    /** Mengambil kecepatan gerak Player. */
    public double getSpeed() {
        return speed;
    }

    /** Memeriksa apakah Player sudah mendapatkan Remote Detonator. */
    public boolean isRemoteUnlocked() {
        return remoteUnlocked;
    }

    /** Mengambil jenis bomb yang sedang dipilih untuk pemasangan berikutnya. */
    public BombType getSelectedBombType() {
        return selectedBombType;
    }

    /** Memeriksa apakah Player masih memiliki setidaknya satu nyawa. */
    public boolean isAlive() {
        return lives > 0;
    }

    // ---- F06 - Power-Up stat modifiers ----

    /** F06.2 Bomb Up: menambah bombCapacity sebanyak 1 hingga maksimum 3. */
    public void increaseBombCapacity() {
        if (bombCapacity < MAX_BOMB_CAPACITY) {
            bombCapacity++;
            log.info("Player {} bombCapacity meningkat menjadi {}", id, bombCapacity);
        }
    }

    /** F06.2 Fire Up: menambah blastRange sebanyak 1 hingga maksimum 5 tile. */
    public void increaseBlastRange() {
        if (blastRange < MAX_BLAST_RANGE) {
            blastRange++;
            log.info("Player {} blastRange meningkat menjadi {}", id, blastRange);
        }
    }

    /**
     * F06.2 Speed Up: menambah kecepatan gerak +50% dari kecepatan AWAL, maksimum +100%.
     *
     * <p>Contoh karakter standar (awal 1.0): 1.0 -&gt; 1.5 -&gt; 2.0 (mentok).
     * Contoh MEBEL (awal 1.25): 1.25 -&gt; 1.875 -&gt; 2.5 (mentok). Jadi aturan "+50% dari
     * kecepatan awal, maksimum 100%" tetap sama untuk semua karakter (BX3).
     */
    public void increaseSpeed() {
        double base = character.getBaseSpeed();
        double max = getMaxSpeed();
        if (speed < max) {
            speed = Math.min(speed + (SPEED_UP_FRACTION * base), max);
            log.info("Player {} speed meningkat menjadi {}", id, speed);
        }
    }

    /** Kecepatan maksimum karakter ini: 2 x kecepatan awal (F06.2, +100%). */
    public double getMaxSpeed() {
        return character.getBaseSpeed() * MAX_SPEED_MULTIPLIER;
    }

    /** F06.2 Remote Detonator: membuka kemampuan menggunakan Remote Bomb. */
    public void unlockRemote() {
        if (!remoteUnlocked) {
            remoteUnlocked = true;
            log.info("Player {} membuka kemampuan Remote Bomb", id);
        }
    }

    /** F06.2 Heart: menambah nyawa player sebanyak 1 hingga maksimum 5. */
    public void addLife() {
        if (lives < MAX_LIVES) {
            lives++;
            log.info("Player {} nyawa bertambah menjadi {}", id, lives);
        }
    }

    // ---- BX1 - Power-Up tambahan ----

    /** BX1 Shield: memberi satu Shield. Shield tidak bisa ditumpuk. */
    public void giveShield() {
        if (!shield) {
            shield = true;
            log.info("Player {} mendapat Shield", id);
        }
    }

    public boolean hasShield() {
        return shield;
    }

    /** BX1 Pierce Bomb: menaikkan level pierce, maksimum {@link #MAX_PIERCE_LEVEL}. */
    public void increasePierceLevel() {
        if (pierceLevel < MAX_PIERCE_LEVEL) {
            pierceLevel++;
            log.info("Player {} Pierce Bomb level {}", id, pierceLevel);
        }
    }

    public int getPierceLevel() {
        return pierceLevel;
    }

    /** BX1 Double Bomb: membuka kemampuan memasang dua bomb sekaligus. */
    public void unlockDoubleBomb() {
        if (!doubleBomb) {
            doubleBomb = true;
            log.info("Player {} membuka Double Bomb", id);
        }
    }

    public boolean hasDoubleBomb() {
        return doubleBomb;
    }

    /** BX1 Diagonal Blast: ledakan bomb milik player menyebar ke delapan arah. */
    public void unlockDiagonalBlast() {
        if (!diagonalBlast) {
            diagonalBlast = true;
            log.info("Player {} membuka Diagonal Blast", id);
        }
    }

    public boolean hasDiagonalBlast() {
        return diagonalBlast;
    }
}
