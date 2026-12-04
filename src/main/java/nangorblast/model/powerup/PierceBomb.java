package nangorblast.model.powerup;

import nangorblast.model.entity.Position;
import nangorblast.model.player.Player;

/**
 * BX1 - Pierce Bomb.
 *
 * <p>Bisa ditumpuk sampai dua level. Level 1: ledakan menembus Destructible Block (block tetap
 * hancur) dan terus menyebar sampai batas blastRange. Level 2: ledakan menyebar sampai ujung
 * map. Indestructible Block selalu menghentikan ledakan, dan Reinforced Block tetap hanya
 * hancur oleh Pumped Bomb.
 */
public class PierceBomb extends PowerUp {

    public PierceBomb(Position position) {
        super(position, PowerUpType.PIERCE_BOMB);
    }

    @Override
    public void applyTo(Player player) {
        player.increasePierceLevel();
    }
}
