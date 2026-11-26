package nangorblast.model.event;

import nangorblast.model.bomb.Bomb;
import nangorblast.model.bomb.BombType;
import nangorblast.model.enemy.BossEnemy;
import nangorblast.model.enemy.Enemy;
import nangorblast.model.enemy.attack.AttackPattern;
import nangorblast.model.player.Player;
import nangorblast.model.powerup.PowerUpType;

/**
 * Event yang terjadi di dalam game (Observer pattern).
 * Model mem-publish event ke {@link GameEventBus}; pihak lain (ScoreManager,
 * pengecek WIN/LOSE, View) men-subscribe tanpa saling bergantung langsung.
 *
 * <p>Semua event di-publish dari dalam {@code context.write(...)}, jadi listener tidak boleh
 * melakukan operasi blocking.
 *
 * <p>Tambahkan event baru sebagai record di dalam interface ini.
 */
public interface GameEvent {

    /** Normal Enemy atau Boss dikalahkan (F08: sumber skor). */
    record EnemyDefeated(Enemy enemy) implements GameEvent {
    }

    /** Enemy menerima damage; {@code healthLeft} bisa 0 jika damage ini mengalahkannya. */
    record EnemyDamaged(Enemy enemy, int healthLeft) implements GameEvent {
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

    /** Player memasang bomb. */
    record BombPlaced(Bomb bomb) implements GameEvent {
    }

    /** Bomb meledak (fuse habis, Remote Bomb diledakkan, atau chain reaction). */
    record BombExploded(Bomb bomb) implements GameEvent {
    }

    /** Player mengganti jenis bomb yang akan dipasang berikutnya. */
    record BombTypeSwitched(Player player, BombType selected) implements GameEvent {
    }

    /** Player mengambil Power-Up. */
    record PowerUpCollected(Player player, PowerUpType type) implements GameEvent {
    }

    /** Boss mulai menampilkan peringatan area serangan. */
    record BossAttackWarned(BossEnemy boss, AttackPattern attack) implements GameEvent {
    }

    /** Peringatan selesai dan serangan boss mulai aktif. */
    record BossAttackStarted(BossEnemy boss, AttackPattern attack) implements GameEvent {
    }

    /** Boss berpindah fase. */
    record BossPhaseChanged(BossEnemy boss, int phase) implements GameEvent {
    }

    /** Timer permainan berkurang satu detik. */
    record TimerTicked(int secondsLeft) implements GameEvent {
    }
}
