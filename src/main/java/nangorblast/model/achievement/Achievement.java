package nangorblast.model.achievement;

/**
 * BX6 - Daftar achievement, dalam urutan tampil di layar Achievements.
 * Syarat terbukanya diperiksa oleh {@link AchievementTracker}.
 */
public enum Achievement {
    FIRST_BLOOD("FIRST BLOOD", "KALAHKAN MUSUH PERTAMAMU"),
    MULTI_KILL("MULTI KILL", "KALAHKAN " + AchievementTracker.MULTI_KILL_ENEMIES + " MUSUH DENGAN 1 LEDAKAN"),
    PHASE_TWO("PHASE TWO", "BUAT DRACO MASUK FASE 2"),
    DRAGON_SLAYER("DRAGON SLAYER", "KALAHKAN BOSS DRACO"),
    UNTOUCHABLE("UNTOUCHABLE", "MENANG TANPA TERKENA DAMAGE"),
    CLUTCH("CLUTCH", "MENANG DENGAN SISA 1 NYAWA"),
    LAST_SECOND("LAST SECOND", "MENANG DI " + AchievementTracker.LAST_SECOND_SECONDS + " DETIK TERAKHIR"),
    SPEEDRUNNER("SPEEDRUNNER", "MENANG DALAM " + AchievementTracker.SPEEDRUN_SECONDS / 60 + " MENIT"),
    ARSENAL("ARSENAL", "PAKAI 3 JENIS BOMB DALAM 1 GAME"),
    COLLECTOR("COLLECTOR", "AMBIL SEMUA JENIS POWER-UP"),
    PYROMANIAC("PYROMANIAC", "PASANG TOTAL " + AchievementTracker.PYROMANIAC_BOMBS + " BOMB"),
    OOPS("OOPS", "TERKENA LEDAKAN BOMB SENDIRI");

    private final String title;
    private final String description;

    Achievement(String title, String description) {
        this.title = title;
        this.description = description;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }
}
