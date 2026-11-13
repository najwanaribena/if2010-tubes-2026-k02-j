package nangorblast.controller;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import nangorblast.model.entity.Direction;
import nangorblast.model.entity.Position;
import nangorblast.model.game.GameContext;
import nangorblast.model.player.Player;
import nangorblast.view.Command;
import nangorblast.view.PlayerCommand;

class CommandHandlerTest {

    private final CommandHandler handler = new CommandHandler();
    private GameContext context;
    private Player player;

    @BeforeEach
    void setUp() {
        context = new GameContext();
        player = new Player(1, new Position(1, 1));
        context.getPlayers().add(player);
    }

    @Test
    void moveCommandsSetPlayerDirection() {
        handler.handle(new PlayerCommand(1, Command.MOVE_LEFT), context);
        assertEquals(Direction.LEFT, player.getDirection());

        handler.handle(new PlayerCommand(1, Command.MOVE_UP), context);
        assertEquals(Direction.UP, player.getDirection());
    }

    @Test
    void commandForMissingPlayerIsIgnored() {
        handler.handle(new PlayerCommand(2, Command.MOVE_LEFT), context);

        assertEquals(Direction.DOWN, player.getDirection());
    }

    @Test
    void everyCommandIsHandled() {
        for (Command command : Command.values()) {
            assertDoesNotThrow(() -> handler.handle(new PlayerCommand(1, command), context));
        }
    }
}
