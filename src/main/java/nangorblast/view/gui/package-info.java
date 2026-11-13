/**
 * Implementasi GUI (bonus B01) - belum dikerjakan.
 *
 * <p>Rencana: {@code SwingView implements GameView} dan {@code SwingKeyInput implements InputSource}
 * (KeyListener yang menerjemahkan KeyEvent menjadi PlayerCommand), lalu daftarkan di
 * {@link nangorblast.view.UIFactory}. Model dan controller tidak perlu diubah.
 *
 * <p>Catatan Swing: semua update komponen harus lewat Event Dispatch Thread, jadi
 * {@code render()} cukup membungkus penggambaran dengan {@code SwingUtilities.invokeLater(...)}.
 */
package nangorblast.view.gui;
