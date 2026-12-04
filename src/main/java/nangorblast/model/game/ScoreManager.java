package nangorblast.model.game;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import nangorblast.model.event.GameEvent;
import nangorblast.model.player.Player;

/**
 * F08 - Score.
 *
 * <p>Skor bertambah setiap kali {@link GameEvent.EnemyDefeated} di-publish, sebesar
 * {@code scoreValue} milik enemy tersebut (Normal Enemy 100, Boss 500). Event harus
 * di-publish tepat satu kali per enemy, dari dalam {@code context.write(...)}.
 *
 * <p>Bonus nyawa dan timer hanya diberikan saat WIN lewat {@link #applyWinBonus()}.
 * Skor kembali ke 0 saat restart karena {@link GameInitializer} mengatur ulang skor.
 */
public final class ScoreManager {

    public static final int POINTS_PER_LIFE = 100;
    public static final int POINTS_PER_SECOND = 10;

    private static final Logger log = LoggerFactory.getLogger(ScoreManager.class);

    private final GameContext context;

    public ScoreManager(GameContext context) {
        this.context = context;
        context.getEventBus().subscribe(GameEvent.EnemyDefeated.class,
                event -> addPoints(context.getDifficulty().scaleScore(event.enemy().getScoreValue())));
    }

    public void addPoints(int points) {
        context.write(() -> context.setScore(context.getScore() + points));
        log.debug("Skor +{}", points);
    }

    /**
     * F08.5 - Menambahkan bonus 100 poin per nyawa tersisa dan 10 poin per detik timer tersisa.
     *
     * @return besar bonus yang ditambahkan
     */
    public int applyWinBonus() {
        int bonus = context.writeAndGet(() -> {
            int lives = context.getPlayers().stream().mapToInt(Player::getLives).sum();
            int base = lives * POINTS_PER_LIFE + context.getTimerSeconds() * POINTS_PER_SECOND;
            // BX2: bonus kemenangan ikut dikali pengali skor tingkat kesulitan
            int value = context.getDifficulty().scaleScore(base);
            context.setScore(context.getScore() + value);
            return value;
        });
        log.info("Bonus kemenangan: {}", bonus);
        return bonus;
    }
}
