package nangorblast.model.event;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Event bus sederhana (Observer pattern, generics).
 *
 * <pre>{@code
 * bus.subscribe(GameEvent.EnemyDefeated.class, e -> score.add(e.enemy().getScoreValue()));
 * bus.publish(new GameEvent.EnemyDefeated(enemy));
 * }</pre>
 *
 * Listener dipanggil secara sinkron di thread yang mem-publish. Thread-safe.
 */
public class GameEventBus {

    private static final Logger log = LoggerFactory.getLogger(GameEventBus.class);

    private final Map<Class<? extends GameEvent>, List<Consumer<? super GameEvent>>> listeners =
            new ConcurrentHashMap<>();

    public <T extends GameEvent> void subscribe(Class<T> type, Consumer<? super T> listener) {
        Consumer<? super GameEvent> wrapped = event -> listener.accept(type.cast(event));
        listeners.computeIfAbsent(type, k -> new CopyOnWriteArrayList<>()).add(wrapped);
    }

    public void publish(GameEvent event) {
        log.debug("Event: {}", event);
        listeners.forEach((type, subscribers) -> {
            if (type.isInstance(event)) {
                subscribers.forEach(listener -> listener.accept(event));
            }
        });
    }

    /** Menghapus semua listener (dipakai saat kembali ke menu / restart). */
    public void clear() {
        listeners.clear();
    }
}
