package nangorblast.model.powerup;

import nangorblast.model.entity.Position;
import nangorblast.model.player.Player;

/**
 * BX1 - Double Bomb.
 *
 * <p>Setiap kali memasang bomb, player memasang dua bomb sekaligus: satu di bawah kaki dan satu
 * di tile depan sesuai arah hadap. Bomb kedua tetap memakai slot bombCapacity, jadi hanya
 * dipasang jika masih ada slot dan tile depannya kosong.
 */
public class DoubleBomb extends PowerUp {

    public DoubleBomb(Position position) {
        super(position, PowerUpType.DOUBLE_BOMB);
    }

    @Override
    public void applyTo(Player player) {
        player.unlockDoubleBomb();
    }
}
