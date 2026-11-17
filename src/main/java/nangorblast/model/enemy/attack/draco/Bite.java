package nangorblast.model.enemy.attack.draco;

import nangorblast.model.enemy.BossEnemy;
import nangorblast.model.enemy.attack.AttackPattern;
import nangorblast.model.enemy.attack.AttackPlan;
import nangorblast.model.enemy.attack.AttackShapes;
import nangorblast.model.entity.Direction;
import nangorblast.model.entity.Position;
import nangorblast.model.game.GameContext;

/**
 * F05.3.2 Bite - Draco menggigit tile tepat di depannya. Hanya dipakai ketika player berada
 * dalam jangkauan gigitan: 1 tile (fase 1) atau 2 tile (fase 2) pada baris/kolom yang sama.
 * Durasi 0,75 detik.
 */
public class Bite implements AttackPattern {

    public static final double DURATION = 0.75;
    public static final int RANGE = 1;
    public static final int RANGE_PHASE_2 = 2;

    @Override
    public String getName() {
        return "Bite";
    }

    static int range(int phase) {
        return phase >= 2 ? RANGE_PHASE_2 : RANGE;
    }

    @Override
    public boolean canUse(BossEnemy boss, GameContext context, Position target, int phase) {
        Position pos = boss.getPosition();
        if (!AttackShapes.isAligned(pos, target) || pos.manhattanDistance(target) > range(phase)) {
            return false;
        }
        Direction dir = AttackShapes.directionTowards(pos, target, boss.getDirection());
        return AttackShapes.line(context, pos, dir, range(phase)).contains(target);
    }

    @Override
    public AttackPlan plan(BossEnemy boss, GameContext context, Position target, int phase) {
        Direction dir = AttackShapes.directionTowards(boss.getPosition(), target, boss.getDirection());
        return new AttackPlan(this, dir, target,
                AttackShapes.line(context, boss.getPosition(), dir, range(phase)), DURATION);
    }

    @Override
    public boolean makesBossVulnerable() {
        return false;
    }
}
