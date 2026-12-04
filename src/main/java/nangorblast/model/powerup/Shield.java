package nangorblast.model.powerup;

import nangorblast.model.entity.Position;
import nangorblast.model.player.Player;

/**
 * BX1 - Shield.
 *
 * <p>Menahan satu kali damage dari sumber apa pun (ledakan, musuh, serangan Draco). Setelah
 * menahan damage, Shield hilang dan player kebal sebentar seperti setelah respawn, tetapi
 * tidak kehilangan nyawa dan tidak berpindah posisi. Player hanya bisa memegang satu Shield.
 */
public class Shield extends PowerUp {

    public Shield(Position position) {
        super(position, PowerUpType.SHIELD);
    }

    @Override
    public void applyTo(Player player) {
        player.giveShield();
    }
}
