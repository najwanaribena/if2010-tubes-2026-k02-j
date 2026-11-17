package nangorblast.model.enemy;

import java.util.List;
import java.util.Random;

import nangorblast.model.enemy.attack.AttackPattern;
import nangorblast.model.enemy.attack.draco.Bite;
import nangorblast.model.enemy.attack.draco.FireBreath;
import nangorblast.model.enemy.attack.draco.Swoop;
import nangorblast.model.enemy.attack.draco.WingGust;
import nangorblast.model.entity.Position;

/**
 * F05.3.2 - Boss Green Garden (simbol 'B').
 *
 * <p>Empat serangan: {@link FireBreath}, {@link Bite}, {@link Swoop}, {@link WingGust}.
 * Draco rentan setelah menyelesaikan Fire Breath dan Swoop. Perubahan fase 2 (durasi lebih
 * singkat, jangkauan dan area lebih besar) diurus masing-masing pola serangan berdasarkan fase.
 */
public class Draco extends BossEnemy {

    public static final double DEFAULT_SPEED = 1.0;

    private final List<AttackPattern> patterns =
            List.of(new FireBreath(), new Bite(), new Swoop(), new WingGust());

    public Draco(Position spawnPosition) {
        this(spawnPosition, new Random());
    }

    /** Konstruktor dengan Random tertentu, berguna untuk unit test. */
    public Draco(Position spawnPosition, Random random) {
        super(spawnPosition, DEFAULT_SPEED, random);
    }

    @Override
    protected List<AttackPattern> attackPatterns(int phase) {
        // Draco memakai empat serangan yang sama di kedua fase; yang berubah parameternya.
        return patterns;
    }
}
