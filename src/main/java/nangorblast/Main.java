package nangorblast;

import java.awt.GraphicsEnvironment;
import java.nio.file.Path;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import nangorblast.controller.GameController;
import nangorblast.util.GameConfig;
import nangorblast.util.NangorBlastException;
import nangorblast.view.UserInterface;
import nangorblast.view.gui.SwingUI;

/**
 * Entry point Nangor Blast.
 *
 * <pre>
 *   java -jar target/nangor-blast.jar [--config path/ke/game.properties]
 * </pre>
 */
public final class Main {

    private static final Logger log = LoggerFactory.getLogger(Main.class);

    private Main() {
    }

    public static void main(String[] args) {
        // nama aplikasi di menu bar dan dock macOS; harus diset sebelum AWT dimuat
        System.setProperty("apple.awt.application.name", "Nangor Blast");
        Thread.setDefaultUncaughtExceptionHandler(
                (thread, e) -> log.error("Error tidak tertangani di thread {}", thread.getName(), e));

        try {
            GameConfig config = loadConfig(args);
            try (UserInterface ui = SwingUI.create()) {
                new GameController(config, ui).run();
            }
        } catch (NangorBlastException e) {
            fail("Error: " + e.getMessage(), e);
        } catch (RuntimeException e) {
            fail("Terjadi error tak terduga: " + e, e);
        }
    }

    private static GameConfig loadConfig(String[] args) throws NangorBlastException {
        Path configPath = GameConfig.DEFAULT_PATH;
        for (int i = 0; i < args.length; i++) {
            switch (args[i]) {
                case "--config" -> {
                    if (i + 1 >= args.length) {
                        throw new NangorBlastException("--config membutuhkan path file");
                    }
                    configPath = Path.of(args[++i]);
                }
                case "--help", "-h" -> {
                    System.out.println("Penggunaan: java -jar nangor-blast.jar [--config <path>]");
                    System.exit(0);
                }
                default -> throw new NangorBlastException("Argumen tidak dikenal: " + args[i]);
            }
        }
        return GameConfig.load(configPath);
    }

    /**
     * Mencatat error, menampilkannya (dialog jika ada layar, karena program bisa dibuka tanpa
     * terminal), lalu keluar. Window yang masih terbuka ikut ditutup oleh System.exit.
     */
    private static void fail(String message, Exception e) {
        log.error("Program berhenti karena error", e);
        System.err.println(message);
        if (!GraphicsEnvironment.isHeadless()) {
            try {
                SwingUtilities.invokeAndWait(() -> JOptionPane.showMessageDialog(
                        null, message, "Nangor Blast", JOptionPane.ERROR_MESSAGE));
            } catch (Exception dialogError) {
                log.warn("Gagal menampilkan dialog error", dialogError);
            }
        }
        System.exit(1);
    }
}
