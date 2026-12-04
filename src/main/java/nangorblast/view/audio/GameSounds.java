package nangorblast.view.audio;

import nangorblast.model.bomb.BombType;
import nangorblast.model.event.GameEvent;
import nangorblast.model.event.GameEventBus;
import nangorblast.model.game.GameContext;
import nangorblast.model.game.GameRules;
import nangorblast.model.powerup.PowerUpType;

/**
 * BX7 - Menghubungkan event permainan ke efek suara (Observer).
 *
 * <p>Model tidak tahu apa pun tentang suara; model hanya mem-publish {@link GameEvent}.
 * Listener di sini berjalan di thread yang mem-publish sambil memegang write lock
 * GameContext, dan {@link SoundPlayer#play(Sound)} tidak pernah blocking.
 */
public final class GameSounds {

    /** Timer berbunyi setiap detik pada 10 detik terakhir. */
    public static final int TIMER_WARNING_SECONDS = 10;

    private GameSounds() {
    }

    public static void subscribe(GameContext context, SoundPlayer audio) {
        GameEventBus bus = context.getEventBus();

        bus.subscribe(GameEvent.BombPlaced.class, e -> audio.play(Sound.BOMB_PLACE));
        bus.subscribe(GameEvent.BombTypeSwitched.class, e -> audio.play(Sound.BOMB_SWITCH));
        // B02 - bunyi "duk" pendek saat bomb ditendang
        bus.subscribe(GameEvent.BombKicked.class, e -> audio.play(Sound.MENU_MOVE));
        bus.subscribe(GameEvent.BombExploded.class, e -> audio.play(
                e.bomb().getType() == BombType.PUMPED ? Sound.EXPLOSION_BIG : Sound.EXPLOSION));

        bus.subscribe(GameEvent.PowerUpCollected.class, e -> audio.play(
                e.type() == PowerUpType.HEART ? Sound.LIFE_UP : Sound.POWER_UP));

        bus.subscribe(GameEvent.PlayerDamaged.class, e -> {
            if (e.livesLeft() > 0) {
                audio.play(Sound.PLAYER_HURT);
            }
        });
        bus.subscribe(GameEvent.PlayerDied.class, e -> audio.play(Sound.PLAYER_DIE));

        bus.subscribe(GameEvent.EnemyDamaged.class, e -> {
            if (e.healthLeft() > 0) {
                audio.play(Sound.ENEMY_HIT);
            }
        });
        bus.subscribe(GameEvent.EnemyDefeated.class, e -> {
            audio.play(e.enemy().isBoss() ? Sound.BOSS_DEFEAT : Sound.ENEMY_DEFEAT);
            // pintu keluar terbuka saat enemy terakhir yang disyaratkan dikalahkan
            // (GameRules.isExitOpen). Pada mode 2 pemain syaratnya hanya Boss (B04), jadi
            // Normal Enemy yang dikalahkan setelah Boss tidak memutar suara ini lagi.
            boolean coop = context.getPlayers().size() > 1;
            if ((!coop || e.enemy().isBoss()) && GameRules.isExitOpen(context)) {
                audio.play(Sound.EXIT_OPEN);
            }
        });

        bus.subscribe(GameEvent.BossAttackWarned.class, e -> audio.play(Sound.BOSS_WARNING));
        bus.subscribe(GameEvent.BossAttackStarted.class, e -> audio.play(Sound.BOSS_ATTACK));
        bus.subscribe(GameEvent.BossPhaseChanged.class, e -> audio.play(Sound.BOSS_PHASE));

        bus.subscribe(GameEvent.TimerTicked.class, e -> {
            if (e.secondsLeft() > 0 && e.secondsLeft() <= TIMER_WARNING_SECONDS) {
                audio.play(Sound.TIMER_TICK);
            }
        });
    }
}
