package nangorblast.view.gui;

import java.awt.event.KeyEvent;
import java.util.function.Consumer;

import nangorblast.model.entity.Direction;
import nangorblast.model.leaderboard.LeaderboardStore;
import nangorblast.view.audio.Sound;
import nangorblast.view.audio.SoundPlayer;

/**
 * BX4 - Layar input nama pemain setelah match selesai di mode 1 player.
 *
 * <p>Nama ini dipakai untuk mencatat skor akhir pemain ke {@link LeaderboardStore}.
 * Mendukung huruf, angka, spasi, '-', dan '_' (maksimal 12 karakter). Menekan ESC
 * melewati penyimpanan skor dan kembali ke menu utama.
 */
final class PlayerNameScene implements RetroCanvas.Scene {

    private final SoundPlayer audio;
    private final StringBuilder input = new StringBuilder();
    private Consumer<String> onDone = name -> { };
    private String errorMessage;

    private final KeyHandler keyHandler = new KeyHandler() {
        @Override
        public void keyPressed(KeyEvent e, boolean repeat) {
            PlayerNameScene.this.keyPressed(e, repeat);
        }

        @Override
        public boolean handlesTextInput() {
            return true;
        }
    };

    PlayerNameScene(SoundPlayer audio) {
        this.audio = audio;
    }

    /**
     * @param initialName nama terakhir pada sesi ini (boleh kosong/null)
     * @param onDone      menerima nama yang sudah dinormalisasi, atau null jika dibatalkan (ESC)
     */
    KeyHandler prepare(String initialName, Consumer<String> onDone) {
        this.onDone = onDone;
        this.errorMessage = null;
        this.input.setLength(0);
        if (initialName != null && !initialName.isBlank()) {
            this.input.append(LeaderboardStore.normalizeName(initialName));
        }
        return keyHandler;
    }

    private void keyPressed(KeyEvent e, boolean repeat) {
        int code = e.getKeyCode();
        if (code == KeyEvent.VK_ESCAPE) {
            if (!repeat) {
                audio.play(Sound.MENU_SELECT);
                onDone.accept(null);
            }
            return;
        }
        if (code == KeyEvent.VK_ENTER) {
            if (!repeat) {
                confirm();
            }
            return;
        }
        if (code == KeyEvent.VK_BACK_SPACE) {
            if (input.length() > 0) {
                input.deleteCharAt(input.length() - 1);
                errorMessage = null;
                audio.play(Sound.MENU_MOVE);
            }
            return;
        }
        char ch = e.getKeyChar();
        if (LeaderboardStore.isAllowedNameChar(ch) && input.length() < LeaderboardStore.MAX_NAME_LENGTH) {
            if (ch == ' ' && (input.isEmpty() || input.charAt(input.length() - 1) == ' ')) {
                return;
            }
            input.append(Character.toUpperCase(ch));
            errorMessage = null;
            audio.play(Sound.MENU_MOVE);
        }
    }

    private void confirm() {
        String trimmed = input.toString().trim();
        if (trimmed.isEmpty()) {
            errorMessage = "NAMA TIDAK BOLEH KOSONG!";
            audio.play(Sound.PLAYER_HURT);
            return;
        }
        audio.play(Sound.MENU_SELECT);
        onDone.accept(LeaderboardStore.normalizeName(trimmed));
    }

    @Override
    public void draw(Pixels p, long time) {
        p.fill(0, 0, p.width(), p.height(), Palette.BLACK);

        p.textCentered("NAMA PEMAIN", 28, Palette.YELLOW, 2);
        p.textCentered("SIMPAN SKOR KE LEADERBOARD", 50, Palette.GRAY, 1);

        Sprites.player(p, (p.width() - Sprites.TILE) / 2, 66, Palette.BLUE, Direction.DOWN, false, time);

        p.textCentered("MASUKKAN NAMA ANDA (MAKS " + LeaderboardStore.MAX_NAME_LENGTH + "):", 94, Palette.LIGHT_GRAY, 1);

        int boxW = 168;
        int boxH = 22;
        int boxX = (p.width() - boxW) / 2;
        int boxY = 108;
        p.fill(boxX, boxY, boxW, boxH, Palette.DARK_GRAY);
        p.frame(boxX, boxY, boxW, boxH, Palette.YELLOW);

        String shown = input.toString();
        boolean blink = (time / 350 % 2 == 0);
        String withCaret = blink && shown.length() < LeaderboardStore.MAX_NAME_LENGTH ? shown + "_" : shown;
        p.textCentered(withCaret, boxY + 8, Palette.WHITE, 1);

        p.textCentered("HURUF, ANGKA, SPASI, -, _", 136, Palette.GRAY, 1);

        if (errorMessage != null) {
            p.textCentered(errorMessage, 158, Palette.RED, 1);
        }

        p.textCentered("ENTER: SIMPAN   ESC: LEWATI", 214, Palette.WHITE, 1);
        p.textCentered("BACKSPACE: HAPUS HURUF", 226, Palette.GRAY, 1);
    }
}
