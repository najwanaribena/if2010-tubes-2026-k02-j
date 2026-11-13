package nangorblast.model.block;

import nangorblast.model.entity.Position;

/**
 * F04.2.2 - Block yang hancur oleh Explosion (simbol 'D').
 *
 * <p>TODO F04.2.2: hancur oleh Explosion, peluang 30% menghasilkan Power-Up (F06.3.7).
 */
public class DestructibleBlock extends Block {

    public DestructibleBlock(Position position) {
        super(position);
    }
}
