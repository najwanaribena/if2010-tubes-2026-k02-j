package nangorblast.model.powerup;

import nangorblast.model.entity.Position;
import nangorblast.model.player.Player;

/**
 * F06.2 - Bomb Up ('+').
 * Meningkatkan bombCapacity sebanyak 1 hingga maksimum 3.
 */
public class BombUp extends PowerUp {

    public BombUp(Position position) {
        super(position, PowerUpType.BOMB_UP);
    }

    @Override
    public void applyTo(Player player) {
        player.increaseBombCapacity();
    }
}
