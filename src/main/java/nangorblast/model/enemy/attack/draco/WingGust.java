package nangorblast.model.enemy.attack.draco;

import nangorblast.model.enemy.BossEnemy;
import nangorblast.model.enemy.attack.AttackPattern;
import nangorblast.model.enemy.attack.AttackPlan;
import nangorblast.model.enemy.attack.AttackShapes;
import nangorblast.model.entity.Position;
import nangorblast.model.game.GameContext;

/**
 * F05.3.2 Wing Gust - hembusan angin ke 8 tile di sekeliling Draco termasuk diagonal
 * (radius 1). Fase 2: 24 tile dalam radius 2. Durasi 1 detik.
 */
public class WingGust implements AttackPattern {

    public static final double DURATION = 1.0;

    @Override
    public String getName() {
        return "Wing Gust";
    }

    @Override
    public boolean canUse(BossEnemy boss, GameContext context, Position target, int phase) {
        return true;
    }

    @Override
    public AttackPlan plan(BossEnemy boss, GameContext context, Position target, int phase) {
        int radius = phase >= 2 ? 2 : 1;
        return new AttackPlan(this, boss.getDirection(), target,
                AttackShapes.ring(context, boss.getPosition(), radius), DURATION);
    }

    @Override
    public boolean makesBossVulnerable() {
        return false;
    }
}
