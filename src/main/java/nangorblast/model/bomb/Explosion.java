package nangorblast.model.bomb;

import java.util.ArrayList;
import java.util.List;

import nangorblast.model.block.Block;
import nangorblast.model.enemy.Enemy;
import nangorblast.model.entity.Entity;
import nangorblast.model.entity.Position;
import nangorblast.model.entity.Tickable;
import nangorblast.model.game.GameContext;
import nangorblast.model.map.GameMap;
import nangorblast.model.player.Player;

/**
 * F03 - Explosion.
 *
 * Explosion merupakan objek yang muncul ketika sebuah bomb meledak.
 *
 * Ledakan menyebar dari posisi bomb ke empat arah:
 * atas, bawah, kiri, dan kanan.
 *
 * Ledakan dapat mengenai Player, Enemy, dan Bomb lain.
 * Ledakan juga dapat menghancurkan block tertentu.
 * Penyebaran ledakan berhenti ketika mengenai block yang
 * menghalangi ledakan atau mencapai batas map.
 *
 * Tile tempat block berada tidak termasuk area yang terkena ledakan.
 *
 * <p><b>Penjelasan sederhana:</b> Explosion adalah "api" yang muncul setelah bomb meledak.
 * Api ini menyala 0,5 detik dalam bentuk tanda tambah (+). Siapa pun yang berdiri di api
 * akan terluka, block tertentu hancur, dan bomb lain yang terkena ikut meledak.
 *
 * <p><b>Kesesuaian dengan spesifikasi F03.1</b> (atribut wajib): position (pusat ledakan,
 * dari {@link Entity}), blastRange, duration ({@code remainingTicks}), owner, active.
 *
 * <p><b>Peta aturan F03.2 ke kode:</b>
 * <ul>
 *   <li>poin 1 - durasi 0,5 detik, menyebar atas/bawah/kiri/kanan + tengah:
 *       {@link #tick} dan {@link #calculateAffectedTiles}.</li>
 *   <li>poin 2 &amp; 7 - berhenti di Indestructible Block, tile block-nya tidak ikut terbakar.</li>
 *   <li>poin 3 - mengenai player, Normal Enemy, Boss, dan bomb aktif; Power-Up TIDAK
 *       terkena (Power-Up tidak pernah diperiksa di sini).</li>
 *   <li>poin 4 - pemilik bomb tetap terluka oleh bomb sendiri, kecuali invulnerable
 *       (dicek di Player.hitByExplosion).</li>
 *   <li>poin 5 - Normal Enemy selalu kena, Boss hanya saat rentan (Enemy/BossEnemy.hitByExplosion).</li>
 *   <li>poin 6 - chain reaction dibatasi; lihat penjelasan di {@link #applyExplosionEffects}.</li>
 *   <li>poin 8 &amp; 9 - Destructible Block hancur, api berhenti di situ, dan tile-nya tidak
 *       ikut terbakar (setelah hancur tile bisa dilalui).</li>
 *   <li>poin 10 &amp; 11 - Reinforced Block menghentikan api semua jenis bomb, tapi hanya
 *       hancur oleh Pumped Bomb.</li>
 *   <li>poin 12-14 - Gate, Water Tile, dan Ice Tile tidak ada di map Green Garden (map
 *       kelompok kami), jadi tidak ada tile lingkungan yang mengubah penyebaran api.</li>
 * </ul>
 */
public class Explosion extends Entity implements Tickable {

    /**
     * Player yang memasang bomb penyebab ledakan.
     * Digunakan untuk mengembalikan kapasitas bomb setelah ledakan selesai.
     */
    private final Player owner;

    /**
     * Jenis bomb yang menghasilkan ledakan.
     * Digunakan untuk menentukan efek ledakan terhadap block dan entity.
     */
    private final BombType sourceType;

    /**
     * Jarak maksimal penyebaran ledakan dari posisi pusat bomb.
     */
    private final int blastRange;

    /** BX1 - Level Pierce Bomb: 0 normal, 1 tembus block, 2 sampai ujung map. */
    private final int pierceLevel;

    /** BX1 - Ledakan juga menyebar ke empat arah diagonal. */
    private final boolean diagonalBlast;

    /**
     * Sisa durasi ledakan dalam satuan tick.
     * Nilai ini akan berkurang setiap kali method tick() dijalankan.
     */
    private int remainingTicks;

    /**
     * Daftar posisi tile yang terkena ledakan.
     * Daftar ini digunakan untuk menentukan entity mana yang terkena efek ledakan.
     */
    private final List<Position> affectedTiles = new ArrayList<>();

    /**
     * Penanda agar efek ledakan hanya diterapkan satu kali.
     * Tanpa penanda ini, damage bisa diberikan berulang kali setiap tick.
     */
    private boolean effectsApplied;

    /**
     * Penanda agar kapasitas bomb milik Player hanya dikembalikan satu kali.
     * Mencegah kapasitas bomb bertambah berkali-kali ketika ledakan selesai.
     */
    private boolean bombSlotReleased;

    /**
     * Membuat objek Explosion baru.
     *
     * @param center posisi pusat ledakan, yaitu posisi awal bomb
     * @param owner Player pemilik bomb
     * @param sourceType jenis bomb yang menghasilkan ledakan
     * @param blastRange jarak maksimal penyebaran ledakan
     * @param durationTicks lama ledakan berlangsung dalam tick
     */
    public Explosion(
            Position center,
            Player owner,
            BombType sourceType,
            int blastRange,
            int durationTicks
    ) {
        this(center, owner, sourceType, blastRange, durationTicks, 0, false);
    }

    /**
     * BX1 - Constructor dengan efek Power-Up tambahan.
     *
     * @param pierceLevel 0 normal, 1 menembus block yang hancur, 2 sampai ujung map
     * @param diagonalBlast true jika ledakan juga menyebar diagonal
     */
    public Explosion(
            Position center,
            Player owner,
            BombType sourceType,
            int blastRange,
            int durationTicks,
            int pierceLevel,
            boolean diagonalBlast
    ) {
        // Mengirim posisi awal ledakan ke parent class Entity.
        super(center);

        // Memastikan bomb memiliki pemilik dan jenis bomb yang valid.
        if (owner == null || sourceType == null) {
            throw new IllegalArgumentException("Owner dan source type tidak boleh null");
        }

        // Jarak dan durasi ledakan harus bernilai positif.
        if (blastRange < 1 || durationTicks < 1) {
            throw new IllegalArgumentException("Blast range dan durasi harus positif");
        }

        this.owner = owner;
        this.sourceType = sourceType;
        this.blastRange = blastRange;
        this.remainingTicks = durationTicks;
        this.pierceLevel = Math.max(0, pierceLevel);
        this.diagonalBlast = diagonalBlast;

        // Pada awalnya efek ledakan belum diterapkan dan kapasitas belum dikembalikan.
        this.effectsApplied = false;
        this.bombSlotReleased = false;
    }

    /**
     * F03 - Memperbarui kondisi ledakan setiap tick.
     *
     * Efek ledakan, seperti memberikan damage, menghancurkan block,
     * dan memicu chain reaction, hanya dijalankan satu kali pada awal ledakan.
     *
     * Setelah itu, durasi ledakan terus berkurang sampai habis.
     * Ketika durasi habis, ledakan dinonaktifkan dan kapasitas bomb
     * dikembalikan kepada Player pemiliknya.
     */
    @Override
    public void tick(GameContext context) {

        // Ledakan yang sudah tidak aktif tidak perlu diperbarui lagi.
        if (!isActive()) {
            return;
        }

        // Efek ledakan hanya dihitung dan diterapkan pada tick pertama.
        if (!effectsApplied) {

            // Menentukan seluruh tile yang terkena penyebaran ledakan.
            calculateAffectedTiles(context);

            // Memberikan efek ledakan kepada Player, Enemy, dan Bomb lain.
            applyExplosionEffects(context);

            // Menandai bahwa efek ledakan sudah diterapkan.
            effectsApplied = true;
        } else {
            // Player yang berjalan masuk ke tile ledakan selama 0,5 detik tetap terkena (F03.2.3).
            // Enemy memeriksa ledakan sendiri di Enemy.tick; hitByExplosion() pada Player
            // menjamin satu ledakan hanya memberi damage satu kali per Player.
            hitPlayersInArea(context);
        }

        // Mengurangi sisa waktu ledakan sebanyak satu tick.
        remainingTicks--;

        // Jika durasi sudah habis, ledakan tidak aktif lagi.
        if (remainingTicks <= 0) {
            setActive(false);

            // Mengembalikan satu slot kapasitas bomb kepada pemiliknya.
            // Pemeriksaan ini memastikan kapasitas hanya dikembalikan satu kali.
            if (!bombSlotReleased) {
                owner.releaseBomb();
                bombSlotReleased = true;
            }
        }
    }

    /**
     * Menghitung seluruh tile yang terkena ledakan.
     *
     * Ledakan dimulai dari posisi pusat bomb, kemudian menyebar
     * ke atas, bawah, kiri, dan kanan sesuai blastRange.
     *
     * Jika menemukan block, block tersebut menerima efek ledakan.
     * Namun, tile tempat block berada tidak dimasukkan ke affectedTiles.
     */
    private void calculateAffectedTiles(GameContext context) {

        // Mengosongkan daftar sebelum menghitung area ledakan.
        affectedTiles.clear();

        // Mengambil posisi awal bomb sebagai pusat ledakan.
        Position center = getPosition();

        // Tile pusat selalu menjadi bagian dari area ledakan.
        affectedTiles.add(center);

        // F03.2 poin 1: empat arah wajib. BX1 Diagonal Blast menambah empat arah diagonal.
        // Setiap arah ditulis sebagai pergeseran (dx, dy) per tile.
        List<int[]> steps = new ArrayList<>(List.of(
                new int[] {0, -1}, new int[] {0, 1}, new int[] {-1, 0}, new int[] {1, 0}));
        if (diagonalBlast) {
            steps.addAll(List.of(
                    new int[] {-1, -1}, new int[] {1, -1}, new int[] {-1, 1}, new int[] {1, 1}));
        }

        GameMap map = context.getCurrentMap();
        // BX1 Pierce level 2: ledakan menjalar sampai ujung map.
        int reach = pierceLevel >= 2 && map != null
                ? Math.max(GameMap.WIDTH, GameMap.HEIGHT)
                : blastRange;

        // Menghitung penyebaran ledakan untuk setiap arah.
        for (int[] step : steps) {

            // Ledakan bergerak satu tile demi satu tile sampai mencapai jangkauannya.
            for (int distance = 1; distance <= reach; distance++) {

                // Menentukan posisi tile yang sedang diperiksa.
                Position target = new Position(
                        center.x() + step[0] * distance,
                        center.y() + step[1] * distance);

                // Jika posisi berada di luar map, penyebaran pada arah ini dihentikan.
                if (map == null || !map.isInside(target)) {
                    break;
                }

                // Memeriksa apakah terdapat block aktif pada tile tujuan.
                Block blockingBlock = findBlockAt(context, target);

                if (blockingBlock != null) {

                    // F03.2 poin 2, 7, 8, 9, 10, 11 - block selalu menghentikan api.
                    // Indestructible: tidak hancur. Destructible: hancur. Reinforced: hancur
                    // hanya jika sourceType == PUMPED. Ketiganya: tile block TIDAK ikut
                    // terbakar, karena `break` di bawah terjadi sebelum affectedTiles.add().
                    //
                    // Menyimpan kondisi block sebelum terkena ledakan.
                    // Hal ini penting karena block bisa hancur setelah menerima ledakan.
                    boolean stopsExplosion = blockingBlock.stopsExplosion();

                    // Memberikan efek ledakan kepada block.
                    boolean destroyed = blockingBlock.onExplosion(sourceType, context);

                    // BX1 Pierce Bomb: block yang hancur tidak menghentikan api, jadi
                    // ledakan menembus dan terus menyebar. Block yang tidak hancur
                    // (Indestructible, atau Reinforced tanpa Pumped Bomb) tetap menghentikan.
                    if (pierceLevel > 0 && destroyed) {
                        affectedTiles.add(target);
                        continue;
                    }

                    // Jika block menghalangi ledakan, penyebaran pada arah ini berhenti.
                    if (stopsExplosion) {
                        break;
                    }
                }

                // Jika tile tidak menghalangi ledakan, masukkan ke area ledakan.
                affectedTiles.add(target);
            }
        }
    }

    /**
     * Menerapkan efek ledakan kepada entity yang berada di area ledakan.
     *
     * Efek yang diterapkan meliputi:
     * 1. Memberikan damage kepada Player.
     * 2. Memberikan damage kepada Enemy dan Boss.
     * 3. Memicu ledakan Bomb lain melalui chain reaction.
     */
    private void applyExplosionEffects(GameContext context) {

        // F03.2 poin 3 & 4: Player yang berada di area ledakan terluka,
        // termasuk pemilik bombnya sendiri.
        hitPlayersInArea(context);

        // Memeriksa seluruh Enemy dan Boss yang ada di dalam game.
        for (Enemy enemy : context.getEnemies()) {

            // Enemy yang sudah tidak aktif tidak menerima efek ledakan.
            if (!enemy.isActive()) {
                continue;
            }

            // Memeriksa apakah posisi Enemy termasuk area ledakan.
            if (affectedTiles.contains(enemy.getPosition())) {

                // F03.2 poin 5: Normal Enemy selalu kena; Boss hanya jika sedang rentan
                // (aturan rentan diperiksa di dalam BossEnemy, bukan di sini).
                enemy.hitByExplosion(this, context);
            }
        }

        // Chain reaction (F02.3 poin 7 & F03.2 poin 6):
        // Bomb lain yang berada di area ledakan akan langsung dipicu.
        // List.copyOf digunakan agar daftar bomb dapat diperiksa dengan aman
        // meskipun ada bomb yang berubah status saat proses berlangsung.
        //
        // Kenapa rantai ledakan tidak bisa membuat game macet (F03.2 poin 6)?
        // 1. Setiap bomb hanya bisa meledak SEKALI (penanda `detonated` di Bomb.detonate),
        //    jadi rantai tidak bisa berputar-putar tanpa akhir.
        // 2. Jumlah bomb terbatas oleh bombCapacity (maks. 3 per player), jadi panjang
        //    rantai paling banyak sebanyak jumlah bomb di map.
        // 3. Bomb yang terpicu tidak langsung memproses ledakannya di sini (tidak rekursif).
        //    Explosion barunya hanya dimasukkan ke daftar dan diproses pada tick berikutnya
        //    oleh thread bomb-map-loop. Satu tick hanya memproses satu "lapis" rantai,
        //    sehingga tidak ada pemanggilan berlapis yang bisa membuat program hang.
        for (Bomb bomb : List.copyOf(context.getBombs())) {

            // Melewati bomb yang null atau sudah tidak aktif.
            if (bomb == null || !bomb.isActive()) {
                continue;
            }

            // Memeriksa apakah posisi bomb lain terkena ledakan.
            if (affectedTiles.contains(bomb.getPosition())) {

                // Memicu ledakan bomb tersebut tanpa menunggu fuse selesai.
                bomb.detonate(context);
            }
        }
    }

    /**
     * Memberikan damage kepada setiap Player hidup yang berada di area ledakan.
     * Aman dipanggil berulang: Player menolak ledakan yang sama untuk kedua kalinya.
     */
    private void hitPlayersInArea(GameContext context) {
        for (Player player : context.getPlayers()) {

            // Player yang tidak aktif atau sudah tidak memiliki nyawa dilewati.
            if (!player.isActive() || !player.isAlive()) {
                continue;
            }

            // Memeriksa apakah posisi Player termasuk area ledakan.
            if (affectedTiles.contains(player.getPosition())) {
                player.hitByExplosion(this, context);
            }
        }
    }

    /**
     * Mencari block aktif pada posisi tile tertentu.
     *
     * Method ini digunakan saat menghitung penyebaran ledakan
     * untuk mengetahui apakah terdapat block yang menghalangi ledakan.
     *
     * @param context kondisi game yang sedang berjalan
     * @param position posisi tile yang ingin diperiksa
     * @return block aktif yang ditemukan, atau null jika tidak ada
     */
    private Block findBlockAt(GameContext context, Position position) {

        // Memeriksa seluruh block yang terdaftar di dalam game.
        for (Block block : context.getBlocks()) {

            // Block harus masih aktif dan berada di posisi yang dicari.
            if (block.isActive() && block.getPosition().equals(position)) {
                return block;
            }
        }

        // Mengembalikan null jika tidak ditemukan block pada posisi tersebut.
        return null;
    }

    /**
    * Mengembalikan daftar posisi tile yang terkena ledakan.
    *
    * Sebelum ledakan menjalankan tick pertamanya, posisi pusat
    * tetap dianggap terkena ledakan.
    *
    * Setelah area ledakan dihitung, method ini mengembalikan
    * seluruh tile yang terkena ledakan.
    */
    public List<Position> getAffectedTiles() {

        // Sebelum perhitungan area ledakan, hanya tile pusat yang diketahui.
        if (affectedTiles.isEmpty()) {
            return List.of(getPosition());
        }

        // Mengembalikan salinan daftar agar tidak bisa diubah dari luar.
        return List.copyOf(affectedTiles);
    }

    /** Mengembalikan Player pemilik bomb yang menghasilkan ledakan. */
    public Player getOwner() {
        return owner;
    }

    /** Mengembalikan jenis bomb yang menghasilkan ledakan. */
    public BombType getSourceType() {
        return sourceType;
    }

    /** Mengembalikan jarak maksimal penyebaran ledakan. */
    public int getBlastRange() {
        return blastRange;
    }

    /** BX1 - Level Pierce Bomb ledakan ini. */
    public int getPierceLevel() {
        return pierceLevel;
    }

    /** BX1 - Apakah ledakan ini juga menyebar diagonal. */
    public boolean hasDiagonalBlast() {
        return diagonalBlast;
    }

    /** Mengembalikan sisa durasi ledakan dalam satuan tick. */
    public int getRemainingTicks() {
        return remainingTicks;
    }
}
