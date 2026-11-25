package nangorblast.model.enemy.attack;

import nangorblast.model.enemy.BossEnemy;
import nangorblast.model.entity.Position;
import nangorblast.model.game.GameContext;

/**
 * F05.3.1 - Pola serangan boss (Strategy pattern).
 *
 * <p>Setiap serangan Draco (Fire Breath, Bite, Swoop, Wing Gust) adalah satu implementasi.
 * Boss lain (Leviathan, Hades, dst.) cukup membuat implementasi baru tanpa mengubah
 * {@link BossEnemy}.
 */
public interface AttackPattern {

    String getName();

    /**
     * Apakah serangan bisa dipakai pada kondisi sekarang (F05.3.1 poin 2: "sesuai kondisi dan
     * jangkauannya").
     *
     * @param target posisi player yang menjadi sasaran
     * @param phase  fase boss (1 atau 2)
     */
    boolean canUse(BossEnemy boss, GameContext context, Position target, int phase);

    /**
     * Menentukan arah dan area serangan saat Warning dimulai. Hasilnya tidak berubah sampai
     * serangan selesai (F05.3.1 poin 5).
     */
    AttackPlan plan(BossEnemy boss, GameContext context, Position target, int phase);

    /** true jika boss menjadi rentan setelah serangan ini selesai (F05.3.1 aturan umum poin 4). */
    boolean makesBossVulnerable();

    /**
     * Dipanggil setiap tick selama serangan aktif. Default tidak melakukan apa-apa; dipakai
     * serangan yang menggerakkan boss seperti Swoop.
     *
     * @param elapsedTicks tick yang sudah berjalan sejak serangan aktif (mulai dari 1)
     * @param totalTicks   durasi aktif serangan dalam tick
     */
    default void onActiveTick(BossEnemy boss, GameContext context, AttackPlan plan,
                              int elapsedTicks, int totalTicks) {
    }
}
