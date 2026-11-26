package nangorblast.view;

import nangorblast.model.game.GameContext;
import nangorblast.model.game.GameState;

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

    /** F09.1.1 - Tampilkan petunjuk permainan; kembali setelah pemain selesai membaca. */
    void showHowToPlay();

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
