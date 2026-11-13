package nangorblast.model.block;

import nangorblast.model.entity.Position;

/**
 * F04.2.3 - Block yang hanya hancur oleh Pumped Bomb (simbol 'R', khusus Green Garden).
 *
 * <p>TODO F04.2.3: hanya hancur oleh Explosion dari Pumped Bomb.
 */
public class ReinforcedBlock extends Block {

    public ReinforcedBlock(Position position) {
        super(position);
    }
}
