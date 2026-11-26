package nangorblast.controller;

import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import nangorblast.model.entity.Direction;
import nangorblast.model.event.GameEvent;
import nangorblast.model.game.GameContext;
import nangorblast.model.player.Player;
import nangorblast.view.PlayerCommand;

/**
 * F09.3 Player Action - meneruskan {@link PlayerCommand} ke aksi Player yang sesuai.
 *
 * <p>Dipanggil oleh game loop sambil memegang write lock GameContext.
 * Command PAUSE tidak diproses di sini karena ditangani langsung oleh {@link GameLoop}.
 */
public class CommandHandler {

    private static final Logger log = LoggerFactory.getLogger(CommandHandler.class);

    public void handle(PlayerCommand command, GameContext context) {
        Optional<Player> target = context.findPlayer(command.playerId()).filter(Player::isAlive);
        if (target.isEmpty()) {
            log.trace("Command {} diabaikan: player {} tidak ada atau sudah kalah",
                    command.command(), command.playerId());
            return;
        }
        Player player = target.get();

        switch (command.command()) {
            case MOVE_UP -> player.move(Direction.UP, context);
            case MOVE_DOWN -> player.move(Direction.DOWN, context);
            case MOVE_LEFT -> player.move(Direction.LEFT, context);
            case MOVE_RIGHT -> player.move(Direction.RIGHT, context);
            case PLACE_BOMB -> player.placeBomb(context);
            case SWITCH_BOMB_TYPE -> {
                player.switchBombType();
                context.getEventBus().publish(
                        new GameEvent.BombTypeSwitched(player, player.getSelectedBombType()));
            }
            case DETONATE -> player.detonate(context);
            case PAUSE -> {
                // ditangani GameLoop
            }
        }
    }
}
