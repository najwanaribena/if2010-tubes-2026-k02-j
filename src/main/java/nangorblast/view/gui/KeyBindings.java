package nangorblast.view.gui;

import java.awt.event.KeyEvent;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import nangorblast.view.Command;
import nangorblast.view.PlayerCommand;

/**
 * Pemetaan key code ({@link KeyEvent}{@code .VK_*}) ke {@link PlayerCommand}.
 *
 * <p>Memakai key code, bukan karakter, sehingga tidak terpengaruh Caps Lock atau Shift.
 * Player 1 dan Player 2 memakai tombol berbeda (syarat bonus B04).
 */
public final class KeyBindings {

    private final Map<Integer, PlayerCommand> bindings;

    public KeyBindings(Map<Integer, PlayerCommand> bindings) {
        this.bindings = Map.copyOf(bindings);
    }

    public static KeyBindings defaults() {
        Map<Integer, PlayerCommand> map = new HashMap<>();
        // Player 1
        map.put(KeyEvent.VK_W, new PlayerCommand(1, Command.MOVE_UP));
        map.put(KeyEvent.VK_A, new PlayerCommand(1, Command.MOVE_LEFT));
        map.put(KeyEvent.VK_S, new PlayerCommand(1, Command.MOVE_DOWN));
        map.put(KeyEvent.VK_D, new PlayerCommand(1, Command.MOVE_RIGHT));
        map.put(KeyEvent.VK_SPACE, new PlayerCommand(1, Command.PLACE_BOMB));
        map.put(KeyEvent.VK_B, new PlayerCommand(1, Command.PLACE_BOMB));
        map.put(KeyEvent.VK_E, new PlayerCommand(1, Command.SWITCH_BOMB_TYPE));
        map.put(KeyEvent.VK_Q, new PlayerCommand(1, Command.DETONATE));
        // Player 2 (bonus B04)
        map.put(KeyEvent.VK_I, new PlayerCommand(2, Command.MOVE_UP));
        map.put(KeyEvent.VK_J, new PlayerCommand(2, Command.MOVE_LEFT));
        map.put(KeyEvent.VK_K, new PlayerCommand(2, Command.MOVE_DOWN));
        map.put(KeyEvent.VK_L, new PlayerCommand(2, Command.MOVE_RIGHT));
        map.put(KeyEvent.VK_O, new PlayerCommand(2, Command.PLACE_BOMB));
        map.put(KeyEvent.VK_U, new PlayerCommand(2, Command.SWITCH_BOMB_TYPE));
        map.put(KeyEvent.VK_Y, new PlayerCommand(2, Command.DETONATE));
        // Umum
        map.put(KeyEvent.VK_P, new PlayerCommand(1, Command.PAUSE));
        map.put(KeyEvent.VK_ESCAPE, new PlayerCommand(1, Command.PAUSE));
        return new KeyBindings(map);
    }

    public Optional<PlayerCommand> lookup(int keyCode) {
        return Optional.ofNullable(bindings.get(keyCode));
    }

    /** Command gerak dikirim berulang selama tombolnya ditahan. */
    public static boolean isMove(Command command) {
        return switch (command) {
            case MOVE_UP, MOVE_DOWN, MOVE_LEFT, MOVE_RIGHT -> true;
            default -> false;
        };
    }
}
