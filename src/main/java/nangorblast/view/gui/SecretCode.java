package nangorblast.view.gui;

import java.awt.event.KeyEvent;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;

/**
 * BX5 - Easter Egg: pendeteksi kode rahasia dari urutan tombol.
 *
 * <p><b>Penjelasan sederhana:</b> di menu utama, jika pemain menekan urutan tombol
 * "Konami Code" yang terkenal dari game-game klasik, yaitu
 * <pre>
 *   ATAS ATAS BAWAH BAWAH KIRI KANAN KIRI KANAN B A
 * </pre>
 * maka karakter rahasia GNOME terbuka di layar Pilih Karakter (BX3). Kode ini tidak
 * tertulis di How to Play, jadi hanya pemain yang "tahu" yang bisa menemukannya.
 *
 * <p><b>Kenapa ini bukan sekadar hiasan (syarat BXX)?</b> Hadiahnya adalah karakter yang
 * benar-benar bisa dimainkan dengan kemampuan berbeda (cepat + tendangan kuat), sehingga
 * menemukan Easter Egg mengubah cara bermain.
 *
 * <p><b>Cara kerja:</b> class ini menyimpan beberapa tombol terakhir yang ditekan (sebanyak
 * panjang kode) di sebuah antrean. Setiap ada tombol baru, tombol paling lama dibuang, lalu
 * isi antrean dibandingkan dengan kode. Dengan cara ini, salah tekan di tengah tidak masalah:
 * pemain cukup mengulang, dan kode tetap terdeteksi walaupun didahului tombol lain.
 */
final class SecretCode {

    /** Konami Code: harus memakai tombol PANAH (bukan WASD), lalu B, lalu A. */
    static final List<Integer> KONAMI = List.of(
            KeyEvent.VK_UP, KeyEvent.VK_UP, KeyEvent.VK_DOWN, KeyEvent.VK_DOWN,
            KeyEvent.VK_LEFT, KeyEvent.VK_RIGHT, KeyEvent.VK_LEFT, KeyEvent.VK_RIGHT,
            KeyEvent.VK_B, KeyEvent.VK_A);

    private final List<Integer> sequence;
    /** Tombol-tombol terakhir yang ditekan, paling lama di depan (Collections: Deque). */
    private final Deque<Integer> recent = new ArrayDeque<>();

    SecretCode(List<Integer> sequence) {
        if (sequence == null || sequence.isEmpty()) {
            throw new IllegalArgumentException("Kode rahasia tidak boleh kosong");
        }
        this.sequence = List.copyOf(sequence);
    }

    /**
     * Mencatat satu tombol.
     *
     * @return true tepat pada saat urutan kode selesai dimasukkan
     */
    boolean press(int keyCode) {
        recent.addLast(keyCode);
        if (recent.size() > sequence.size()) {
            recent.removeFirst();
        }
        if (recent.size() == sequence.size() && List.copyOf(recent).equals(sequence)) {
            recent.clear();
            return true;
        }
        return false;
    }

    /** Mengosongkan riwayat tombol (mis. saat menu dibuka ulang). */
    void reset() {
        recent.clear();
    }
}
