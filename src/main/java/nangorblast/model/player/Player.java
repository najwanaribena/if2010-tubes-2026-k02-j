package nangorblast.model.player;

import nangorblast.model.bomb.BombType;
import nangorblast.model.entity.Direction;
import nangorblast.model.entity.Entity;
import nangorblast.model.entity.Position;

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
 * <p>TODO: pergerakan, nyawa, respawn, invulnerable 1,5 detik, interaksi bomb, pemilihan jenis bomb.
 */
public class Player extends Entity {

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
}
