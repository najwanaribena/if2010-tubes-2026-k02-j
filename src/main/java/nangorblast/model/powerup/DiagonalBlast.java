package nangorblast.model.powerup;

import nangorblast.model.entity.Position;
import nangorblast.model.player.Player;

/**
 * BX1 - Diagonal Blast.
 *
 * <p>Ledakan bomb milik player menyebar ke delapan arah: empat arah wajib (F03.2) ditambah empat
 * arah diagonal. Jangkauan dan Pierce Bomb juga berlaku di arah diagonal.
 */
public class DiagonalBlast extends PowerUp {

    public DiagonalBlast(Position position) {
        super(position, PowerUpType.DIAGONAL_BLAST);
    }

    @Override
    public void applyTo(Player player) {
        player.unlockDiagonalBlast();
    }
}
