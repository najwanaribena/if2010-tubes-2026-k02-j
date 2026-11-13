package nangorblast.model.powerup;

import nangorblast.model.entity.Entity;
import nangorblast.model.entity.Position;
import nangorblast.model.player.Player;

/**
 * F06 - Power-Up.
 *
 * <p>Atribut sesuai F06.1. Setiap jenis Power-Up meng-override {@link #applyTo(Player)}.
 *
 * <p>TODO: subclass per jenis dan efeknya ke player (perhatikan batas maksimum F01.1).
 */
public abstract class PowerUp extends Entity {

    private final PowerUpType type;

    protected PowerUp(Position position, PowerUpType type) {
        super(position);
        this.type = type;
    }

    public PowerUpType getType() {
        return type;
    }

    /** Efek Power-Up ketika diambil oleh player. */
    public abstract void applyTo(Player player);
}
