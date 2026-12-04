package nangorblast.view.gui;

import java.awt.event.KeyEvent;
import java.util.Arrays;
import java.util.List;
import java.util.function.Consumer;

import nangorblast.model.entity.Direction;
import nangorblast.model.player.PlayerCharacter;
import nangorblast.view.audio.Sound;
import nangorblast.view.audio.SoundPlayer;

/**
 * BX3 - Layar Pilih Karakter, muncul setelah pemain memilih START GAME.
 *
 * <p><b>Penjelasan sederhana:</b> layar ini menampilkan kartu-kartu karakter berjajar.
 * Pemain menggeser pilihan dengan panah kiri/kanan (atau A/D), lalu menekan Enter/Space
 * untuk mulai bermain. Di bawah kartu ditampilkan kelebihan dan kekurangan karakter
 * yang sedang dipilih, supaya pemain bisa memilih sesuai gaya bermainnya.
 *
 * <p>BX5 - Kartu karakter rahasia (GNOME) tampil sebagai "?" yang terkunci sampai pemain
 * memasukkan Konami Code di menu utama. Kartu terkunci ini juga menjadi petunjuk bahwa
 * ada rahasia di dalam game.
 *
 * <p>Kontrol: KIRI/KANAN atau A/D memilih, angka 1-4 langsung memilih, ENTER/SPACE mulai,
 * ESC kembali ke menu utama.
 */
final class CharacterSelectScene implements RetroCanvas.Scene, KeyHandler {

    private static final List<PlayerCharacter> ALL = Arrays.asList(PlayerCharacter.values());
    private static final int CARD_W = 48;
    private static final int CARD_H = 36;
    private static final int CARD_GAP = 8;
    private static final int CARD_Y = 42;
    /** Kecepatan tertinggi di antara karakter, dipakai sebagai panjang penuh bar kecepatan. */
    private static final double FASTEST = ALL.stream().mapToDouble(PlayerCharacter::getBaseSpeed).max().orElse(1);

    private final SoundPlayer audio;
    private Consumer<PlayerCharacter> onDone = c -> { };
    private boolean secretUnlocked;
    /** B04 - Pemain yang sedang memilih (1 atau 2) dan apakah sedang mode co-op. */
    private int playerId = 1;
    private boolean coop;
    private int selected;
    private boolean locked;
    private String message;

    CharacterSelectScene(SoundPlayer audio) {
        this.audio = audio;
    }

    /**
     * @param secretUnlocked BX5 - true jika Konami Code sudah ditemukan
     * @param playerId       B04 - pemain yang memilih (1 atau 2)
     * @param coop           B04 - true pada mode 2 pemain; layar menampilkan label PLAYER 1/2
     * @param onDone         menerima karakter pilihan, atau null jika pemain menekan ESC
     */
    KeyHandler prepare(boolean secretUnlocked, int playerId, boolean coop, Consumer<PlayerCharacter> onDone) {
        this.secretUnlocked = secretUnlocked;
        this.playerId = playerId;
        this.coop = coop;
        this.onDone = onDone;
        this.selected = 0;
        this.locked = false;
        this.message = null;
        return this;
    }

    // ---- input ----

    @Override
    public void keyPressed(KeyEvent e, boolean repeat) {
        if (locked) {
            return;
        }
        int code = e.getKeyCode();
        switch (code) {
            case KeyEvent.VK_LEFT, KeyEvent.VK_A, KeyEvent.VK_KP_LEFT -> move(-1);
            case KeyEvent.VK_RIGHT, KeyEvent.VK_D, KeyEvent.VK_KP_RIGHT -> move(1);
            case KeyEvent.VK_ENTER, KeyEvent.VK_SPACE -> {
                if (!repeat) {
                    confirm();
                }
            }
            case KeyEvent.VK_ESCAPE -> {
                if (!repeat) {
                    locked = true;
                    audio.play(Sound.MENU_SELECT);
                    onDone.accept(null);
                }
            }
            default -> {
                int number = code - KeyEvent.VK_1;
                if (!repeat && number >= 0 && number < ALL.size()) {
                    selected = number;
                    confirm();
                }
            }
        }
    }

    private void move(int delta) {
        selected = Math.floorMod(selected + delta, ALL.size());
        message = null;
        audio.play(Sound.MENU_MOVE);
    }

    private void confirm() {
        PlayerCharacter character = ALL.get(selected);
        if (isLocked(character)) {
            // BX5 - karakter rahasia belum bisa dipilih: beri petunjuk, jangan mulai game
            message = "TERKUNCI. CARI KODE RAHASIA DI MENU UTAMA";
            audio.play(Sound.PLAYER_HURT);
            return;
        }
        locked = true;
        audio.play(Sound.MENU_SELECT);
        onDone.accept(character);
    }

    private boolean isLocked(PlayerCharacter character) {
        return character.isSecret() && !secretUnlocked;
    }

    // ---- gambar ----

    @Override
    public void draw(Pixels p, long time) {
        p.fill(0, 0, p.width(), p.height(), Palette.BLACK);
        p.textCentered("PILIH KARAKTER", 12, Palette.YELLOW, 2);
        if (coop) {
            // B04 - tandai giliran siapa, dengan warna yang sama seperti di How to Play dan HUD
            p.textCentered("PLAYER " + playerId, 31, playerId == 2 ? Palette.RED : Palette.LIGHT_BLUE, 1);
        }

        int total = ALL.size() * CARD_W + (ALL.size() - 1) * CARD_GAP;
        int x = (p.width() - total) / 2;
        for (int i = 0; i < ALL.size(); i++) {
            drawCard(p, ALL.get(i), i, x, time);
            x += CARD_W + CARD_GAP;
        }
        drawDetails(p, ALL.get(selected));

        if (message != null) {
            p.textCentered(message, 196, Palette.RED, 1);
        }
        // B04 - setelah Player 1 memilih, giliran Player 2, jadi Enter belum langsung mulai
        String next = coop && playerId == 1 ? "ENTER LANJUT" : "ENTER MULAI";
        p.textCentered("KIRI/KANAN PILIH   " + next, 214, Palette.GRAY, 1);
        p.textCentered("ESC KEMBALI", 225, Palette.GRAY, 1);
    }

    private void drawCard(Pixels p, PlayerCharacter character, int index, int x, long time) {
        boolean active = index == selected;
        p.fill(x, CARD_Y, CARD_W, CARD_H, active ? Palette.DARK_GRAY : Palette.BLACK);
        p.frame(x, CARD_Y, CARD_W, CARD_H, active ? Palette.YELLOW : Palette.GRAY);
        p.text(String.valueOf(index + 1), x + 3, CARD_Y + 3, active ? Palette.YELLOW : Palette.GRAY);

        int spriteX = x + (CARD_W - Sprites.TILE) / 2;
        int spriteY = CARD_Y + 12;
        if (isLocked(character)) {
            // tanda tanya besar (skala 2 = 10x14 pixel) di tengah kartu
            p.text("?", spriteX + 3, spriteY + 1, Palette.LIGHT_GRAY, 2);
            return;
        }
        // karakter yang sedang dipilih sedikit melompat-lompat
        int bob = active && time / 250 % 2 == 0 ? -1 : 0;
        // B04 - Player 2 selalu berbaju merah, sama seperti di dalam permainan
        int suit = coop && playerId == 2 ? Palette.RED : Sprites.suitOf(character);
        Sprites.character(p, spriteX, spriteY + bob, character, suit,
                Direction.DOWN, false, time);
    }

    private void drawDetails(Pixels p, PlayerCharacter character) {
        int left = 32;
        if (isLocked(character)) {
            p.textCentered("???", 96, Palette.LIGHT_GRAY, 2);
            p.textCentered("KARAKTER RAHASIA", 122, Palette.WHITE, 1);
            return;
        }
        p.textCentered(character.getDisplayName(), 96, Palette.WHITE, 2);
        p.textCentered(character.getDescription(), 122, Palette.LIGHT_BLUE, 1);

        // bar kecepatan awal: semakin panjang semakin cepat
        int barY = 144;
        p.text("KECEPATAN", left, barY, Palette.WHITE);
        int barX = left + 84;
        int barW = 104;
        p.frame(barX, barY - 1, barW, 9, Palette.GRAY);
        int filled = (int) Math.round((barW - 4) * character.getBaseSpeed() / FASTEST);
        p.fill(barX + 2, barY + 1, filled, 5, Palette.GREEN);

        p.text("TENDANG BOMB", left, barY + 16, Palette.WHITE);
        p.text(character.canKickBombs() ? "BISA" : "TIDAK", barX, barY + 16,
                character.canKickBombs() ? Palette.LIGHT_GREEN : Palette.RED);

        if (character.canKickBombs()) {
            p.text("LUNCURAN", left, barY + 30, Palette.WHITE);
            boolean fast = character.getKickStepTicks() <= 1;
            p.text(fast ? "CEPAT" : "SEDANG", barX, barY + 30, fast ? Palette.YELLOW : Palette.WHITE);
        }
    }
}
