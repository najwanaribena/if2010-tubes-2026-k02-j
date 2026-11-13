package nangorblast.model.block;

import nangorblast.model.entity.Entity;
import nangorblast.model.entity.Position;

/**
 * F04 - Block.
 *
 * <p>Atribut sesuai F04.1 (position, active sudah ada di Entity).
 * Turunkan menjadi IndestructibleBlock, DestructibleBlock, ReinforcedBlock.
 *
 * <p>TODO: aturan hancur per jenis, drop Power-Up dari Destructible Block,
 * Reinforced Block hanya hancur oleh Pumped Bomb (Green Garden).
 */
public abstract class Block extends Entity {

    protected Block(Position position) {
        super(position);
    }
}
