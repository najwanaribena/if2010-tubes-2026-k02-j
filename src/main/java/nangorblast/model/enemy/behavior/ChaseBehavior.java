package nangorblast.model.enemy.behavior;

import java.util.Optional;
import java.util.function.Predicate;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import nangorblast.model.enemy.Enemy;
import nangorblast.model.enemy.EnemyNavigator;
import nangorblast.model.entity.Position;
import nangorblast.model.game.GameContext;
import nangorblast.model.player.Player;

/**
 * F05.2.2 s.d. F05.2.5 - Chase Enemy dengan dua kondisi: PATROL dan CHASE.
 *
 * <ul>
 *   <li>PATROL: player di luar jarak deteksi, enemy mengikuti jalur patrol.</li>
 *   <li>CHASE: player masuk jarak deteksi ({@value #DETECTION_RANGE} tile, jarak Manhattan),
 *       enemy bergerak mendekati player lewat jalur terpendek.</li>
 *   <li>Player keluar jarak deteksi: kembali PATROL dan berjalan pulang ke jalurnya.</li>
 * </ul>
 */
public class ChaseBehavior implements MovementBehavior {

    private static final Logger log = LoggerFactory.getLogger(ChaseBehavior.class);

    public static final int DETECTION_RANGE = 3;

    /** Kondisi Chase Enemy (F05.2.2). */
    public enum State {
        PATROL,
        CHASE
    }

    private final PatrolBehavior patrol;
    private State state = State.PATROL;

    public ChaseBehavior(PatrolRoute route) {
        this.patrol = new PatrolBehavior(route);
    }

    @Override
    public Optional<Position> nextStep(Enemy self, GameContext context, Predicate<Position> passable) {
        Player target = playerInRange(self, context);
        updateState(self, target == null ? State.PATROL : State.CHASE);

        if (state == State.PATROL) {
            return patrol.nextStep(self, context, passable);
        }
        Position goal = target.getPosition();
        return EnemyNavigator.nextStepTowards(self.getPosition(), goal::equals, passable);
    }

    private Player playerInRange(Enemy self, GameContext context) {
        // BX2: jarak deteksi mengikuti tingkat kesulitan (NORMAL = DETECTION_RANGE).
        int range = context.getDifficulty().getChaseRange();
        Player nearest = null;
        int best = Integer.MAX_VALUE;
        for (Player player : context.getPlayers()) {
            if (!player.isActive() || !player.isAlive()) {
                continue;
            }
            int distance = player.getPosition().manhattanDistance(self.getPosition());
            if (distance <= range && distance < best) {
                best = distance;
                nearest = player;
            }
        }
        return nearest;
    }

    private void updateState(Enemy self, State newState) {
        if (state != newState) {
            log.debug("{} di {}: {} -> {}", self.getName(), self.getPosition(), state, newState);
            state = newState;
        }
    }

    @Override
    public BehaviorType getType() {
        return BehaviorType.CHASE;
    }

    @Override
    public void reset() {
        state = State.PATROL;
        patrol.reset();
    }

    public State getState() {
        return state;
    }

    public PatrolRoute getRoute() {
        return patrol.getRoute();
    }
}
