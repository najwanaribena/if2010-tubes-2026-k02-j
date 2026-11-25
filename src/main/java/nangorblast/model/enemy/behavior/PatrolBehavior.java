package nangorblast.model.enemy.behavior;

import java.util.Optional;
import java.util.function.Predicate;

import nangorblast.model.enemy.Enemy;
import nangorblast.model.enemy.EnemyNavigator;
import nangorblast.model.entity.Position;
import nangorblast.model.game.GameContext;

/**
 * F05.2.1 - Patrol Enemy: bergerak bolak-balik di sepanjang {@link PatrolRoute}.
 *
 * <ul>
 *   <li>Jika langkah berikutnya terhalang (bomb, enemy lain), arah dibalik.</li>
 *   <li>Jika enemy sedang di luar jalur (misalnya habis mengejar player), enemy mencari
 *       jalan terpendek kembali ke tile jalur terdekat (F05.2.5).</li>
 * </ul>
 */
public class PatrolBehavior implements MovementBehavior {

    private final PatrolRoute route;
    /** +1 maju ke ujung jalur, -1 mundur. */
    private int step = 1;

    public PatrolBehavior(PatrolRoute route) {
        this.route = route;
    }

    @Override
    public Optional<Position> nextStep(Enemy self, GameContext context, Predicate<Position> passable) {
        Position pos = self.getPosition();
        int index = route.indexOf(pos);
        if (index < 0) {
            return EnemyNavigator.nextStepTowards(pos, route::contains, passable);
        }
        if (route.size() < 2) {
            return Optional.empty();
        }
        // dua percobaan: arah sekarang, lalu arah sebaliknya
        for (int attempt = 0; attempt < 2; attempt++) {
            int next = index + step;
            if (next >= 0 && next < route.size() && passable.test(route.get(next))) {
                return Optional.of(route.get(next));
            }
            step = -step;
        }
        return Optional.empty();
    }

    @Override
    public BehaviorType getType() {
        return BehaviorType.PATROL;
    }

    @Override
    public void reset() {
        step = 1;
    }

    public PatrolRoute getRoute() {
        return route;
    }
}
