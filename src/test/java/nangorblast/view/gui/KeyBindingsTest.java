package nangorblast.view.gui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.event.KeyEvent;
import java.util.HashSet;
import java.util.Set;

import org.junit.jupiter.api.Test;

import nangorblast.view.Command;
import nangorblast.view.PlayerCommand;

class KeyBindingsTest {

    private final KeyBindings bindings = KeyBindings.defaults();

    @Test
    void playerOneControlsMatchReadme() {
        assertEquals(new PlayerCommand(1, Command.MOVE_UP), bindings.lookup(KeyEvent.VK_W).orElseThrow());
        assertEquals(new PlayerCommand(1, Command.MOVE_LEFT), bindings.lookup(KeyEvent.VK_A).orElseThrow());
        assertEquals(new PlayerCommand(1, Command.MOVE_DOWN), bindings.lookup(KeyEvent.VK_S).orElseThrow());
        assertEquals(new PlayerCommand(1, Command.MOVE_RIGHT), bindings.lookup(KeyEvent.VK_D).orElseThrow());
        assertEquals(Command.PLACE_BOMB, bindings.lookup(KeyEvent.VK_SPACE).orElseThrow().command());
        assertEquals(Command.PLACE_BOMB, bindings.lookup(KeyEvent.VK_B).orElseThrow().command());
        assertEquals(Command.SWITCH_BOMB_TYPE, bindings.lookup(KeyEvent.VK_E).orElseThrow().command());
        assertEquals(Command.DETONATE, bindings.lookup(KeyEvent.VK_Q).orElseThrow().command());
        assertEquals(Command.PAUSE, bindings.lookup(KeyEvent.VK_P).orElseThrow().command());
        assertEquals(Command.PAUSE, bindings.lookup(KeyEvent.VK_ESCAPE).orElseThrow().command());
    }

    @Test
    void playerTwoUsesArrowsAndRightSideKeys() {
        assertEquals(new PlayerCommand(2, Command.MOVE_UP), bindings.lookup(KeyEvent.VK_UP).orElseThrow());
        assertEquals(new PlayerCommand(2, Command.MOVE_LEFT), bindings.lookup(KeyEvent.VK_LEFT).orElseThrow());
        assertEquals(new PlayerCommand(2, Command.MOVE_DOWN), bindings.lookup(KeyEvent.VK_DOWN).orElseThrow());
        assertEquals(new PlayerCommand(2, Command.MOVE_RIGHT), bindings.lookup(KeyEvent.VK_RIGHT).orElseThrow());
        assertEquals(new PlayerCommand(2, Command.PLACE_BOMB), bindings.lookup(KeyEvent.VK_ENTER).orElseThrow());
        assertEquals(new PlayerCommand(2, Command.SWITCH_BOMB_TYPE),
                bindings.lookup(KeyEvent.VK_SHIFT, KeyEvent.KEY_LOCATION_RIGHT).orElseThrow());
        assertEquals(new PlayerCommand(2, Command.DETONATE),
                bindings.lookup(KeyEvent.VK_CONTROL, KeyEvent.KEY_LOCATION_RIGHT).orElseThrow());
        // cadangan untuk laptop tanpa Ctrl kanan
        assertEquals(new PlayerCommand(2, Command.DETONATE), bindings.lookup(KeyEvent.VK_PERIOD).orElseThrow());
    }

    @Test
    void leftShiftAndCtrlAreNotPlayerTwoKeys() {
        assertTrue(bindings.lookup(KeyEvent.VK_SHIFT, KeyEvent.KEY_LOCATION_LEFT).isEmpty());
        assertTrue(bindings.lookup(KeyEvent.VK_CONTROL, KeyEvent.KEY_LOCATION_LEFT).isEmpty());
    }

    @Test
    void ordinaryKeysWorkWithLocationLookup() {
        assertEquals(new PlayerCommand(1, Command.MOVE_UP),
                bindings.lookup(KeyEvent.VK_W, KeyEvent.KEY_LOCATION_STANDARD).orElseThrow());
    }

    @Test
    void unknownKeyHasNoCommand() {
        assertTrue(bindings.lookup(KeyEvent.VK_F1).isEmpty());
    }

    @Test
    void playersUseDifferentKeys() {
        Set<Integer> playerOne = new HashSet<>();
        Set<Integer> playerTwo = new HashSet<>();
        for (int code = 0; code < 0xFFFF; code++) {
            int key = code;
            bindings.lookup(code).ifPresent(cmd -> (cmd.playerId() == 1 ? playerOne : playerTwo).add(key));
        }
        assertFalse(playerTwo.isEmpty());
        assertTrue(playerOne.stream().noneMatch(playerTwo::contains));
    }

    @Test
    void onlyMovementIsRepeated() {
        assertTrue(KeyBindings.isMove(Command.MOVE_UP));
        assertFalse(KeyBindings.isMove(Command.PLACE_BOMB));
        assertFalse(KeyBindings.isMove(Command.PAUSE));
    }
}
