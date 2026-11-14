package nangorblast.model.player;

//Import Logger untuk mencatat aktivitas program(logging). 
import org.slf4j.Logger;

//Import LoggerFactory untuk membuat objek Logger.
import org.slf4j.LoggerFactory;

//Import class BombType yang digunakan untuk menentukan jenis bomb yang dipilih Player.
import nangorblast.model.bomb.BombType;

//Import class Direction yang digunakan untuk menyimpan arah atau gerakan Player.
import nangorblast.model.entity.Direction;

//Import class Entity yang merupakan parent class Player.
import nangorblast.model.entity.Entity;

//Import class Position yang digunakan untuk menentukan koordinat posisi Player pada map.
import nangorblast.model.entity.Position;

//Import class GameContext yang berisi konteks permainan yang diperlukan.
import nangorblast.model.game.GameContext;

/**
 * F01 - Player.
 *
 * <p>Atribut sesuai F01.1. {@code id} dipakai untuk membedakan player 1 dan player 2
 * (persiapan bonus B04 Local Multiplayer).
 *
 * <p>PENTING: {@link #reset()} hanya untuk RESTART (F00.4) karena mengembalikan semua stat.
 * Respawn setelah kehilangan nyawa (F01.2.4) TIDAK boleh memanggil reset(), sebab efek
 * Power-Up tetap berlaku setelah kehilangan nyawa (F06.3.5). Cukup pindahkan posisi ke spawn.
 *
 * <p>Method aksi ({@link #move}, {@link #placeBomb}, {@link #switchBombType}, {@link #detonate})
 * dipanggil oleh game loop sambil memegang write lock GameContext. Signature-nya jangan diubah
 * tanpa koordinasi; isi badannya bebas.
 *
 * <p>TODO: nyawa, respawn, invulnerable 1,5 detik.
 *
 * 
 */
public class Player extends Entity {

    private static final Logger log = LoggerFactory.getLogger(Player.class);

    public static final int INITIAL_LIVES = 3;
    public static final int MAX_LIVES = 5;
    public static final int INITIAL_BOMB_CAPACITY = 1;
    public static final int MAX_BOMB_CAPACITY = 3;
    public static final int INITIAL_BLAST_RANGE = 1;
    public static final int MAX_BLAST_RANGE = 5;
    public static final double INITIAL_SPEED = 1.0;
    /** F06.2 Speed Up: +50% per Power-Up, maksimum +100% dari kecepatan awal. */
    public static final double MAX_SPEED = 2.0;

    private final int id;
    private Direction direction;
    private int lives;
    private int bombCapacity;
    private int activeBombs;
    private int blastRange;
    private double speed;
    private boolean invulnerable;
    private boolean remoteUnlocked;
    /** F02.3 - jenis bomb untuk pemasangan berikutnya; default NORMAL. */
    private BombType selectedBombType;

    public Player(int id, Position spawnPosition) {
        super(spawnPosition);
        this.id = id;
        resetStats();
    }

    @Override
    public void reset() {
        super.reset();
        resetStats();
    }

    private void resetStats() {
        direction = Direction.DOWN;
        lives = INITIAL_LIVES;
        bombCapacity = INITIAL_BOMB_CAPACITY;
        activeBombs = 0;
        blastRange = INITIAL_BLAST_RANGE;
        speed = INITIAL_SPEED;
        invulnerable = false;
        remoteUnlocked = false;
        selectedBombType = BombType.NORMAL;
    }

    // ---- aksi player (dipanggil dari Command) ----

    /**
     * F01.2.1 - Bergerak satu tile ke arah {@code dir}.
     *
     * @return true jika player berpindah tile, false jika terhalang
     */
    public boolean move(Direction dir, GameContext context) {
        this.direction = dir;
        // TODO F01.2.1: cek tile tujuan (block, enemy, bomb aktif, batas map) dan kecepatan player
        log.debug("Player {} move {} (belum diimplementasikan)", id, dir);
        return false;
    }

    /**
     * F02.3.1 - Memasang bomb jenis {@link #getSelectedBombType()} di tile player.
     *
     * @return true jika bomb berhasil dipasang
     */
    public boolean placeBomb(GameContext context) {
        // TODO F02.3.1: cek kapasitas dan tile, buat bomb, tambahkan ke context.getBombs()
        log.debug("Player {} placeBomb {} (belum diimplementasikan)", id, selectedBombType);
        return false;
    }

    /** F02.3.2 - Mengganti jenis bomb untuk pemasangan berikutnya. */
    public void switchBombType() {
        // TODO F02.3.2: Normal -> Pumped (-> Remote jika remoteUnlocked) -> Normal
        log.debug("Player {} switchBombType (belum diimplementasikan)", id);
    }

    /**
     * F02.3.3 - Meledakkan semua Remote Bomb aktif milik player.
     *
     * @return true jika ada Remote Bomb yang diledakkan
     */
    public boolean detonate(GameContext context) {
        // TODO F02.3.3: picu semua Remote Bomb milik player ini
        log.debug("Player {} detonate (belum diimplementasikan)", id);
        return false;
    }

    // ---- getters ----

    public int getId() {
        return id;
    }

    public Direction getDirection() {
        return direction;
    }

    public int getLives() {
        return lives;
    }

    public int getBombCapacity() {
        return bombCapacity;
    }

    public int getActiveBombs() {
        return activeBombs;
    }

    public int getBlastRange() {
        return blastRange;
    }

    public double getSpeed() {
        return speed;
    }

    public boolean isInvulnerable() {
        return invulnerable;
    }

    public boolean isRemoteUnlocked() {
        return remoteUnlocked;
    }

    public BombType getSelectedBombType() {
        return selectedBombType;
    }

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

    /** F06.2 Speed Up: menambah kecepatan gerak +50% dari awal, maks +100% (2.0). */
    public void increaseSpeed() {
        if (speed < MAX_SPEED) {
            speed = Math.min(speed + (0.5 * INITIAL_SPEED), MAX_SPEED);
            log.info("Player {} speed meningkat menjadi {}", id, speed);
        }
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
}
