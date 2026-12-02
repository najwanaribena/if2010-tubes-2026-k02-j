package nangorblast.model.event;

import nangorblast.model.achievement.Achievement;
import nangorblast.model.bomb.Bomb;
import nangorblast.model.bomb.BombType;
import nangorblast.model.bomb.Explosion;
import nangorblast.model.enemy.BossEnemy;
import nangorblast.model.enemy.Enemy;
import nangorblast.model.entity.Direction;
import nangorblast.model.enemy.attack.AttackPattern;
import nangorblast.model.entity.Entity;
import nangorblast.model.game.GameState;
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

    /**
     * Normal Enemy atau Boss dikalahkan (F08: sumber skor).
     *
     * @param cause ledakan yang mengalahkannya, atau null jika tidak diketahui
     */
    record EnemyDefeated(Enemy enemy, Explosion cause) implements GameEvent {

        public EnemyDefeated(Enemy enemy) {
            this(enemy, null);
        }
    }

    /** Enemy menerima damage; {@code healthLeft} bisa 0 jika damage ini mengalahkannya. */
    record EnemyDamaged(Enemy enemy, int healthLeft) implements GameEvent {
    }

    /**
     * Player terkena damage dan kehilangan satu nyawa.
     *
     * @param source penyebab damage (Explosion, enemy, atau boss), boleh null
     */
    record PlayerDamaged(Player player, int livesLeft, Entity source) implements GameEvent {

        public PlayerDamaged(Player player, int livesLeft) {
            this(player, livesLeft, null);
        }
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

    /** B02 - Player menendang bomb sehingga bomb mulai meluncur ke {@code direction}. */
    record BombKicked(Bomb bomb, Player kicker, Direction direction) implements GameEvent {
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

    /** Permainan baru dimulai atau di-restart; semua entitas sudah di posisi awal. */
    record GameStarted() implements GameEvent {
    }

    /** Permainan berakhir dengan {@code result} WIN atau LOSE, sebelum skor akhir ditampilkan. */
    record GameEnded(GameState result) implements GameEvent {
    }

    /** BX6 - Achievement terbuka untuk pertama kalinya. */
    record AchievementUnlocked(Achievement achievement) implements GameEvent {
    }
}
