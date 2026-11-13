package nangorblast.model.bomb;

import java.util.List;

import nangorblast.model.entity.Entity;
import nangorblast.model.entity.Position;
import nangorblast.model.entity.Tickable;
import nangorblast.model.game.GameContext;
import nangorblast.model.player.Player;

/**
 * F03 - Explosion.
 *
 * <p>Atribut sesuai F03.1 (duration disimpan dalam tick), ditambah {@code sourceType}:
 * jenis bomb asal ledakan, dibutuhkan untuk F03.2.10 (hanya Pumped Bomb menghancurkan
 * Reinforced Block) dan F05.3.1 (Pumped Bomb memberi 2 damage ke boss).
 *
 * <p>TODO: penyebaran ke 4 arah, berhenti di block, damage ke player/enemy/block.
 */
public class Explosion extends Entity implements Tickable {

    private final Player owner;
    private final BombType sourceType;
    private final int blastRange;
    private int remainingTicks;

    public Explosion(Position center, Player owner, BombType sourceType, int blastRange, int durationTicks) {
        super(center);
        this.owner = owner;
        this.sourceType = sourceType;
        this.blastRange = blastRange;
        this.remainingTicks = durationTicks;
    }

    @Override
    public void tick(GameContext context) {
        // TODO: terapkan efek ledakan
        remainingTicks--;
        if (remainingTicks <= 0) {
            setActive(false);
        }
    }

    /**
     * Seluruh tile yang terkena ledakan (pusat dan penyebaran ke empat arah, F03.2).
     * Dipakai untuk render dan pengecekan damage.
     */
    public List<Position> getAffectedTiles() {
        // TODO F03.2: hitung penyebaran sesuai blastRange dan block yang menghalangi
        return List.of(getPosition());
    }

    public Player getOwner() {
        return owner;
    }

    public BombType getSourceType() {
        return sourceType;
    }

    public int getBlastRange() {
        return blastRange;
    }

    public int getRemainingTicks() {
        return remainingTicks;
    }
}
