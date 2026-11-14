package nangorblast.model.block;

import nangorblast.model.bomb.BombType;
import nangorblast.model.entity.Position;
import nangorblast.model.game.GameContext;

/**
 * F04.2.1 - Indestructible Block (simbol '#').
 *
 * <p>Blok permanen yang tidak dapat dihancurkan oleh senjata apa pun.
 * Menghalangi pergerakan player dan enemy, menghentikan penyebaran ledakan,
 * dan tidak dapat ditempati bom.
 */
public class IndestructibleBlock extends Block {

    public IndestructibleBlock(Position position) {
        super(position);
    }

    @Override
    public char getSymbol() {
        return '#';
    }

    @Override
    public boolean isDestructible() {
        return false;
    }

    @Override
    public boolean canBeDestroyedBy(BombType bombType) {
        return false;
    }

    @Override
    public boolean onExplosion(BombType bombType, GameContext context) {
        return false;
    }
}
