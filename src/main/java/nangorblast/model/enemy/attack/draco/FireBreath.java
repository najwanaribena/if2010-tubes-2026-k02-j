package nangorblast.model.enemy.attack.draco;

import nangorblast.model.enemy.BossEnemy;
import nangorblast.model.enemy.attack.AttackPattern;
import nangorblast.model.enemy.attack.AttackPlan;
import nangorblast.model.enemy.attack.AttackShapes;
import nangorblast.model.entity.Direction;
import nangorblast.model.entity.Position;
import nangorblast.model.game.GameContext;
import nangorblast.model.map.GameMap;

/**
 * F05.3.2 Fire Breath - Draco menyemburkan api lurus ke arah player (satu baris atau kolom)
 * sampai mengenai block. Durasi 1 detik, fase 2 menjadi 0,5 detik. Draco rentan setelahnya.
 */
public class FireBreath implements AttackPattern {

    public static final double DURATION = 1.0;
    public static final double DURATION_PHASE_2 = 0.5;

    @Override
    public String getName() {
        return "Fire Breath";
    }

    @Override
    public boolean canUse(BossEnemy boss, GameContext context, Position target, int phase) {
        return true;
    }

    @Override
    public AttackPlan plan(BossEnemy boss, GameContext context, Position target, int phase) {
        Direction dir = AttackShapes.directionTowards(boss.getPosition(), target, boss.getDirection());
        int maxLength = Math.max(GameMap.WIDTH, GameMap.HEIGHT);
        return new AttackPlan(this, dir, target,
                AttackShapes.line(context, boss.getPosition(), dir, maxLength),
                phase >= 2 ? DURATION_PHASE_2 : DURATION);
    }

    @Override
    public boolean makesBossVulnerable() {
        return true;
    }
}
