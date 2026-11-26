package nangorblast.view.gui;

import java.awt.event.KeyEvent;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

import nangorblast.model.achievement.Achievement;
import nangorblast.model.achievement.AchievementStore;
import nangorblast.model.achievement.AchievementTracker;
import nangorblast.model.powerup.PowerUpType;
import nangorblast.view.audio.Sound;
import nangorblast.view.audio.SoundPlayer;

/**
 * BX6 - Daftar achievement: piala kuning untuk yang sudah terbuka, abu-abu untuk yang belum.
 *
 * <p>Atas/bawah memilih achievement dan menampilkan syaratnya, R mereset progres (dengan
 * konfirmasi), Esc/Enter kembali ke menu utama.
 */
final class AchievementsScene implements RetroCanvas.Scene {

    private static final Achievement[] ALL = Achievement.values();
    private static final int LIST_Y = 40;
    private static final int ROW = 11;
    private static final int MAX_DESCRIPTION_CHARS = 40;

    private final SoundPlayer audio;
    private final Menu confirm;
    private AchievementStore.Snapshot progress =
            new AchievementStore.Snapshot(Set.of(), 0, Set.of());
    private Consumer<Boolean> onDone = reset -> { };
    private int selected;
    private boolean confirming;

    AchievementsScene(SoundPlayer audio) {
        this.audio = audio;
        this.confirm = new Menu(List.of("TIDAK", "YA, RESET"),
                index -> {
                    if (index == 1) {
                        onDone.accept(true);
                    } else {
                        closeConfirm();
                    }
                },
                this::closeConfirm, text -> { }, audio);
    }

    /** @param onDone menerima true jika pemain memilih reset, false jika kembali ke menu */
    KeyHandler prepare(AchievementStore.Snapshot progress, Consumer<Boolean> onDone) {
        this.progress = progress;
        this.onDone = onDone;
        this.selected = Math.min(selected, ALL.length - 1);
        this.confirming = false;
        return this::keyPressed;
    }

    private void keyPressed(KeyEvent e, boolean repeat) {
        if (confirming) {
            confirm.keyPressed(e, repeat);
            return;
        }
        switch (e.getKeyCode()) {
            case KeyEvent.VK_UP, KeyEvent.VK_W, KeyEvent.VK_KP_UP -> move(-1);
            case KeyEvent.VK_DOWN, KeyEvent.VK_S, KeyEvent.VK_KP_DOWN -> move(1);
            case KeyEvent.VK_ESCAPE, KeyEvent.VK_ENTER, KeyEvent.VK_SPACE, KeyEvent.VK_BACK_SPACE -> {
                if (!repeat) {
                    audio.play(Sound.MENU_SELECT);
                    onDone.accept(false);
                }
            }
            case KeyEvent.VK_R -> {
                if (!repeat) {
                    audio.play(Sound.MENU_SELECT);
                    confirm.reset();
                    confirming = true;
                }
            }
            default -> {
                // tombol lain diabaikan
            }
        }
    }

    private void move(int delta) {
        selected = Math.floorMod(selected + delta, ALL.length);
        audio.play(Sound.MENU_MOVE);
    }

    private void closeConfirm() {
        confirming = false;
    }

    @Override
    public void draw(Pixels p, long time) {
        p.fill(0, 0, p.width(), p.height(), Palette.BLACK);
        p.textCentered("ACHIEVEMENTS", 8, Palette.YELLOW, 2);
        p.textCentered(progress.unlocked().size() + "/" + ALL.length + " TERBUKA", 26, Palette.GRAY, 1);

        for (int i = 0; i < ALL.length; i++) {
            drawRow(p, ALL[i], i == selected, LIST_Y + i * ROW);
        }

        int y = LIST_Y + ALL.length * ROW + 6;
        p.fill(16, y - 4, p.width() - 32, 1, Palette.DARK_GRAY);
        for (String line : Pixels.wrap(ALL[selected].getDescription(), MAX_DESCRIPTION_CHARS)) {
            p.textCentered(line, y, Palette.WHITE, 1);
            y += BitmapFont.LINE_HEIGHT;
        }

        p.textCentered("ESC: KEMBALI   R: RESET", 226, Palette.GRAY, 1);

        if (confirming) {
            drawConfirm(p);
        }
    }

    private void drawRow(Pixels p, Achievement achievement, boolean active, int y) {
        boolean unlocked = progress.isUnlocked(achievement);
        if (active) {
            p.text(">", 16, y + 2, Palette.YELLOW);
        }
        Sprites.trophy(p, 26, y, unlocked);
        int color = active ? Palette.YELLOW : unlocked ? Palette.WHITE : Palette.GRAY;
        p.text(achievement.getTitle(), 42, y + 2, color);

        String counter = unlocked ? "" : counter(achievement);
        if (!counter.isEmpty()) {
            p.textRight(counter, p.width() - 16, y + 2, Palette.GRAY);
        }
    }

    /** Progres achievement yang dihitung lintas game. */
    private String counter(Achievement achievement) {
        return switch (achievement) {
            case PYROMANIAC -> Math.min(progress.bombsPlaced(), AchievementTracker.PYROMANIAC_BOMBS)
                    + "/" + AchievementTracker.PYROMANIAC_BOMBS;
            case COLLECTOR -> progress.powerUpsCollected().size() + "/" + PowerUpType.values().length;
            default -> "";
        };
    }

    private void drawConfirm(Pixels p) {
        p.dither(0, 0, p.width(), p.height(), Palette.BLACK);
        int w = 176;
        int h = 66;
        int x = (p.width() - w) / 2;
        int y = (p.height() - h) / 2;
        p.fill(x, y, w, h, Palette.BLACK);
        p.frame(x, y, w, h, Palette.WHITE);
        p.frame(x + 2, y + 2, w - 4, h - 4, Palette.DARK_GRAY);
        p.textCentered("RESET SEMUA ACHIEVEMENT?", y + 10, Palette.RED, 1);
        confirm.draw(p, y + 30);
    }
}
