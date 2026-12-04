package nangorblast.model.block;

import java.util.Optional;
import java.util.Random;

import nangorblast.model.bomb.BombType;
import nangorblast.model.entity.Position;
import nangorblast.model.game.GameContext;
import nangorblast.model.powerup.PowerUp;
import nangorblast.model.powerup.PowerUpType;

/**
 * F04.2.2 - Destructible Block (simbol 'D').
 *
 * <p>Blok rintangan yang dapat dihancurkan menggunakan Explosion dari bom jenis apa pun.
 * Menghentikan penyebaran ledakan pada tilenya.
 * Saat hancur, berpeluang 30% memunculkan Power-Up secara acak (F06.3.7) atau
 * memunculkan Power-Up yang sudah ditentukan di dalamnya (mis. Remote Detonator yang dijamin, F06.3.9).
 */
public class DestructibleBlock extends Block {

    private static final Random DEFAULT_RANDOM = new Random();

    private final PowerUpType guaranteedDrop;
    private final PowerUp guaranteedPowerUp;

    public DestructibleBlock(Position position) {
        this(position, (PowerUpType) null);
    }

    public DestructibleBlock(Position position, PowerUpType guaranteedDrop) {
        super(position);
        this.guaranteedDrop = guaranteedDrop;
        this.guaranteedPowerUp = null;
    }

    public DestructibleBlock(Position position, PowerUp guaranteedPowerUp) {
        super(position);
        this.guaranteedDrop = guaranteedPowerUp != null ? guaranteedPowerUp.getType() : null;
        this.guaranteedPowerUp = guaranteedPowerUp;
    }

    @Override
    public char getSymbol() {
        return 'D';
    }

    @Override
    public boolean isDestructible() {
        return true;
    }

    @Override
    public boolean canBeDestroyedBy(BombType bombType) {
        return bombType != null;
    }

    /**
     * Menghancurkan blok ini dan menentukan apakah muncul Power-Up.
     *
     * @return {@link Optional} berisi Power-Up jika drop terjadi, atau empty jika tidak
     */
    public Optional<PowerUp> destroy() {
        return destroy(DEFAULT_RANDOM);
    }

    /**
     * Menghancurkan blok ini menggunakan generator acak tertentu.
     *
     * @param random sumber keacakan
     * @return {@link Optional} berisi Power-Up jika drop terjadi, atau empty jika tidak
     */
    public Optional<PowerUp> destroy(Random random) {
        return destroy(random, PowerUp.DROP_CHANCE);
    }

    /** BX2 - Menghancurkan blok dengan peluang drop sesuai tingkat kesulitan. */
    public Optional<PowerUp> destroy(Random random, double dropChance) {
        if (!isActive()) {
            return Optional.empty();
        }
        setActive(false);

        if (guaranteedPowerUp != null) {
            return Optional.of(guaranteedPowerUp);
        }
        if (guaranteedDrop != null) {
            return Optional.of(PowerUp.create(guaranteedDrop, getPosition()));
        }
        return PowerUp.trySpawnFromBlock(getPosition(), random, dropChance);
    }

    @Override
    public boolean onExplosion(BombType bombType, GameContext context) {
        return onExplosion(bombType, context, DEFAULT_RANDOM);
    }

    /**
     * Menangani dampak ledakan bom terhadap blok ini dengan kontrol random generator.
     */
    public boolean onExplosion(BombType bombType, GameContext context, Random random) {
        if (!isActive()) {
            return false;
        }
        if (canBeDestroyedBy(bombType)) {
            double chance = context == null ? PowerUp.DROP_CHANCE : context.getDifficulty().getDropChance();
            Optional<PowerUp> dropped = destroy(random, chance);
            if (dropped.isPresent() && context != null) {
                context.getPowerUps().add(dropped.get());
            }
            return true;
        }
        return false;
    }

    public Optional<PowerUpType> getGuaranteedDrop() {
        return Optional.ofNullable(guaranteedDrop);
    }
}
