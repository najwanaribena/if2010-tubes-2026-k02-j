package nangorblast.view.gui;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.event.KeyEvent;
import java.util.List;

import org.junit.jupiter.api.Test;

/** Pengujian unit untuk BX5 - Easter Egg (Konami Code). */
class SecretCodeTest {

    private static boolean typeAll(SecretCode code, List<Integer> keys) {
        boolean found = false;
        for (int key : keys) {
            found = code.press(key);
        }
        return found;
    }

    @Test
    void fullKonamiCodeUnlocks() {
        SecretCode code = new SecretCode(SecretCode.KONAMI);
        assertTrue(typeAll(code, SecretCode.KONAMI));
    }

    @Test
    void incompleteCodeDoesNothing() {
        SecretCode code = new SecretCode(SecretCode.KONAMI);
        assertFalse(typeAll(code, SecretCode.KONAMI.subList(0, 9)));
    }

    @Test
    void mistakesBeforeTheCodeAreForgiven() {
        SecretCode code = new SecretCode(SecretCode.KONAMI);
        // tombol acak + ATAS ekstra di depan (ATAS ATAS ATAS ...) tetap terdeteksi
        typeAll(code, List.of(KeyEvent.VK_X, KeyEvent.VK_UP, KeyEvent.VK_DOWN, KeyEvent.VK_UP));
        assertTrue(typeAll(code, SecretCode.KONAMI));
    }

    @Test
    void wasdDoesNotCountAsArrows() {
        SecretCode code = new SecretCode(SecretCode.KONAMI);
        assertFalse(typeAll(code, List.of(KeyEvent.VK_W, KeyEvent.VK_W, KeyEvent.VK_S, KeyEvent.VK_S,
                KeyEvent.VK_A, KeyEvent.VK_D, KeyEvent.VK_A, KeyEvent.VK_D, KeyEvent.VK_B, KeyEvent.VK_A)));
    }
}
