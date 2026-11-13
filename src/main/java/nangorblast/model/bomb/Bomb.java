package nangorblast.model.bomb;

import nangorblast.model.entity.Entity;
import nangorblast.model.entity.Position;
import nangorblast.model.entity.Tickable;
import nangorblast.model.player.Player;

/**
 * F02 - Bomb.
 *
 * <p>Atribut sesuai F02.1. fuseTime disimpan dalam tick (lihat {@link Tickable}).
 * Turunkan menjadi NormalBomb (3 detik), PumpedBomb (4,5 detik), RemoteBomb (tanpa fuse,
 * hanya meledak lewat DETONATE) dan implementasikan tick().
 *
 * <p>TODO: subclass per jenis, aturan pemasangan, detonasi, chain reaction.
 */
public abstract class Bomb extends Entity implements Tickable {

    private final Player owner;
    private final int blastRange;
    private int fuseTicks;

    protected Bomb(Position position, Player owner, int blastRange, int fuseTicks) {
        super(position);
        this.owner = owner;
        this.blastRange = blastRange;
        this.fuseTicks = fuseTicks;
    }

    public abstract BombType getType();

    public Player getOwner() {
        return owner;
    }

    public int getBlastRange() {
        return blastRange;
    }

    public int getFuseTicks() {
        return fuseTicks;
    }

    protected void setFuseTicks(int fuseTicks) {
        this.fuseTicks = fuseTicks;
    }
}
