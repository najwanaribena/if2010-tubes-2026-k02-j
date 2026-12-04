package nangorblast.model.enemy;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import nangorblast.model.bomb.BombType;
import nangorblast.model.bomb.Explosion;
import nangorblast.model.entity.Entity;
import nangorblast.model.entity.Position;
import nangorblast.model.entity.Tickable;
import nangorblast.model.event.GameEvent;
import nangorblast.model.game.GameContext;
import nangorblast.model.player.Player;

/**
 * F05 - Enemy.
 *
 * <p>Atribut sesuai F05.1 (position dan active diwarisi dari {@link Entity}).
 * Subclass: {@link NormalEnemy} (F05.2) dan {@link BossEnemy} / {@link Draco} (F05.3).
 *
 * <h2>Alur tick (Template Method)</h2>
 * {@link #tick(GameContext)} selalu menjalankan urutan yang sama:
 * <ol>
 *   <li>cek apakah enemy berdiri di tile Explosion, lalu terima damage</li>
 *   <li>cek kontak dengan player (F01.2.2)</li>
 *   <li>{@link #update(GameContext)}: perilaku khusus subclass (gerak, serangan)</li>
 *   <li>cek kontak lagi jika enemy berpindah tile</li>
 * </ol>
 *
 * <h2>Waktu</h2>
 * Semua durasi dihitung dalam tick (lihat {@link Tickable}). Jumlah tick per detik diatur lewat
 * {@link #setTicksPerSecond(int)}; nilai default {@value #DEFAULT_TICKS_PER_SECOND} sesuai
 * {@code tick.ms=100} di config.
 *
 * <p>Saat health habis, enemy menjadi nonaktif dan mem-publish {@link GameEvent.EnemyDefeated}
 * tepat satu kali, sehingga skor (F08) bertambah.
 */
public abstract class Enemy extends Entity implements Tickable {

    private static final Logger log = LoggerFactory.getLogger(Enemy.class);

    /** Sesuai {@code tick.ms=100} (10 tick per detik). */
    public static final int DEFAULT_TICKS_PER_SECOND = 10;

    private final int maxHealth;
    private final int scoreValue;
    private int health;
    private double speed;
    /** BX2 - Pengali kecepatan dari tingkat kesulitan (1 = NORMAL). */
    private double speedMultiplier = 1.0;
    private int ticksPerSecond = DEFAULT_TICKS_PER_SECOND;

    /** Explosion yang sudah memberi damage, supaya satu ledakan hanya dihitung sekali. */
    private final Set<Explosion> explosionsTaken = Collections.newSetFromMap(new IdentityHashMap<>());

    protected Enemy(Position spawnPosition, int maxHealth, double speed, int scoreValue) {
        super(spawnPosition);
        this.maxHealth = maxHealth;
        this.health = maxHealth;
        this.speed = speed;
        this.scoreValue = scoreValue;
    }

    // ---- tick (Template Method) ----

    /**
     * Subclass sebaiknya meng-override {@link #update(GameContext)}, bukan method ini, supaya
     * pengecekan ledakan dan kontak tetap berjalan.
     */
    @Override
    public void tick(GameContext context) {
        if (!isActive()) {
            return;
        }
        checkExplosions(context);
        if (!isActive()) {
            return;
        }
        Position before = getPosition();
        checkContact(context);
        update(context);
        // cek lagi hanya jika enemy berpindah tile, supaya kontak di tile yang sama tidak dihitung dua kali
        if (isActive() && !getPosition().equals(before)) {
            checkContact(context);
        }
    }

    /** Perilaku khusus tiap jenis enemy, dipanggil sekali per tick selama enemy aktif. */
    protected void update(GameContext context) {
        // default: diam
    }

    // ---- damage dari Explosion (F03.2.5) ----

    private void checkExplosions(GameContext context) {
        explosionsTaken.removeIf(explosion -> !explosion.isActive());
        for (Explosion explosion : context.getExplosions()) {
            if (explosion.isActive() && explosion.getAffectedTiles().contains(getPosition())) {
                hitByExplosion(explosion, context);
                if (!isActive()) {
                    return;
                }
            }
        }
    }

    /**
     * Menerima damage dari {@code explosion}. Boleh dipanggil juga dari kode Explosion (F03);
     * ledakan yang sama tidak akan dihitung dua kali.
     *
     * @return true jika enemy menerima damage
     */
    public boolean hitByExplosion(Explosion explosion, GameContext context) {
        if (!isActive() || explosionsTaken.contains(explosion)) {
            return false;
        }
        int damage = damageFrom(explosion.getSourceType());
        if (damage <= 0) {
            return false;
        }
        explosionsTaken.add(explosion);
        applyDamage(damage, context, explosion);
        return true;
    }

    /**
     * Besar damage dari satu Explosion berdasarkan jenis bomb asalnya.
     * Normal Enemy selalu menerima 1 damage (F03.2.5); boss meng-override aturan ini.
     */
    protected int damageFrom(BombType sourceType) {
        return 1;
    }

    /** Mengurangi health; jika habis, enemy dikalahkan. */
    protected void applyDamage(int amount, GameContext context) {
        applyDamage(amount, context, null);
    }

    private void applyDamage(int amount, GameContext context, Explosion cause) {
        health = Math.max(0, health - amount);
        log.info("{} terkena damage {}, health {}/{}", getName(), amount, health, maxHealth);
        context.getEventBus().publish(new GameEvent.EnemyDamaged(this, health));
        onDamaged(context);
        if (health == 0) {
            defeat(context, cause);
        }
    }

    /** Hook setelah menerima damage (misalnya boss berganti fase). */
    protected void onDamaged(GameContext context) {
    }

    private void defeat(GameContext context, Explosion cause) {
        setActive(false);
        log.info("{} dikalahkan di {}", getName(), getPosition());
        context.getEventBus().publish(new GameEvent.EnemyDefeated(this, cause));
    }

    // ---- interaksi dengan player ----

    /** Kontak: player yang berada di tile yang sama menerima 1 damage. */
    private void checkContact(GameContext context) {
        for (Player player : context.getPlayers()) {
            if (player.isActive() && player.isAlive() && player.getPosition().equals(getPosition())) {
                damagePlayer(player, context);
            }
        }
    }

    /**
     * Memberi satu damage ke player lewat {@link Damageable}.
     *
     * @return true jika damage diterapkan
     */
    protected boolean damagePlayer(Player player, GameContext context) {
        return player.takeDamage(this, context);
    }

    /**
     * Mencoba melangkah ke {@code next}. Jika ada player di sana, enemy menyerang lewat kontak
     * dan tidak berpindah (player dan enemy tidak boleh saling tumpuk, F01.2.1).
     *
     * @return true jika enemy berpindah tile
     */
    protected boolean tryStep(Position next, GameContext context) {
        for (Player player : context.getPlayers()) {
            if (player.isActive() && player.isAlive() && player.getPosition().equals(next)) {
                damagePlayer(player, context);
                return false;
            }
        }
        if (!EnemyNavigator.passable(context, this).test(next)) {
            return false;
        }
        setPosition(next);
        return true;
    }

    /** Player hidup terdekat (jarak Manhattan), atau null jika tidak ada. */
    protected Player nearestPlayer(GameContext context) {
        Player nearest = null;
        int best = Integer.MAX_VALUE;
        for (Player player : context.getPlayers()) {
            if (!player.isActive() || !player.isAlive()) {
                continue;
            }
            int distance = player.getPosition().manhattanDistance(getPosition());
            if (distance < best) {
                best = distance;
                nearest = player;
            }
        }
        return nearest;
    }

    // ---- waktu ----

    /** Mengatur jumlah tick per detik; panggil dengan {@code config.ticksPerSecond()}. */
    public void setTicksPerSecond(int ticksPerSecond) {
        if (ticksPerSecond <= 0) {
            throw new IllegalArgumentException("ticksPerSecond harus positif, didapat: " + ticksPerSecond);
        }
        this.ticksPerSecond = ticksPerSecond;
    }

    public int getTicksPerSecond() {
        return ticksPerSecond;
    }

    /** Konversi detik ke tick, minimal 1 tick. */
    protected int ticks(double seconds) {
        return Math.max(1, (int) Math.round(seconds * ticksPerSecond));
    }

    // ---- restart ----

    @Override
    public void reset() {
        super.reset();
        health = maxHealth;
        explosionsTaken.clear();
    }

    // ---- getters ----

    /** Nama untuk log. */
    public String getName() {
        return getClass().getSimpleName();
    }

    public boolean isBoss() {
        return false;
    }

    public int getHealth() {
        return health;
    }

    protected void setHealth(int health) {
        this.health = health;
    }

    public int getMaxHealth() {
        return maxHealth;
    }

    /** Kecepatan efektif: kecepatan dasar dikali pengali tingkat kesulitan (BX2). */
    public double getSpeed() {
        return speed * speedMultiplier;
    }

    /**
     * BX2 - Mengatur pengali kecepatan sesuai tingkat kesulitan. Nilai disimpan terpisah dari
     * kecepatan dasar, jadi memanggilnya berulang kali (misalnya saat restart) tidak menumpuk.
     */
    public void setSpeedMultiplier(double speedMultiplier) {
        if (speedMultiplier <= 0) {
            throw new IllegalArgumentException("Pengali kecepatan harus positif: " + speedMultiplier);
        }
        this.speedMultiplier = speedMultiplier;
    }

    protected void setSpeed(double speed) {
        this.speed = speed;
    }

    public int getScoreValue() {
        return scoreValue;
    }
}
