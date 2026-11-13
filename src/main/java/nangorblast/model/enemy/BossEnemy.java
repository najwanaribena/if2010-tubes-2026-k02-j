package nangorblast.model.enemy;

import nangorblast.model.entity.Position;

/**
 * F05.3 - Kelas dasar Boss Enemy. Setiap boss memiliki 8 health dan bernilai 500 poin (F08).
 *
 * <p>TODO F05.3.1: fase, arah hadap, pola serangan, warning, cooldown, kondisi rentan.
 */
public abstract class BossEnemy extends Enemy {

    public static final int MAX_HEALTH = 8;
    public static final int SCORE_VALUE = 500;

    protected BossEnemy(Position spawnPosition, double speed) {
        super(spawnPosition, MAX_HEALTH, speed, SCORE_VALUE);
    }

    @Override
    public boolean isBoss() {
        return true;
    }
}
