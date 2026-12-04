package nangorblast.model.powerup;

import java.util.Optional;
import java.util.Random;

import nangorblast.model.entity.Entity;
import nangorblast.model.entity.Position;
import nangorblast.model.player.Player;

/**
 * F06 - Power-Up.
 *
 * <p>Item yang memberikan peningkatan kemampuan kepada player saat diambil.
 * Atribut sesuai F06.1 (position dan active diwarisi dari {@link Entity}).
 *
 * <h2>Aturan F06.3:</h2>
 * <ul>
 *   <li>Player memperoleh Power-Up ketika memasuki tile tempat Power-Up berada.</li>
 *   <li>Power-Up yang telah diambil menjadi nonaktif dan dihapus dari map.</li>
 *   <li>Power-Up tidak dapat diambil oleh musuh.</li>
 *   <li>Efek Power-Up bersifat permanen dan tidak hilang ketika player kehilangan nyawa.</li>
 *   <li>Destructible Block memiliki peluang 30% memunculkan Power-Up acak saat hancur.</li>
 * </ul>
 */
public abstract class PowerUp extends Entity {

    /** F06.3.7 - Probabilitas kemunculan Power-Up dari Destructible Block (30%). */
    public static final double DROP_CHANCE = 0.30;

    private static final Random DEFAULT_RANDOM = new Random();

    private final PowerUpType type;

    protected PowerUp(Position position, PowerUpType type) {
        super(position);
        this.type = type;
    }

    public PowerUpType getType() {
        return type;
    }

    /**
     * F06.2 - Menerapkan efek Power-Up ke pemain.
     *
     * @param player pemain yang mengambil item
     */
    public abstract void applyTo(Player player);

    /**
     * Factory method untuk membuat instance Power-Up konkret berdasarkan jenisnya.
     */
    public static PowerUp create(PowerUpType type, Position position) {
        return switch (type) {
            case BOMB_UP -> new BombUp(position);
            case FIRE_UP -> new FireUp(position);
            case SPEED_UP -> new SpeedUp(position);
            case REMOTE_DETONATOR -> new RemoteDetonator(position);
            case HEART -> new Heart(position);
            case SHIELD -> new Shield(position);
            case PIERCE_BOMB -> new PierceBomb(position);
            case DOUBLE_BOMB -> new DoubleBomb(position);
            case DIAGONAL_BLAST -> new DiagonalBlast(position);
        };
    }

    /**
     * F06.3.8 - Memilih satu jenis Power-Up secara acak dari seluruh jenis yang tersedia.
     */
    public static PowerUp random(Position position) {
        return random(position, DEFAULT_RANDOM);
    }

    /**
     * Memilih satu jenis Power-Up secara acak menggunakan instance {@link Random} tertentu.
     */
    public static PowerUp random(Position position, Random random) {
        PowerUpType[] types = PowerUpType.values();
        PowerUpType selected = types[random.nextInt(types.length)];
        return create(selected, position);
    }

    /**
     * F06.3.7 - Mencoba memunculkan Power-Up saat Destructible Block hancur dengan probabilitas 30%.
     *
     * @param position posisi blok yang hancur
     * @param random sumber keacakan
     * @return {@link Optional} berisi Power-Up jika drop berhasil, atau empty jika tidak
     */
    public static Optional<PowerUp> trySpawnFromBlock(Position position, Random random) {
        return trySpawnFromBlock(position, random, DROP_CHANCE);
    }

    /**
     * BX2 - Sama seperti {@link #trySpawnFromBlock(Position, Random)}, tetapi peluangnya mengikuti
     * tingkat kesulitan.
     *
     * @param chance peluang drop antara 0 dan 1
     */
    public static Optional<PowerUp> trySpawnFromBlock(Position position, Random random, double chance) {
        if (random.nextDouble() < chance) {
            return Optional.of(random(position, random));
        }
        return Optional.empty();
    }

    /**
     * F06.3.1 - Memeriksa dan mengambil Power-Up yang berada pada koordinat pemain saat ini.
     *
     * @param player pemain yang sedang bergerak
     * @param powerUps daftar power-up yang ada di map
     * @return Power-Up yang berhasil diambil, atau {@code null} jika tidak ada yang diambil
     */
    public static PowerUp collectIfPresent(Player player, Iterable<PowerUp> powerUps) {
        if (player == null || !player.isActive() || !player.isAlive()) {
            return null;
        }
        for (PowerUp pu : powerUps) {
            if (pu.isActive() && pu.getPosition().equals(player.getPosition())) {
                pu.applyTo(player);
                pu.setActive(false);
                return pu;
            }
        }
        return null;
    }
}
