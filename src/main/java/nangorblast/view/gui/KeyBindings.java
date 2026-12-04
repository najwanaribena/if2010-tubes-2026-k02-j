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

    /**
     * Tombol yang dibedakan kiri/kanan (Shift, Ctrl) disimpan dengan kunci
     * {@code keyCode | lokasi << 16}, sedangkan tombol biasa cukup memakai keyCode.
     */
    private static final int LOCATION_SHIFT = 16;

    private final Map<Integer, PlayerCommand> bindings;

    public KeyBindings(Map<Integer, PlayerCommand> bindings) {
        this.bindings = Map.copyOf(bindings);
    }

    /**
     * Kunci map untuk tombol yang hanya berlaku di satu sisi keyboard,
     * misalnya Shift kanan: {@code sided(KeyEvent.VK_SHIFT, KeyEvent.KEY_LOCATION_RIGHT)}.
     */
    public static int sided(int keyCode, int location) {
        return keyCode | (location << LOCATION_SHIFT);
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
        // Player 2 (bonus B04): panah + tombol di sisi kanan keyboard
        map.put(KeyEvent.VK_UP, new PlayerCommand(2, Command.MOVE_UP));
        map.put(KeyEvent.VK_LEFT, new PlayerCommand(2, Command.MOVE_LEFT));
        map.put(KeyEvent.VK_DOWN, new PlayerCommand(2, Command.MOVE_DOWN));
        map.put(KeyEvent.VK_RIGHT, new PlayerCommand(2, Command.MOVE_RIGHT));
        map.put(KeyEvent.VK_ENTER, new PlayerCommand(2, Command.PLACE_BOMB));
        map.put(sided(KeyEvent.VK_SHIFT, KeyEvent.KEY_LOCATION_RIGHT), new PlayerCommand(2, Command.SWITCH_BOMB_TYPE));
        map.put(sided(KeyEvent.VK_CONTROL, KeyEvent.KEY_LOCATION_RIGHT), new PlayerCommand(2, Command.DETONATE));
        // cadangan untuk keyboard laptop yang tidak punya Ctrl kanan
        map.put(KeyEvent.VK_PERIOD, new PlayerCommand(2, Command.DETONATE));
        // Umum
        map.put(KeyEvent.VK_P, new PlayerCommand(1, Command.PAUSE));
        map.put(KeyEvent.VK_ESCAPE, new PlayerCommand(1, Command.PAUSE));
        return new KeyBindings(map);
    }

    /** Mencari command untuk tombol tanpa memperhatikan sisi keyboard. */
    public Optional<PlayerCommand> lookup(int keyCode) {
        return Optional.ofNullable(bindings.get(keyCode));
    }

    /**
     * Mencari command dengan memperhatikan sisi keyboard (kiri/kanan). Binding khusus sisi
     * diperiksa lebih dulu, misalnya Shift kanan untuk Player 2, lalu binding biasa.
     *
     * @param location nilai {@link KeyEvent#getKeyLocation()}
     */
    public Optional<PlayerCommand> lookup(int keyCode, int location) {
        PlayerCommand sidedCommand = bindings.get(sided(keyCode, location));
        return sidedCommand != null ? Optional.of(sidedCommand) : lookup(keyCode);
    }

    /** Command gerak dikirim berulang selama tombolnya ditahan. */
    public static boolean isMove(Command command) {
        return switch (command) {
            case MOVE_UP, MOVE_DOWN, MOVE_LEFT, MOVE_RIGHT -> true;
            default -> false;
        };
    }
}
