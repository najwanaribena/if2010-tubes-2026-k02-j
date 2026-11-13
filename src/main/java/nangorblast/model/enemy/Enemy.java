package nangorblast.model.enemy;

import nangorblast.model.entity.Entity;
import nangorblast.model.entity.Position;
import nangorblast.model.entity.Tickable;

/**
 * F05 - Enemy.
 *
 * <p>Atribut sesuai F05.1. Turunkan menjadi NormalEnemy (F05.2) dan
 * BossEnemy / Draco (F05.3), lalu implementasikan tick().
 * Saat enemy dikalahkan, publish {@code GameEvent.EnemyDefeated} ke event bus
 * supaya skor (F08) bertambah.
 *
 * <p>TODO: patrol/chase (disarankan Strategy pattern), pola serangan boss.
 */
public abstract class Enemy extends Entity implements Tickable {

    private final int maxHealth;
    private final int scoreValue;
    private int health;
    private double speed;

    protected Enemy(Position spawnPosition, int maxHealth, double speed, int scoreValue) {
        super(spawnPosition);
        this.maxHealth = maxHealth;
        this.health = maxHealth;
        this.speed = speed;
        this.scoreValue = scoreValue;
    }

    @Override
    public void reset() {
        super.reset();
        health = maxHealth;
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

    public double getSpeed() {
        return speed;
    }

    protected void setSpeed(double speed) {
        this.speed = speed;
    }

    public int getScoreValue() {
        return scoreValue;
    }
}
