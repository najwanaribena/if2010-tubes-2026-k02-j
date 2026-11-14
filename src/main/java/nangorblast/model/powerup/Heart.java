package nangorblast.model.powerup;

import nangorblast.model.entity.Position;
import nangorblast.model.player.Player;

/**
 * F06.2 - Heart ('h').
 * Menambah nyawa player sebanyak 1 hingga maksimum 5.
 */
public class Heart extends PowerUp {

    public Heart(Position position) {
        super(position, PowerUpType.HEART);
    }

    @Override
    public void applyTo(Player player) {
        player.addLife();
    }
}
