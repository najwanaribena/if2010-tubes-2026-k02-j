package nangorblast.model.event;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import nangorblast.model.entity.Position;
import nangorblast.model.player.Player;

class GameEventBusTest {

    @Test
    void listenerOnlyReceivesSubscribedEventType() {
        GameEventBus bus = new GameEventBus();
        List<GameEvent> received = new ArrayList<>();
        bus.subscribe(GameEvent.PlayerDied.class, received::add);

        Player player = new Player(1, new Position(1, 1));
        bus.publish(new GameEvent.PlayerReachedExit(player));
        bus.publish(new GameEvent.PlayerDied(player));

        assertEquals(List.of(new GameEvent.PlayerDied(player)), received);
    }
}
