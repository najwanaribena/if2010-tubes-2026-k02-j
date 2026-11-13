package nangorblast.view.cli;

import java.io.IOException;
import java.util.function.Consumer;

import org.jline.terminal.Attributes;
import org.jline.terminal.Terminal;
import org.jline.utils.NonBlockingReader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import nangorblast.view.InputSource;
import nangorblast.view.PlayerCommand;

/**
 * Membaca tombol secara real-time (tanpa Enter) menggunakan JLine raw mode,
 * di thread bernama "input".
 */
public class JLineInput implements InputSource {

    private static final Logger log = LoggerFactory.getLogger(JLineInput.class);
    private static final long POLL_TIMEOUT_MS = 50;

    private final Terminal terminal;
    private final KeyBindings bindings;

    private volatile boolean running;
    private Thread thread;
    private Attributes savedAttributes;

    public JLineInput(Terminal terminal, KeyBindings bindings) {
        this.terminal = terminal;
        this.bindings = bindings;
    }

    @Override
    public synchronized void start(Consumer<PlayerCommand> sink) {
        if (running) {
            return;
        }
        savedAttributes = terminal.enterRawMode();
        running = true;
        thread = new Thread(() -> readLoop(sink), "input");
        thread.setDaemon(true);
        thread.start();
        log.info("Input thread dimulai");
    }

    private void readLoop(Consumer<PlayerCommand> sink) {
        NonBlockingReader reader = terminal.reader();
        while (running) {
            try {
                int c = reader.read(POLL_TIMEOUT_MS);
                if (c == NonBlockingReader.EOF) {
                    break;
                }
                if (c >= 0) {
                    bindings.lookup((char) c).ifPresent(sink);
                }
            } catch (IOException e) {
                log.error("Gagal membaca input", e);
                break;
            }
        }
        running = false;
    }

    @Override
    public synchronized void stop() {
        if (thread == null) {
            return;
        }
        running = false;
        try {
            thread.join(POLL_TIMEOUT_MS * 4);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        thread = null;
        if (savedAttributes != null) {
            terminal.setAttributes(savedAttributes);
            savedAttributes = null;
        }
        log.info("Input thread dihentikan");
    }
}
