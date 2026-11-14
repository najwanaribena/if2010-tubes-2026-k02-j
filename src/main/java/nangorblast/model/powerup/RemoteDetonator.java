package nangorblast.model.powerup;

import nangorblast.model.entity.Position;
import nangorblast.model.player.Player;

/**
 * F06.2 - Remote Detonator ('r').
 * Membuka kemampuan menggunakan dan meledakkan Remote Bomb.
 */
public class RemoteDetonator extends PowerUp {

    public RemoteDetonator(Position position) {
        super(position, PowerUpType.REMOTE_DETONATOR);
    }

    @Override
    public void applyTo(Player player) {
        player.unlockRemote();
    }
}
