package nangorblast.model.event;

import nangorblast.model.enemy.Enemy;
import nangorblast.model.player.Player;

/**
 * Event yang terjadi di dalam game (Observer pattern).
 * Model mem-publish event ke {@link GameEventBus}; pihak lain (ScoreManager,
 * pengecek WIN/LOSE, View) men-subscribe tanpa saling bergantung langsung.
 *
 * <p>Tambahkan event baru sebagai record di dalam interface ini.
 */
public interface GameEvent {

    /** Normal Enemy atau Boss dikalahkan (F08: sumber skor). */
    record EnemyDefeated(Enemy enemy) implements GameEvent {
    }

    /** Player terkena damage dan kehilangan satu nyawa. */
    record PlayerDamaged(Player player, int livesLeft) implements GameEvent {
    }

    /** Player kehabisan nyawa. */
    record PlayerDied(Player player) implements GameEvent {
    }

    /** Player berdiri di pintu keluar. */
    record PlayerReachedExit(Player player) implements GameEvent {
    }
}
