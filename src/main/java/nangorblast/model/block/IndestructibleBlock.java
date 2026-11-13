package nangorblast.model.block;

import nangorblast.model.entity.Position;

/**
 * F04.2.1 - Block yang tidak dapat dihancurkan (simbol '#').
 *
 * <p>TODO F04.2.1: menghalangi pergerakan dan menghentikan Explosion.
 */
public class IndestructibleBlock extends Block {

    public IndestructibleBlock(Position position) {
        super(position);
    }
}
