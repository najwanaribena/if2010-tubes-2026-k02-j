package nangorblast.model.block;

import nangorblast.model.bomb.BombType;
import nangorblast.model.entity.Position;
import nangorblast.model.game.GameContext;

/**
 * F04.2.3 - Reinforced Block (simbol 'R', kawasan Green Garden).
 *
 * <p>Blok struktur batu kuno yang hanya dapat dihancurkan menggunakan Pumped Bomb.
 * Ledakan dari Normal Bomb atau Remote Bomb tidak dapat menghancurkan blok ini.
 * Menghalangi pergerakan player dan enemy serta menghentikan ledakan sampai berhasil dihancurkan.
 */
public class ReinforcedBlock extends Block {

    public ReinforcedBlock(Position position) {
        super(position);
    }

    @Override
    public char getSymbol() {
        return 'R';
    }

    @Override
    public boolean isDestructible() {
        return true;
    }

    @Override
    public boolean canBeDestroyedBy(BombType bombType) {
        return bombType == BombType.PUMPED;
    }

    @Override
    public boolean onExplosion(BombType bombType, GameContext context) {
        if (!isActive()) {
            return false;
        }
        if (canBeDestroyedBy(bombType)) {
            setActive(false);
            return true;
        }
        return false;
    }
}
