package nangorblast.model.enemy;

import nangorblast.model.entity.Damageable;
import nangorblast.model.entity.Entity;
import nangorblast.model.entity.Position;
import nangorblast.model.player.Player;
import nangorblast.model.game.GameContext;

/** Player palsu untuk test: mencatat jumlah damage tanpa mengurangi nyawa. */
class TestPlayer extends Player implements Damageable {

    int hits;

    TestPlayer(Position position) {
        super(1, position);
    }

    @Override
    public boolean takeDamage(Entity source) {
        hits++;
        return true;
    }

    @Override
    public boolean takeDamage(Entity source, GameContext context) {
        hits++;
        return true;
    }
}
