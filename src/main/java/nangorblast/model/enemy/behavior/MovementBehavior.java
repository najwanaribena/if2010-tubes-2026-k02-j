package nangorblast.model.enemy.behavior;

import java.util.Optional;
import java.util.function.Predicate;

import nangorblast.model.enemy.Enemy;
import nangorblast.model.entity.Position;
import nangorblast.model.game.GameContext;

/**
 * F05.2 - Strategi pergerakan Normal Enemy (Strategy pattern).
 *
 * <p>NormalEnemy tidak tahu detail cara bergerak; ia hanya bertanya "langkah berikutnya ke mana?"
 * ke strategi yang dipasang. Perilaku baru cukup dibuat sebagai implementasi baru tanpa
 * mengubah NormalEnemy (Open/Closed Principle).
 */
public interface MovementBehavior {

    /**
     * Menentukan tile tetangga yang dituju pada langkah ini.
     *
     * @param self     enemy yang bergerak
     * @param context  state permainan (write lock sudah dipegang)
     * @param passable predikat tile yang bisa dilalui saat ini
     * @return tile tujuan, atau kosong jika enemy diam
     */
    Optional<Position> nextStep(Enemy self, GameContext context, Predicate<Position> passable);

    BehaviorType getType();

    /** Kembali ke kondisi awal (restart). */
    void reset();
}
