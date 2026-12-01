package nangorblast.view.gui;

import java.awt.event.KeyEvent;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

import javax.swing.SwingUtilities;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import nangorblast.view.InputSource;
import nangorblast.view.PlayerCommand;

/**
 * Input keyboard real-time selama permainan (F01.2.3, F02.3).
 *
 * <ul>
 *   <li>Aksi sekali tekan (bomb, ganti bomb, detonate, pause) dikirim satu kali per tekanan;
 *       auto-repeat dari OS diabaikan.</li>
 *   <li>Tombol gerak yang ditahan dikirim ulang setiap {@link #REPEAT_MS} ms oleh thread
 *       {@code input}, tanpa bergantung pada kecepatan auto-repeat OS yang berbeda-beda di
 *       Windows, macOS, dan Linux. Jika dua arah ditahan, arah yang terakhir ditekan menang.
 *       Kecepatan gerak sebenarnya dibatasi oleh {@code Player.move} sesuai speed player.</li>
 * </ul>
 */
public final class SwingKeyInput implements InputSource, KeyHandler {

    /** Interval pengiriman ulang command gerak selama tombol ditahan. */
    public static final long REPEAT_MS = 50;

    private static final Logger log = LoggerFactory.getLogger(SwingKeyInput.class);

    private final GameWindow window;
    private final KeyBindings bindings;

    /** Command gerak yang sedang ditahan, urut dari yang paling lama ditekan. Dijaga oleh {@code this}. */
    private final Deque<PlayerCommand> heldMoves = new ArrayDeque<>();
    private volatile Consumer<PlayerCommand> sink;
    private ScheduledExecutorService repeater;

    SwingKeyInput(GameWindow window, KeyBindings bindings) {
        this.window = window;
        this.bindings = bindings;
    }

    @Override
    public synchronized void start(Consumer<PlayerCommand> sink) {
        if (this.sink != null) {
            return;
        }
        heldMoves.clear();
        this.sink = sink;
        repeater = Executors.newSingleThreadScheduledExecutor(runnable -> {
            Thread thread = new Thread(runnable, "input");
            thread.setDaemon(true);
            return thread;
        });
        repeater.scheduleAtFixedRate(this::repeatHeldMoves, REPEAT_MS, REPEAT_MS, TimeUnit.MILLISECONDS);
        SwingUtilities.invokeLater(() -> window.setKeyHandler(this));
        log.info("Input dimulai");
    }

    @Override
    public synchronized void stop() {
        if (sink == null) {
            return;
        }
        sink = null;
        repeater.shutdownNow();
        repeater = null;
        heldMoves.clear();
        SwingUtilities.invokeLater(() -> window.clearKeyHandler(this));
        log.info("Input dihentikan");
    }

    @Override
    public void keyPressed(KeyEvent e, boolean repeat) {
        Optional<PlayerCommand> found = bindings.lookup(e.getKeyCode(), e.getKeyLocation());
        if (found.isEmpty() || repeat) {
            return;
        }
        PlayerCommand command = found.get();
        emit(command);
        if (KeyBindings.isMove(command.command())) {
            synchronized (this) {
                heldMoves.remove(command);
                heldMoves.addLast(command);
            }
        }
    }

    @Override
    public void keyReleased(KeyEvent e) {
        bindings.lookup(e.getKeyCode(), e.getKeyLocation()).ifPresent(command -> {
            synchronized (this) {
                heldMoves.remove(command);
            }
        });
    }

    @Override
    public synchronized void focusLost() {
        heldMoves.clear();
    }

    /** Mengirim ulang arah terakhir yang ditahan, satu per player. */
    private void repeatHeldMoves() {
        List<PlayerCommand> toSend = new ArrayList<>();
        synchronized (this) {
            Set<Integer> players = new HashSet<>();
            for (Iterator<PlayerCommand> it = heldMoves.descendingIterator(); it.hasNext(); ) {
                PlayerCommand command = it.next();
                if (players.add(command.playerId())) {
                    toSend.add(command);
                }
            }
        }
        toSend.forEach(this::emit);
    }

    private void emit(PlayerCommand command) {
        Consumer<PlayerCommand> target = sink;
        if (target != null) {
            target.accept(command);
        }
    }
}
