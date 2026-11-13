package nangorblast.view.cli;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import nangorblast.view.Command;
import nangorblast.view.PlayerCommand;

/**
 * Pemetaan tombol keyboard (CLI) ke {@link PlayerCommand}. Tidak case-sensitive.
 * Player 1 dan Player 2 memakai tombol berbeda (syarat bonus B04).
 */
public final class KeyBindings {

    private final Map<Character, PlayerCommand> bindings;

    public KeyBindings(Map<Character, PlayerCommand> bindings) {
        this.bindings = Map.copyOf(bindings);
    }

    public static KeyBindings defaults() {
        Map<Character, PlayerCommand> map = new HashMap<>();
        // Player 1
        map.put('w', new PlayerCommand(1, Command.MOVE_UP));
        map.put('a', new PlayerCommand(1, Command.MOVE_LEFT));
        map.put('s', new PlayerCommand(1, Command.MOVE_DOWN));
        map.put('d', new PlayerCommand(1, Command.MOVE_RIGHT));
        map.put(' ', new PlayerCommand(1, Command.PLACE_BOMB));
        map.put('b', new PlayerCommand(1, Command.PLACE_BOMB)); // contoh tombol di spesifikasi F02.3.1
        map.put('e', new PlayerCommand(1, Command.SWITCH_BOMB_TYPE));
        map.put('q', new PlayerCommand(1, Command.DETONATE));
        // Player 2 (bonus B04)
        map.put('i', new PlayerCommand(2, Command.MOVE_UP));
        map.put('j', new PlayerCommand(2, Command.MOVE_LEFT));
        map.put('k', new PlayerCommand(2, Command.MOVE_DOWN));
        map.put('l', new PlayerCommand(2, Command.MOVE_RIGHT));
        map.put('o', new PlayerCommand(2, Command.PLACE_BOMB));
        map.put('u', new PlayerCommand(2, Command.SWITCH_BOMB_TYPE));
        map.put('y', new PlayerCommand(2, Command.DETONATE));
        // Umum
        map.put('p', new PlayerCommand(1, Command.PAUSE));
        return new KeyBindings(map);
    }

    public Optional<PlayerCommand> lookup(char key) {
        return Optional.ofNullable(bindings.get(Character.toLowerCase(key)));
    }
}
