package nangorblast.model.achievement;

import java.util.EnumSet;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Set;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import nangorblast.model.bomb.BombType;
import nangorblast.model.bomb.Explosion;
import nangorblast.model.event.GameEvent;
import nangorblast.model.event.GameEventBus;
import nangorblast.model.game.GameContext;
import nangorblast.model.game.GameState;
import nangorblast.model.player.Player;
import nangorblast.model.powerup.PowerUpType;

/**
 * BX6 - Memeriksa syarat achievement dari event permainan (Observer).
 *
 * <p>Model tidak tahu apa pun tentang achievement; tracker ini hanya men-subscribe
 * {@link GameEvent}. Saat achievement baru terbuka, tracker mem-publish
 * {@link GameEvent.AchievementUnlocked} supaya View bisa menampilkan notifikasi.
 *
 * <p>Semua listener berjalan di thread yang mem-publish sambil memegang write lock
 * GameContext, jadi state per game di sini tidak perlu disinkronkan sendiri.
 */
public final class AchievementTracker {

    public static final int MULTI_KILL_ENEMIES = 2;
    public static final int LAST_SECOND_SECONDS = 10;
    public static final int SPEEDRUN_SECONDS = 180;
    public static final int PYROMANIAC_BOMBS = 100;

    private static final Logger log = LoggerFactory.getLogger(AchievementTracker.class);

    private final GameContext context;
    private final AchievementStore store;

    // ---- state per game, diulang dari awal saat GameStarted ----
    private int startTimerSeconds;
    private boolean playerDamaged;
    private final Set<BombType> bombTypesUsed = EnumSet.noneOf(BombType.class);
    private final Map<Explosion, Integer> defeatsPerExplosion = new IdentityHashMap<>();

    public AchievementTracker(GameContext context, AchievementStore store) {
        this.context = context;
        this.store = store;
        subscribe(context.getEventBus());
    }

    private void subscribe(GameEventBus bus) {
        bus.subscribe(GameEvent.GameStarted.class, e -> startGame());
        bus.subscribe(GameEvent.GameEnded.class, e -> endGame(e.result()));

        bus.subscribe(GameEvent.EnemyDefeated.class, this::enemyDefeated);
        bus.subscribe(GameEvent.BossPhaseChanged.class, e -> {
            if (e.phase() >= 2) {
                unlock(Achievement.PHASE_TWO);
            }
        });

        bus.subscribe(GameEvent.PlayerDamaged.class, this::playerDamaged);

        bus.subscribe(GameEvent.BombPlaced.class, e -> {
            bombTypesUsed.add(e.bomb().getType());
            if (bombTypesUsed.size() == BombType.values().length) {
                unlock(Achievement.ARSENAL);
            }
            if (store.recordBombPlaced() >= PYROMANIAC_BOMBS) {
                unlock(Achievement.PYROMANIAC);
            }
        });

        bus.subscribe(GameEvent.PowerUpCollected.class, e -> {
            if (store.recordPowerUp(e.type()) == PowerUpType.values().length) {
                unlock(Achievement.COLLECTOR);
            }
        });
    }

    private void startGame() {
        startTimerSeconds = context.getTimerSeconds();
        playerDamaged = false;
        bombTypesUsed.clear();
        defeatsPerExplosion.clear();
    }

    private void enemyDefeated(GameEvent.EnemyDefeated e) {
        unlock(Achievement.FIRST_BLOOD);
        if (e.enemy().isBoss()) {
            unlock(Achievement.DRAGON_SLAYER);
        }
        if (e.cause() != null) {
            int defeats = defeatsPerExplosion.merge(e.cause(), 1, Integer::sum);
            if (defeats >= MULTI_KILL_ENEMIES) {
                unlock(Achievement.MULTI_KILL);
            }
        }
    }

    private void playerDamaged(GameEvent.PlayerDamaged e) {
        playerDamaged = true;
        if (e.source() instanceof Explosion explosion && explosion.getOwner() == e.player()) {
            unlock(Achievement.OOPS);
        }
    }

    private void endGame(GameState result) {
        if (result != GameState.WIN) {
            return;
        }
        int timeLeft = context.getTimerSeconds();
        int livesLeft = context.getPlayers().stream()
                .filter(Player::isAlive)
                .mapToInt(Player::getLives)
                .sum();

        if (!playerDamaged) {
            unlock(Achievement.UNTOUCHABLE);
        }
        if (livesLeft == 1) {
            unlock(Achievement.CLUTCH);
        }
        if (timeLeft <= LAST_SECOND_SECONDS) {
            unlock(Achievement.LAST_SECOND);
        }
        if (startTimerSeconds - timeLeft <= SPEEDRUN_SECONDS) {
            unlock(Achievement.SPEEDRUNNER);
        }
    }

    private void unlock(Achievement achievement) {
        if (store.unlock(achievement)) {
            log.info("Achievement terbuka: {}", achievement.getTitle());
            context.getEventBus().publish(new GameEvent.AchievementUnlocked(achievement));
        }
    }
}
