package nangorblast.model.enemy;

import nangorblast.model.entity.Position;
import nangorblast.model.game.GameContext;

/**
 * F05.2 - Normal Enemy (simbol 'E'). Memiliki 1 health dan bernilai 100 poin (F08).
 *
 * <p>TODO F05.2: perilaku patrol atau chase (jarak deteksi 3 tile).
 */
public class NormalEnemy extends Enemy {

    public static final int MAX_HEALTH = 1;
    public static final int SCORE_VALUE = 100;
    public static final double DEFAULT_SPEED = 1.0;

    public NormalEnemy(Position spawnPosition) {
        super(spawnPosition, MAX_HEALTH, DEFAULT_SPEED, SCORE_VALUE);
    }

    @Override
    public void tick(GameContext context) {
        // TODO F05.2: gerakkan enemy sesuai perilaku patrol / chase
    }
}
