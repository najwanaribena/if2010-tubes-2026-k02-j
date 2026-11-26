package nangorblast.view.gui;

import java.util.ArrayDeque;
import java.util.Deque;

import javax.swing.Timer;

import nangorblast.model.achievement.Achievement;
import nangorblast.view.audio.Sound;
import nangorblast.view.audio.SoundPlayer;

/**
 * BX6 - Notifikasi "achievement terbuka" di bagian bawah layar, di bawah board sehingga
 * tidak menutupi permainan. Muncul di semua layar, termasuk layar menang/kalah.
 *
 * <p>Beberapa achievement yang terbuka bersamaan ditampilkan bergantian. Semua method
 * dipanggil di Event Dispatch Thread.
 */
final class AchievementToast {

    static final int SLIDE_MS = 200;
    static final int VISIBLE_MS = 3000;
    static final int TOTAL_MS = SLIDE_MS + VISIBLE_MS + SLIDE_MS;

    private static final int FRAME_MS = 33;
    private static final int X = 10;
    private static final int W = RetroCanvas.WIDTH - 2 * X;
    private static final int H = 26;
    private static final int MARGIN = 2;

    private final Deque<Achievement> queue = new ArrayDeque<>();
    private final SoundPlayer audio;
    private final Timer timer;
    private Achievement current;
    private long shownAt;

    AchievementToast(SoundPlayer audio, Runnable repaint) {
        this.audio = audio;
        // menu tidak menggambar ulang sendiri, jadi selama notifikasi tampil layar diperbarui di sini
        this.timer = new Timer(FRAME_MS, e -> {
            if (current != null && System.currentTimeMillis() - shownAt >= TOTAL_MS) {
                next();
            }
            repaint.run();
        });
    }

    void show(Achievement achievement) {
        queue.add(achievement);
        if (current == null) {
            next();
        }
    }

    private void next() {
        current = queue.poll();
        if (current == null) {
            timer.stop();
            return;
        }
        shownAt = System.currentTimeMillis();
        audio.play(Sound.ACHIEVEMENT);
        timer.start();
    }

    void draw(Pixels p, long now) {
        if (current == null) {
            return;
        }
        int y = p.height() - offset(now - shownAt);
        p.fill(X, y, W, H, Palette.BLACK);
        p.frame(X, y, W, H, Palette.YELLOW);
        p.frame(X + 2, y + 2, W - 4, H - 4, Palette.DARK_BROWN);
        Sprites.trophy(p, X + 6, y + 8, true);

        int textX = X + 22;
        String label = "UNLOCKED: ";
        p.text(label, textX, y + 5, Palette.LIGHT_GRAY);
        p.text(current.getTitle(), textX + BitmapFont.width(label, 1), y + 5, Palette.YELLOW);
        p.text(current.getDescription(), textX, y + 15, Palette.WHITE);
    }

    /** Tinggi bagian kotak yang sudah terlihat dari bawah layar: naik, diam, lalu turun. */
    private static int offset(long elapsed) {
        int full = H + MARGIN;
        if (elapsed < SLIDE_MS) {
            return (int) (full * elapsed / SLIDE_MS);
        }
        long remaining = TOTAL_MS - elapsed;
        if (remaining < SLIDE_MS) {
            return (int) (full * Math.max(0, remaining) / SLIDE_MS);
        }
        return full;
    }
}
