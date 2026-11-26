package nangorblast.view.gui;

import java.awt.GraphicsEnvironment;
import java.lang.reflect.InvocationTargetException;
import java.util.concurrent.atomic.AtomicReference;

import javax.swing.SwingUtilities;

import nangorblast.util.NangorBlastException;
import nangorblast.view.UserInterface;
import nangorblast.view.audio.AudioEngine;
import nangorblast.view.audio.SoundPlayer;

/** Membuka window game dan merangkai {@link SwingView} dengan {@link SwingKeyInput}. */
public final class SwingUI {

    private SwingUI() {
    }

    public static UserInterface create() throws NangorBlastException {
        if (GraphicsEnvironment.isHeadless()) {
            throw new NangorBlastException("Nangor Blast membutuhkan layar (display) untuk menampilkan GUI");
        }
        SoundPlayer audio = AudioEngine.open();
        AtomicReference<GameWindow> window = new AtomicReference<>();
        try {
            SwingUtilities.invokeAndWait(() -> window.set(new GameWindow(audio)));
        } catch (InvocationTargetException e) {
            throw new NangorBlastException("Gagal membuka window: " + e.getCause().getMessage(), e.getCause());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new NangorBlastException("Dibatalkan saat membuka window", e);
        }
        return new UserInterface(new SwingView(window.get(), audio),
                new SwingKeyInput(window.get(), KeyBindings.defaults()));
    }
}
