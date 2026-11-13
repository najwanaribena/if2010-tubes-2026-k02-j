package nangorblast.model.enemy;

import nangorblast.model.entity.Position;
import nangorblast.model.game.GameContext;

/**
 * F05.3.2 - Boss Green Garden (simbol 'B').
 *
 * <p>TODO F05.3.2: serangan Fire Breath, Bite, Swoop, Wing Gust; rentan setelah Fire Breath dan Swoop.
 */
public class Draco extends BossEnemy {

    public static final double DEFAULT_SPEED = 1.0;

    public Draco(Position spawnPosition) {
        super(spawnPosition, DEFAULT_SPEED);
    }

    @Override
    public void tick(GameContext context) {
        // TODO F05.3.2: pilih dan jalankan pola serangan
    }
}
