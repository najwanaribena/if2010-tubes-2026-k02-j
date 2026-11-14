package nangorblast.model.powerup;

import nangorblast.model.entity.Position;
import nangorblast.model.player.Player;

/**
 * F06.2 - Speed Up ('s').
 * Meningkatkan kecepatan pergerakan player sebesar 50% dari kecepatan awal dengan maksimum sebesar 100%.
 */
public class SpeedUp extends PowerUp {

    public SpeedUp(Position position) {
        super(position, PowerUpType.SPEED_UP);
    }

    @Override
    public void applyTo(Player player) {
        player.increaseSpeed();
    }
}
