package nangorblast.model.game;

import java.util.List;

/**
 * BX2 - Tingkat kesulitan permainan.
 *
 * <p>NORMAL memakai nilai persis dari spesifikasi wajib (F05, F06, F09), jadi fitur wajib tetap
 * dinilai dengan aturan aslinya. EASY dan HARD hanya menggeser angka-angka berikut:
 *
 * <table>
 *   <caption>Nilai per tingkat</caption>
 *   <tr><th></th><th>EASY</th><th>NORMAL</th><th>HARD</th></tr>
 *   <tr><td>Kecepatan enemy</td><td>x0,75</td><td>x1</td><td>x1,5</td></tr>
 *   <tr><td>Jarak deteksi Chase Enemy</td><td>2</td><td>3</td><td>5</td></tr>
 *   <tr><td>Cooldown serangan Draco</td><td>7 dtk</td><td>5 dtk</td><td>3 dtk</td></tr>
 *   <tr><td>Timer awal</td><td>x1,5</td><td>x1</td><td>x0,75</td></tr>
 *   <tr><td>Peluang drop Power-Up</td><td>45%</td><td>30%</td><td>20%</td></tr>
 *   <tr><td>Pengali skor</td><td>x0,5</td><td>x1</td><td>x2</td></tr>
 * </table>
 */
public enum Difficulty {

    EASY("EASY", 0.75, 2, 7.0, 1.5, 0.45, 0.5,
            List.of("MUSUH LEBIH LAMBAT", "TIMER LEBIH PANJANG, DROP 45 PERSEN", "SKOR X0.5")),
    NORMAL("NORMAL", 1.0, 3, 5.0, 1.0, 0.30, 1.0,
            List.of("SESUAI ATURAN STANDAR", "TIMER NORMAL, DROP 30 PERSEN", "SKOR X1")),
    HARD("HARD", 1.5, 5, 3.0, 0.75, 0.20, 2.0,
            List.of("MUSUH CEPAT, DRACO LEBIH AGRESIF", "TIMER LEBIH PENDEK, DROP 20 PERSEN", "SKOR X2"));

    private final String label;
    private final double enemySpeedMultiplier;
    private final int chaseRange;
    private final double bossCooldownSeconds;
    private final double timerMultiplier;
    private final double dropChance;
    private final double scoreMultiplier;
    private final List<String> summary;

    Difficulty(String label, double enemySpeedMultiplier, int chaseRange, double bossCooldownSeconds,
            double timerMultiplier, double dropChance, double scoreMultiplier, List<String> summary) {
        this.label = label;
        this.enemySpeedMultiplier = enemySpeedMultiplier;
        this.chaseRange = chaseRange;
        this.bossCooldownSeconds = bossCooldownSeconds;
        this.timerMultiplier = timerMultiplier;
        this.dropChance = dropChance;
        this.scoreMultiplier = scoreMultiplier;
        this.summary = summary;
    }

    /** Tingkat kesulitan bawaan, sama dengan aturan spesifikasi. */
    public static Difficulty defaultDifficulty() {
        return NORMAL;
    }

    public String getLabel() {
        return label;
    }

    /** Pengali kecepatan Normal Enemy dan Boss. */
    public double getEnemySpeedMultiplier() {
        return enemySpeedMultiplier;
    }

    /** Jarak deteksi Chase Enemy (jarak Manhattan, dalam tile). */
    public int getChaseRange() {
        return chaseRange;
    }

    /** Lama cooldown Boss setelah menyerang, dalam detik. */
    public double getBossCooldownSeconds() {
        return bossCooldownSeconds;
    }

    /** Peluang Destructible Block menjatuhkan Power-Up saat hancur. */
    public double getDropChance() {
        return dropChance;
    }

    public double getScoreMultiplier() {
        return scoreMultiplier;
    }

    /** Tiga baris ringkasan untuk layar Pilih Kesulitan. */
    public List<String> getSummary() {
        return summary;
    }

    /** Timer awal setelah disesuaikan, minimal 1 detik. */
    public int scaleTimer(int baseSeconds) {
        return Math.max(1, (int) Math.round(baseSeconds * timerMultiplier));
    }

    /** Poin setelah dikali pengali skor. */
    public int scaleScore(int points) {
        return (int) Math.round(points * scoreMultiplier);
    }
}
