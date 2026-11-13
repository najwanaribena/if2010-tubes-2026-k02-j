package nangorblast.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.nio.file.Path;
import java.util.Properties;

import org.junit.jupiter.api.Test;

import nangorblast.view.UIMode;

class GameConfigTest {

    private static Properties props(String... kv) {
        Properties p = new Properties();
        for (int i = 0; i < kv.length; i += 2) {
            p.setProperty(kv[i], kv[i + 1]);
        }
        return p;
    }

    @Test
    void defaultsWhenKeysMissing() throws ConfigException {
        GameConfig c = GameConfig.fromProperties(props(), Path.of("config"));
        assertEquals(UIMode.CLI, c.uiMode());
        assertEquals(300, c.timerSeconds());
        assertEquals(10, c.ticksPerSecond());
        assertEquals(Path.of("config", "maps", "map_a.txt"), c.mapPath());
    }

    @Test
    void parsesGuiModeCaseInsensitive() throws ConfigException {
        assertEquals(UIMode.GUI, GameConfig.fromProperties(props("ui.mode", " GuI "), Path.of(".")).uiMode());
    }

    @Test
    void rejectsInvalidValues() {
        assertThrows(ConfigException.class, () -> GameConfig.fromProperties(props("ui.mode", "web"), Path.of(".")));
        assertThrows(ConfigException.class, () -> GameConfig.fromProperties(props("tick.ms", "abc"), Path.of(".")));
        assertThrows(ConfigException.class, () -> GameConfig.fromProperties(props("timer.seconds", "-5"), Path.of(".")));
        assertThrows(ConfigException.class, () -> GameConfig.fromProperties(props("player.count", "3"), Path.of(".")));
    }

    @Test
    void loadFailsForMissingFile() {
        assertThrows(ConfigException.class, () -> GameConfig.load(Path.of("tidak-ada.properties")));
    }
}
