package nangorblast.model.powerup;

import nangorblast.model.entity.Position;
import nangorblast.model.player.Player;

/**
 * F06.2 - Fire Up ('f').
 * Meningkatkan blastRange sebanyak 1 hingga maksimum 5 tile.
 */
public class FireUp extends PowerUp {

    public FireUp(Position position) {
        super(position, PowerUpType.FIRE_UP);
    }

    @Override
    public void applyTo(Player player) {
        player.increaseBlastRange();
    }
}
