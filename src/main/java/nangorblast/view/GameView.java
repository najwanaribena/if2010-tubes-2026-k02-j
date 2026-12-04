package nangorblast.view;

import java.util.List;
import java.util.function.Function;

import nangorblast.model.game.Difficulty;
import nangorblast.model.achievement.AchievementStore;
import nangorblast.model.game.GameContext;
import nangorblast.model.game.GameState;
import nangorblast.model.leaderboard.LeaderboardEntry;
import nangorblast.model.map.GameMap;
import nangorblast.model.player.PlayerCharacter;

/**
 * Kontrak tampilan (bagian "View" dari MVC). Implementasi: {@code SwingView}; test memakai view palsu.
 *
 * <p>Aturan: View hanya MEMBACA model (lewat {@code context.read(...)}), tidak pernah mengubahnya.
 * Interaksi menu (pilih opsi, validasi input menu) adalah urusan View; hasilnya dikembalikan
 * ke controller dalam bentuk enum.
 */
public interface GameView extends AutoCloseable {

    /**
     * Dipanggil sekali oleh controller sebelum menu pertama. View boleh men-subscribe event
     * dari {@code context.getEventBus()} (mis. untuk efek suara), tetapi tetap tidak boleh
     * mengubah model.
     */
    default void observe(GameContext context) {
        // default: tidak men-subscribe apa pun
    }

    /** F09.1 - Tampilkan menu utama dan tunggu sampai pemain memilih opsi yang valid. */
    MenuOption showMainMenu();

    /**
     * B04 - Tampilkan layar pilih mode (1 atau 2 pemain), layar pertama setelah Start Game.
     *
     * @return mode yang dipilih, atau null jika pemain membatalkan (kembali ke menu)
     */
    default PlayerMode showModeSelect() {
        return PlayerMode.ONE_PLAYER;
    }

    /**
     * BX2 - Tampilkan layar pilih tingkat kesulitan, setelah layar pilih mode.
     *
     * @return tingkat kesulitan yang dipilih, atau null jika pemain membatalkan (kembali ke menu)
     */
    default Difficulty showDifficultySelect() {
        return Difficulty.defaultDifficulty();
    }

    /**
     * BX3 - Tampilkan layar pilih karakter setelah Start Game. Pada mode 2 pemain (B04)
     * layar ini ditampilkan dua kali, untuk Player 1 lalu Player 2.
     *
     * @param mode     mode yang dipilih sebelumnya
     * @param playerId pemain yang sedang memilih (1 atau 2)
     * @return karakter yang dipilih, atau null jika pemain membatalkan (kembali ke menu)
     */
    default PlayerCharacter showCharacterSelect(PlayerMode mode, int playerId) {
        return PlayerCharacter.defaultCharacter();
    }

    /**
     * B03 - Tampilkan layar pemilihan map sebelum memulai permainan (default, custom, atau random).
     *
     * @param defaultMapPreview pratinjau map default (boleh null jika gagal dimuat)
     * @param customMaps        daftar nama map buatan pemain yang tersimpan
     * @param customMapPreview  loader pratinjau untuk nama map custom (mengembalikan null jika gagal)
     */
    default MapChoice showMapSelect(GameMap defaultMapPreview, List<String> customMaps,
                                    Function<String, GameMap> customMapPreview) {
        return new MapChoice.Default();
    }

    /** B03 - Tampilkan editor Map Maker; kembali ke menu utama setelah pemain keluar. */
    default void showMapMaker(MapMakerActions actions) {
        // default: tidak ada editor
    }

    /**
     * BX4 - Meminta pemain memasukkan nama setelah match selesai di mode 1 player untuk disimpan
     * ke leaderboard.
     *
     * @param initialName nama terakhir yang dipakai di sesi ini (boleh kosong/null)
     * @return nama yang dimasukkan pemain, atau null jika pemain menekan ESC untuk melewati
     */
    default String showPlayerNameInput(String initialName) {
        return initialName == null || initialName.isBlank() ? "PLAYER" : initialName;
    }

    /**
     * BX4 - Tampilkan daftar skor tertinggi Leaderboard.
     *
     * @return true jika pemain meminta reset leaderboard (controller mereset lalu menampilkan lagi),
     *         false jika pemain kembali ke menu utama
     */
    default boolean showLeaderboard(List<LeaderboardEntry> entries) {
        return false;
    }

    /**
     * BX4 - Tampilkan Leaderboard setelah match selesai (menang atau kalah) dengan sorotan
     * warna kuning pada skor run yang baru saja selesai.
     *
     * @param entries    daftar Top 10 skor terbaru
     * @param currentRun entri skor dari match yang baru selesai
     * @param rank       peringkat 1-based jika masuk Top 10, atau -1 jika belum masuk Top 10
     */
    default void showPostMatchLeaderboard(List<LeaderboardEntry> entries, LeaderboardEntry currentRun, int rank) {
        // default: tidak ada tampilan pasca-match
    }

    /** F09.1.1 - Tampilkan petunjuk permainan; kembali setelah pemain selesai membaca. */
    void showHowToPlay();

    /**
     * BX6 - Tampilkan daftar achievement beserta progresnya.
     *
     * @return true jika pemain meminta reset progres (controller yang melakukan reset,
     *         lalu memanggil method ini lagi), false jika pemain kembali ke menu
     */
    default boolean showAchievements(AchievementStore.Snapshot progress) {
        return false;
    }

    /** Dipanggil sekali sebelum game loop mulai menggambar (mis. bersihkan layar, sembunyikan kursor). */
    default void enterGameScreen() {
        // default: tidak ada persiapan khusus
    }

    /**
     * F09.3 Print Map - gambar kondisi permainan terbaru (map, entitas, nyawa, skor, timer).
     * Dipanggil berulang kali dari thread "render".
     */
    void render(GameContext context);

    /** Dipanggil sekali setelah game loop berhenti (pause atau game over). */
    default void exitGameScreen() {
        // default: tidak ada pembersihan khusus
    }

    /** F09.5 - Tampilkan menu pause dan tunggu pilihan pemain. */
    PauseOption showPauseMenu();

    /** F09.4 / F08 - Tampilkan hasil akhir (WIN/LOSE) dan skor akhir. */
    void showGameOver(GameState result, int finalScore);

    /** Pesan kesalahan (map tidak valid, input salah, dll). */
    void showError(String message);

    @Override
    default void close() {
        // default: tidak ada resource yang perlu ditutup
    }
}
