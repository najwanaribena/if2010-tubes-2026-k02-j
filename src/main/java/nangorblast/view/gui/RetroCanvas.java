package nangorblast.view.gui;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Toolkit;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;

import javax.swing.JComponent;
import javax.swing.Timer;

/**
 * Kanvas pixel beresolusi tetap {@value #WIDTH}x{@value #HEIGHT} yang diperbesar dengan skala
 * bulat (nearest neighbor) agar setiap pixel tetap kotak dan tajam.
 *
 * <p>Skala dihitung dalam pixel layar asli, sehingga tetap tajam di layar HiDPI Windows dan
 * macOS yang memakai skala tampilan seperti 125% atau 200%.
 */
final class RetroCanvas extends JComponent {

    static final int WIDTH = 256;
    static final int HEIGHT = 240;

    /** Satu layar yang menggambar dirinya ke framebuffer. Dipanggil di Event Dispatch Thread. */
    interface Scene {
        void draw(Pixels p, long time);

        /** Layar yang bergerak sendiri (tanpa input) digambar ulang terus selama tampil. */
        default boolean animated() {
            return false;
        }
    }

    /** Jeda antar-frame untuk layar animasi, sekitar 30 frame per detik. */
    private static final int ANIMATION_MS = 33;

    private final BufferedImage frame = new BufferedImage(WIDTH, HEIGHT, BufferedImage.TYPE_INT_RGB);
    private final Color border = new Color(Palette.BLACK);
    private Scene scene = (p, time) -> p.fill(0, 0, WIDTH, HEIGHT, Palette.BLACK);
    private boolean muted;
    /** Speaker abu-abu dengan tanda silang merah. */
    private static final String[] MUTE_ICON = {
        "...l......",
        "..ll.r...r",
        "llll..r.r.",
        "llll...r..",
        "llll..r.r.",
        "..ll.r...r",
        "...l......",
    };
    private AchievementToast toast;
    /** Hanya berjalan selama layar yang tampil beranimasi (misalnya menu utama). */
    private final Timer animation = new Timer(ANIMATION_MS, e -> repaint());

    RetroCanvas() {
        setOpaque(true);
    }

    /**
     * Timer animasi dihentikan saat window ditutup. Timer yang masih berjalan terus mengirim
     * event ke EDT, sehingga AWT tidak pernah berhenti dan program tidak keluar setelah EXIT.
     */
    @Override
    public void removeNotify() {
        animation.stop();
        super.removeNotify();
    }

    void setScene(Scene scene) {
        this.scene = scene;
        if (scene.animated()) {
            animation.start();
        } else {
            animation.stop();
        }
        repaint();
    }

    /** BX6 - Notifikasi achievement digambar di atas layar mana pun. */
    void setToast(AchievementToast toast) {
        this.toast = toast;
    }

    /** BX7 - Ikon speaker dicoret di pojok kanan atas, di semua layar, selama suara dimatikan. */
    void setMuted(boolean muted) {
        this.muted = muted;
        repaint();
    }

    @Override
    public Dimension getPreferredSize() {
        return new Dimension(WIDTH * 3, HEIGHT * 3);
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        Pixels pixels = new Pixels(frame);
        scene.draw(pixels, System.currentTimeMillis());
        if (muted) {
            int x = WIDTH - MUTE_ICON[0].length() - 3;
            pixels.fill(x - 1, 2, MUTE_ICON[0].length() + 2, MUTE_ICON.length + 2, Palette.BLACK);
            pixels.sprite(MUTE_ICON, x, 3);
        }
        if (toast != null) {
            toast.draw(pixels, System.currentTimeMillis());
        }

        Graphics2D g = (Graphics2D) graphics.create();
        AffineTransform t = g.getTransform();
        int deviceW = (int) Math.round(getWidth() * t.getScaleX());
        int deviceH = (int) Math.round(getHeight() * t.getScaleY());
        // gambar langsung dalam pixel layar asli supaya skala bulat tidak terdistorsi skala OS
        g.setTransform(AffineTransform.getTranslateInstance(t.getTranslateX(), t.getTranslateY()));

        int scale = Math.max(1, Math.min(deviceW / WIDTH, deviceH / HEIGHT));
        int x = (deviceW - WIDTH * scale) / 2;
        int y = (deviceH - HEIGHT * scale) / 2;
        g.setColor(border);
        g.fillRect(0, 0, deviceW, deviceH);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        g.drawImage(frame, x, y, WIDTH * scale, HEIGHT * scale, null);
        g.dispose();
        // Linux menahan buffer gambar; sync supaya animasi tidak tersendat
        Toolkit.getDefaultToolkit().sync();
    }
}
