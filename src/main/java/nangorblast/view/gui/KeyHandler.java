package nangorblast.view.gui;

import java.awt.event.KeyEvent;

/**
 * Penerima input keyboard untuk layar yang sedang aktif.
 *
 * <p>{@link GameWindow} meneruskan semua tombol ke satu KeyHandler aktif, terlepas dari
 * komponen mana yang sedang fokus. Ini menghindari masalah fokus Swing yang berbeda-beda
 * antara Windows, macOS, dan Linux. Semua method dipanggil di Event Dispatch Thread.
 */
interface KeyHandler {

    /**
     * @param repeat true jika event ini auto-repeat dari OS karena tombol masih ditahan
     */
    void keyPressed(KeyEvent e, boolean repeat);

    default void keyReleased(KeyEvent e) {
        // default: abaikan
    }

    /** Window kehilangan fokus (mis. alt-tab); tombol yang sedang ditahan harus dilepas. */
    default void focusLost() {
        // default: tidak ada state yang perlu dilepas
    }

    /**
     * @return true jika layar sedang menerima input ketikan teks (mis. nama map di Map Maker),
     *         sehingga shortcut global seperti tombol M (mute) diteruskan sebagai huruf biasa
     */
    default boolean handlesTextInput() {
        return false;
    }
}
