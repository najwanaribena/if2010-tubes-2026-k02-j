package nangorblast.model.block;

import nangorblast.model.bomb.BombType;
import nangorblast.model.entity.Entity;
import nangorblast.model.entity.Position;
import nangorblast.model.game.GameContext;

/**
 * F04 - Block.
 *
 * <p>Objek grid map yang menghalangi pergerakan player dan enemy, serta menghentikan
 * penyebaran Explosion.
 *
 * <p>Atribut sesuai F04.1: {@code position} dan {@code active} diwarisi dari {@link Entity}.
 * Subclass konkret:
 * <ul>
 *   <li>{@link IndestructibleBlock} - kebal terhadap ledakan (F04.2.1)</li>
 *   <li>{@link DestructibleBlock} - dapat dihancurkan oleh ledakan dan berpeluang drop Power-Up (F04.2.2)</li>
 *   <li>{@link ReinforcedBlock} - hanya dapat dihancurkan oleh Pumped Bomb (F04.2.3)</li>
 * </ul>
 */
public abstract class Block extends Entity {

    protected Block(Position position) {
        super(position);
    }

    /**
     * Karakter simbol blok sesuai legenda F07.2 ('#', 'D', 'R').
     */
    public abstract char getSymbol();

    /**
     * Menandakan apakah blok ini dapat dihancurkan dalam permainan.
     */
    public abstract boolean isDestructible();

    /**
     * Memeriksa apakah blok ini dapat dihancurkan oleh jenis bom tertentu.
     *
     * @param bombType jenis bom asal ledakan
     * @return true jika bom tersebut dapat menghancurkan blok ini
     */
    public abstract boolean canBeDestroyedBy(BombType bombType);

    /**
     * Menangani dampak ledakan bom terhadap blok ini.
     * Jika blok dapat dihancurkan oleh {@code bombType}, blok dinonaktifkan (hancur).
     *
     * @param bombType jenis bom asal ledakan
     * @return true jika blok hancur, false jika blok kebal / bertahan
     */
    public boolean onExplosion(BombType bombType) {
        return onExplosion(bombType, null);
    }

    /**
     * Menangani dampak ledakan bom terhadap blok ini dengan akses ke {@link GameContext}.
     *
     * @param bombType jenis bom asal ledakan
     * @param context  game context (opsional, untuk menambahkan drop Power-Up jika ada)
     * @return true jika blok hancur, false jika blok kebal / bertahan
     */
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

    /**
     * F04 - Menandakan apakah blok ini menghentikan gelombang ledakan saat masih aktif.
     */
    public boolean stopsExplosion() {
        return isActive();
    }

    /**
     * F04 - Menandakan apakah blok ini menghalangi pergerakan player dan enemy saat masih aktif.
     */
    public boolean blocksMovement() {
        return isActive();
    }
}
