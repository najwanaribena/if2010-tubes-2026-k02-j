package nangorblast.view.gui;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Toolkit;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;

import javax.swing.JComponent;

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
    }

    /** Penerima klik/drag mouse dalam koordinat kanvas 256x240 (dipakai oleh Map Maker). */
    interface MouseHandler {
        default void mousePressed(int x, int y, int button) {
        }

        default void mouseDragged(int x, int y, int button) {
        }

        default void mouseReleased(int x, int y, int button) {
        }
    }

    private final BufferedImage frame = new BufferedImage(WIDTH, HEIGHT, BufferedImage.TYPE_INT_RGB);
    private final Color border = new Color(Palette.BLACK);
    private Scene scene = (p, time) -> p.fill(0, 0, WIDTH, HEIGHT, Palette.BLACK);
    private MouseHandler mouseHandler;
    private int pressedButton;
    private double drawOriginX;
    private double drawOriginY;
    private double drawScaleX = 1.0;
    private double drawScaleY = 1.0;
    private boolean muted;
    private AchievementToast toast;

    RetroCanvas() {
        setOpaque(true);
        MouseAdapter adapter = new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                pressedButton = e.getButton();
                if (mouseHandler != null) {
                    mouseHandler.mousePressed(toCanvasX(e.getX()), toCanvasY(e.getY()), pressedButton);
                    repaint();
                }
            }

            @Override
            public void mouseDragged(MouseEvent e) {
                if (mouseHandler != null) {
                    mouseHandler.mouseDragged(toCanvasX(e.getX()), toCanvasY(e.getY()), pressedButton);
                    repaint();
                }
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                if (mouseHandler != null) {
                    mouseHandler.mouseReleased(toCanvasX(e.getX()), toCanvasY(e.getY()), e.getButton());
                    repaint();
                }
                pressedButton = 0;
            }
        };
        addMouseListener(adapter);
        addMouseMotionListener(adapter);
    }

    void setScene(Scene scene) {
        this.scene = scene;
        repaint();
    }

    void setMouseHandler(MouseHandler handler) {
        this.mouseHandler = handler;
    }

    private int toCanvasX(int componentX) {
        return (int) Math.floor((componentX - drawOriginX) / drawScaleX);
    }

    private int toCanvasY(int componentY) {
        return (int) Math.floor((componentY - drawOriginY) / drawScaleY);
    }

    /** BX6 - Notifikasi achievement digambar di atas layar mana pun. */
    void setToast(AchievementToast toast) {
        this.toast = toast;
    }

    /** BX7 - Tulisan MUTE di pojok kanan atas, di semua layar. */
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
            pixels.textRight("MUTE", WIDTH - 3, 3, Palette.GRAY);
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
        drawOriginX = x / t.getScaleX();
        drawOriginY = y / t.getScaleY();
        drawScaleX = scale / t.getScaleX();
        drawScaleY = scale / t.getScaleY();
        g.setColor(border);
        g.fillRect(0, 0, deviceW, deviceH);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        g.drawImage(frame, x, y, WIDTH * scale, HEIGHT * scale, null);
        g.dispose();
        // Linux menahan buffer gambar; sync supaya animasi tidak tersendat
        Toolkit.getDefaultToolkit().sync();
    }
}
