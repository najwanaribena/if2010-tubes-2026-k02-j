package nangorblast.view;

import java.util.function.Consumer;

/**
 * Sumber input real-time selama permainan berlangsung (state PLAYING).
 * Implementasi: JLineInput (CLI), nanti SwingKeyInput (GUI).
 *
 * <p>Input diterjemahkan menjadi {@link PlayerCommand} lalu diteruskan ke {@code sink}
 * (biasanya {@code BlockingQueue::offer} milik game loop). InputSource tidak pernah
 * mengubah state game secara langsung.
 */
public interface InputSource {

    /** Mulai membaca input di thread terpisah. */
    void start(Consumer<PlayerCommand> sink);

    /** Berhenti membaca input (misalnya sebelum menampilkan menu pause / game over). */
    void stop();
}
