package nangorblast.view.gui;

import java.awt.event.KeyEvent;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.IntConsumer;

import nangorblast.view.audio.Sound;
import nangorblast.view.audio.SoundPlayer;

/**
 * Daftar pilihan menu yang dikendalikan keyboard.
 *
 * <ul>
 *   <li>Panah atas/bawah atau W/S memindahkan kursor, Enter/Space memilih.</li>
 *   <li>Angka 1..n langsung memilih opsi ke-n.</li>
 *   <li>Escape menjalankan aksi batal (jika ada).</li>
 *   <li>Tombol karakter lain dianggap input tidak valid (F09.1.2 poin 6).</li>
 * </ul>
 * Setelah satu opsi dipilih, menu terkunci sampai {@link #reset()} dipanggil.
 */
final class Menu implements KeyHandler {

    static final int LINE_HEIGHT = 14;
    /** Jarak kursor dari tepi teks opsi, dalam pixel. */
    private static final int CURSOR_GAP = 10;

    private final List<String> options;
    private final IntConsumer onChoose;
    private final Runnable onCancel;
    private final Consumer<String> onInvalid;
    private final SoundPlayer audio;
    private int selected;
    private boolean locked;

    /**
     * @param onCancel  dipanggil saat Escape ditekan, boleh null
     * @param onInvalid menerima pesan kesalahan saat tombol yang tidak valid ditekan
     * @param audio     bunyi saat kursor bergerak dan saat opsi dipilih (BX7)
     */
    Menu(List<String> options, IntConsumer onChoose, Runnable onCancel, Consumer<String> onInvalid,
            SoundPlayer audio) {
        this.options = List.copyOf(options);
        this.onChoose = onChoose;
        this.onCancel = onCancel;
        this.onInvalid = onInvalid;
        this.audio = audio;
    }

    void reset() {
        selected = 0;
        locked = false;
    }

    /** BX2 - Memindahkan kursor ke opsi tertentu, misalnya pilihan bawaan sebuah layar. */
    void select(int index) {
        if (index >= 0 && index < options.size()) {
            selected = index;
        }
    }

    /** Indeks opsi yang sedang disorot kursor. */
    int selected() {
        return selected;
    }

    @Override
    public void keyPressed(KeyEvent e, boolean repeat) {
        int code = e.getKeyCode();
        switch (code) {
            case KeyEvent.VK_UP, KeyEvent.VK_W, KeyEvent.VK_KP_UP -> move(-1);
            case KeyEvent.VK_DOWN, KeyEvent.VK_S, KeyEvent.VK_KP_DOWN -> move(1);
            default -> {
                // tombol yang masih ditahan dari layar sebelumnya tidak boleh langsung memilih
                if (!repeat) {
                    confirmKey(e);
                }
            }
        }
    }

    private void confirmKey(KeyEvent e) {
        int code = e.getKeyCode();
        if (code == KeyEvent.VK_ENTER || code == KeyEvent.VK_SPACE) {
            choose(selected);
            return;
        }
        if (code == KeyEvent.VK_ESCAPE) {
            if (onCancel != null && !locked) {
                locked = true;
                audio.play(Sound.MENU_SELECT);
                onCancel.run();
            }
            return;
        }
        int number = digitOf(code);
        if (number >= 1 && number <= options.size()) {
            choose(number - 1);
            return;
        }
        char c = e.getKeyChar();
        if (c != KeyEvent.CHAR_UNDEFINED && !Character.isISOControl(c) && !e.isActionKey()) {
            onInvalid.accept("PILIHAN TIDAK VALID: '" + c + "'");
        }
    }

    private static int digitOf(int keyCode) {
        if (keyCode >= KeyEvent.VK_0 && keyCode <= KeyEvent.VK_9) {
            return keyCode - KeyEvent.VK_0;
        }
        if (keyCode >= KeyEvent.VK_NUMPAD0 && keyCode <= KeyEvent.VK_NUMPAD9) {
            return keyCode - KeyEvent.VK_NUMPAD0;
        }
        return -1;
    }

    private void move(int delta) {
        if (!locked && options.size() > 1) {
            selected = Math.floorMod(selected + delta, options.size());
            audio.play(Sound.MENU_MOVE);
        }
    }

    void choose(int index) {
        if (locked) {
            return;
        }
        locked = true;
        selected = index;
        audio.play(Sound.MENU_SELECT);
        onChoose.accept(index);
    }

    /** Lebar opsi terpanjang, dalam pixel (tanpa kursor). */
    int width() {
        return options.stream().mapToInt(o -> BitmapFont.width(o, 1)).max().orElse(0);
    }

    /** Menggambar menu sebagai satu blok rata kiri di tengah layar, dengan kursor '>' pada opsi terpilih. */
    void draw(Pixels p, int y) {
        int x = (p.width() - width()) / 2;
        for (int i = 0; i < options.size(); i++) {
            boolean active = i == selected;
            if (active) {
                p.text(">", x - CURSOR_GAP, y, Palette.YELLOW);
            }
            p.text(options.get(i), x, y, active ? Palette.YELLOW : Palette.WHITE);
            y += LINE_HEIGHT;
        }
    }

    /** Seperti {@link #draw}, tetapi tiap opsi rata tengah sendiri-sendiri (dipakai menu utama). */
    void drawCentered(Pixels p, int y) {
        for (int i = 0; i < options.size(); i++) {
            String option = options.get(i);
            int x = (p.width() - BitmapFont.width(option, 1)) / 2;
            boolean active = i == selected;
            if (active) {
                p.text(">", x - CURSOR_GAP, y, Palette.YELLOW);
            }
            p.text(option, x, y, active ? Palette.YELLOW : Palette.WHITE);
            y += LINE_HEIGHT;
        }
    }
}
