package nangorblast.model.enemy;

import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Random;
import java.util.Set;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import nangorblast.model.bomb.BombType;
import nangorblast.model.enemy.attack.AttackPattern;
import nangorblast.model.enemy.attack.AttackPlan;
import nangorblast.model.entity.Direction;
import nangorblast.model.entity.Position;
import nangorblast.model.event.GameEvent;
import nangorblast.model.game.GameContext;
import nangorblast.model.player.Player;

/**
 * F05.3 - Kelas dasar Boss Enemy. Setiap boss memiliki 8 health dan bernilai 500 poin (F08).
 *
 * <h2>Siklus serangan (F05.3.1)</h2>
 * <pre>
 * IDLE --pilih serangan--> WARNING (1 dtk) --> ATTACKING (durasi serangan) --> COOLDOWN (5 dtk) --> IDLE
 * </pre>
 * <ul>
 *   <li>Serangan dipilih acak dari pola yang bisa dipakai pada fase sekarang, dan tidak sama
 *       dengan serangan sebelumnya jika masih ada pilihan lain.</li>
 *   <li>Arah dan area serangan dikunci saat WARNING dimulai.</li>
 *   <li>Player di area serangan saat ATTACKING kehilangan 1 nyawa, maksimal sekali per serangan.</li>
 *   <li>Setelah serangan yang ditandai {@link AttackPattern#makesBossVulnerable()}, boss rentan
 *       selama 4 detik pertama COOLDOWN.</li>
 *   <li>Boss rentan menerima 1 damage dari Normal/Remote Bomb dan 2 dari Pumped Bomb.</li>
 *   <li>Fase 2 dimulai saat health mencapai setengah health maksimum.</li>
 * </ul>
 *
 * <p>Subclass cukup menyediakan daftar pola serangan per fase dengan meng-override
 * {@link #attackPatterns(int)}.
 */
public abstract class BossEnemy extends Enemy {

    private static final Logger log = LoggerFactory.getLogger(BossEnemy.class);

    public static final int MAX_HEALTH = 8;
    public static final int SCORE_VALUE = 500;

    public static final double WARNING_SECONDS = 1.0;
    public static final double COOLDOWN_SECONDS = 5.0;
    public static final double VULNERABLE_SECONDS = 4.0;
    /** Jeda sebelum serangan pertama supaya player sempat bersiap. */
    public static final double INITIAL_DELAY_SECONDS = 2.0;

    private final Random random;

    private int currentPhase;
    private Direction direction;
    private BossState state;
    private int stateTicksLeft;
    /** BX2 - Lama cooldown setelah menyerang; bawaan {@link #COOLDOWN_SECONDS} (NORMAL). */
    private double cooldownSeconds = COOLDOWN_SECONDS;
    private boolean started;

    private AttackPlan currentPlan;
    private AttackPattern lastPattern;
    private int attackTotalTicks;
    private int attackElapsedTicks;

    private boolean vulnerable;
    private int vulnerableTicksLeft;

    /** Player yang sudah kena pada serangan yang sedang aktif (F01.2.2 poin 2). */
    private final Set<Player> hitThisAttack = Collections.newSetFromMap(new IdentityHashMap<>());

    /** Progres perpindahan untuk serangan bergerak seperti Swoop. */
    private int movementProgress;
    private boolean movementHalted;

    protected BossEnemy(Position spawnPosition, double speed) {
        this(spawnPosition, speed, new Random());
    }

    protected BossEnemy(Position spawnPosition, double speed, Random random) {
        super(spawnPosition, MAX_HEALTH, speed, SCORE_VALUE);
        this.random = random;
        resetBossState();
    }

    /**
     * Pola serangan yang tersedia pada {@code phase} (1 atau 2). Setiap boss konkret
     * (misalnya {@link Draco}) meng-override method ini; default-nya kosong sehingga boss diam.
     */
    protected List<AttackPattern> attackPatterns(int phase) {
        return List.of();
    }

    @Override
    public boolean isBoss() {
        return true;
    }

    // ---- siklus serangan ----

    @Override
    protected void update(GameContext context) {
        if (!started) {
            started = true;
            stateTicksLeft = ticks(INITIAL_DELAY_SECONDS);
        }
        switch (state) {
            case IDLE -> updateIdle(context);
            case WARNING -> updateWarning(context);
            case ATTACKING -> updateAttacking(context);
            case COOLDOWN -> updateCooldown();
        }
    }

    private void updateIdle(GameContext context) {
        if (stateTicksLeft > 0) {
            stateTicksLeft--;
            return;
        }
        Player target = nearestPlayer(context);
        if (target == null) {
            return;
        }
        AttackPattern pattern = choosePattern(context, target.getPosition());
        if (pattern != null) {
            startAttack(pattern, target.getPosition(), context);
        }
    }

    /** F05.3.1 poin 1-3: pilih acak, hindari serangan yang sama berturut-turut. */
    AttackPattern choosePattern(GameContext context, Position target) {
        List<AttackPattern> usable = new ArrayList<>();
        for (AttackPattern pattern : attackPatterns(currentPhase)) {
            if (pattern.canUse(this, context, target, currentPhase)) {
                usable.add(pattern);
            }
        }
        if (usable.size() > 1) {
            usable.remove(lastPattern);
        }
        return usable.isEmpty() ? null : usable.get(random.nextInt(usable.size()));
    }

    /** Memulai WARNING untuk {@code pattern}; arah dan area dikunci di sini (F05.3.1 poin 5). */
    void startAttack(AttackPattern pattern, Position target, GameContext context) {
        currentPlan = pattern.plan(this, context, target, currentPhase);
        direction = currentPlan.direction();
        lastPattern = pattern;
        state = BossState.WARNING;
        stateTicksLeft = ticks(WARNING_SECONDS);
        log.info("{} fase {} menyiapkan {} ke arah {} ({} tile)",
                getName(), currentPhase, pattern.getName(), direction, currentPlan.tiles().size());
        context.getEventBus().publish(new GameEvent.BossAttackWarned(this, pattern));
    }

    private void updateWarning(GameContext context) {
        stateTicksLeft--;
        if (stateTicksLeft > 0) {
            return;
        }
        state = BossState.ATTACKING;
        attackTotalTicks = ticks(currentPlan.durationSeconds());
        stateTicksLeft = attackTotalTicks;
        attackElapsedTicks = 0;
        hitThisAttack.clear();
        movementProgress = 0;
        movementHalted = false;
        log.debug("{} {} aktif", getName(), currentPlan.pattern().getName());
        context.getEventBus().publish(new GameEvent.BossAttackStarted(this, currentPlan.pattern()));
        updateAttacking(context);
    }

    private void updateAttacking(GameContext context) {
        attackElapsedTicks++;
        currentPlan.pattern().onActiveTick(this, context, currentPlan, attackElapsedTicks, attackTotalTicks);
        hitPlayersInArea(context);
        stateTicksLeft--;
        if (stateTicksLeft <= 0) {
            finishAttack();
        }
    }

    private void hitPlayersInArea(GameContext context) {
        for (Player player : context.getPlayers()) {
            if (!player.isActive() || !player.isAlive() || hitThisAttack.contains(player)) {
                continue;
            }
            if (currentPlan.tiles().contains(player.getPosition()) && damagePlayer(player, context)) {
                hitThisAttack.add(player);
                log.info("{} mengenai player {} dengan {}", getName(), player.getId(),
                        currentPlan.pattern().getName());
            }
        }
    }

    private void finishAttack() {
        state = BossState.COOLDOWN;
        stateTicksLeft = ticks(cooldownSeconds);
        if (currentPlan.pattern().makesBossVulnerable()) {
            vulnerable = true;
            vulnerableTicksLeft = ticks(VULNERABLE_SECONDS);
            log.info("{} rentan selama {} detik setelah {}", getName(), VULNERABLE_SECONDS,
                    currentPlan.pattern().getName());
        }
        currentPlan = null;
    }

    private void updateCooldown() {
        if (vulnerable && --vulnerableTicksLeft <= 0) {
            vulnerable = false;
        }
        stateTicksLeft--;
        if (stateTicksLeft <= 0) {
            vulnerable = false;
            state = BossState.IDLE;
            stateTicksLeft = 0;
        }
    }

    /**
     * Menggerakkan boss sepanjang {@code path} sampai {@code tilesToCover} tile dari awal.
     * Berhenti permanen untuk serangan ini jika terhalang block, bomb, enemy lain, atau player
     * (player tidak ditimpa; ia sudah terkena lewat area serangan).
     */
    public void advanceAlong(List<Position> path, int tilesToCover, GameContext context) {
        int limit = Math.min(tilesToCover, path.size());
        while (!movementHalted && movementProgress < limit) {
            Position next = path.get(movementProgress);
            boolean playerThere = context.getPlayers().stream()
                    .anyMatch(p -> p.isActive() && p.isAlive() && p.getPosition().equals(next));
            if (playerThere || !EnemyNavigator.passable(context, this).test(next)) {
                movementHalted = true;
                return;
            }
            setPosition(next);
            movementProgress++;
        }
    }

    // ---- damage ----

    /** F05.3.1 aturan umum poin 4-5. */
    @Override
    protected int damageFrom(BombType sourceType) {
        if (!vulnerable) {
            return 0;
        }
        return sourceType == BombType.PUMPED ? 2 : 1;
    }

    /** Masuk fase 2 saat health mencapai setengah health maksimum. */
    @Override
    protected void onDamaged(GameContext context) {
        if (currentPhase == 1 && getHealth() <= getMaxHealth() / 2) {
            currentPhase = 2;
            log.info("{} memasuki fase 2", getName());
            context.getEventBus().publish(new GameEvent.BossPhaseChanged(this, currentPhase));
        }
    }

    // ---- restart ----

    @Override
    public void reset() {
        super.reset();
        resetBossState();
    }

    private void resetBossState() {
        currentPhase = 1;
        direction = Direction.DOWN;
        state = BossState.IDLE;
        stateTicksLeft = 0;
        started = false;
        currentPlan = null;
        lastPattern = null;
        attackTotalTicks = 0;
        attackElapsedTicks = 0;
        vulnerable = false;
        vulnerableTicksLeft = 0;
        hitThisAttack.clear();
        movementProgress = 0;
        movementHalted = false;
    }

    // ---- getters (atribut F05.3.1) ----

    /**
     * Tile yang sedang diberi peringatan sebelum serangan aktif (F05.3.1 poin 4),
     * ditampilkan dengan simbol '!'. Kosong jika boss tidak sedang WARNING.
     */
    public List<Position> getWarningTiles() {
        return state == BossState.WARNING && currentPlan != null ? currentPlan.tiles() : List.of();
    }

    /** Tile yang sedang terkena serangan aktif. Kosong jika boss tidak sedang ATTACKING. */
    public List<Position> getActiveAttackTiles() {
        return state == BossState.ATTACKING && currentPlan != null ? currentPlan.tiles() : List.of();
    }

    public int getCurrentPhase() {
        return currentPhase;
    }

    public Direction getDirection() {
        return direction;
    }

    public BossState getState() {
        return state;
    }

    /** Pola serangan yang sedang disiapkan atau aktif, null jika tidak ada. */
    public AttackPattern getCurrentAttack() {
        return currentPlan == null ? null : currentPlan.pattern();
    }

    /** Pola serangan terakhir yang dipilih. */
    public AttackPattern getLastAttack() {
        return lastPattern;
    }

    /** Sisa waktu cooldown dalam detik (0 jika tidak sedang cooldown). */
    public double getAttackCooldown() {
        return state == BossState.COOLDOWN ? (double) stateTicksLeft / getTicksPerSecond() : 0.0;
    }

    public boolean isVulnerable() {
        return vulnerable;
    }

    /** BX2 - Mengatur lama cooldown serangan sesuai tingkat kesulitan. */
    public void setCooldownSeconds(double cooldownSeconds) {
        if (cooldownSeconds <= 0) {
            throw new IllegalArgumentException("Cooldown harus positif: " + cooldownSeconds);
        }
        this.cooldownSeconds = cooldownSeconds;
    }

    public double getCooldownSeconds() {
        return cooldownSeconds;
    }
}
