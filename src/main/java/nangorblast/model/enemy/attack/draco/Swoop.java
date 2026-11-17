package nangorblast.model.enemy.attack.draco;

import java.util.List;

import nangorblast.model.enemy.BossEnemy;
import nangorblast.model.enemy.attack.AttackPattern;
import nangorblast.model.enemy.attack.AttackPlan;
import nangorblast.model.enemy.attack.AttackShapes;
import nangorblast.model.entity.Direction;
import nangorblast.model.entity.Position;
import nangorblast.model.game.GameContext;

/**
 * F05.3.2 Swoop - Draco menerjang lurus menuju posisi player saat serangan dimulai.
 * Hanya bisa dipakai ketika Draco dan player sebaris atau sekolom. Seluruh garis menuju target
 * menjadi area serangan, dan Draco berpindah sepanjang garis itu; gerakan berhenti saat
 * mencapai target atau terhalang. Durasi 1 detik, fase 2 menjadi 0,5 detik.
 * Draco rentan setelahnya.
 */
public class Swoop implements AttackPattern {

    public static final double DURATION = 1.0;
    public static final double DURATION_PHASE_2 = 0.5;

    @Override
    public String getName() {
        return "Swoop";
    }

    @Override
    public boolean canUse(BossEnemy boss, GameContext context, Position target, int phase) {
        Position pos = boss.getPosition();
        if (!AttackShapes.isAligned(pos, target)) {
            return false;
        }
        Direction dir = AttackShapes.directionTowards(pos, target, boss.getDirection());
        return !AttackShapes.line(context, pos, dir, 1).isEmpty();
    }

    @Override
    public AttackPlan plan(BossEnemy boss, GameContext context, Position target, int phase) {
        Position pos = boss.getPosition();
        Direction dir = AttackShapes.directionTowards(pos, target, boss.getDirection());
        List<Position> path = AttackShapes.line(context, pos, dir, pos.manhattanDistance(target));
        return new AttackPlan(this, dir, target, path, phase >= 2 ? DURATION_PHASE_2 : DURATION);
    }

    @Override
    public void onActiveTick(BossEnemy boss, GameContext context, AttackPlan plan,
                             int elapsedTicks, int totalTicks) {
        // sebar perpindahan merata selama durasi serangan
        int tilesToCover = (int) Math.ceil((double) plan.tiles().size() * elapsedTicks / totalTicks);
        boss.advanceAlong(plan.tiles(), tilesToCover, context);
    }

    @Override
    public boolean makesBossVulnerable() {
        return true;
    }
}
