package nangorblast.view;

import java.io.IOException;

import org.jline.terminal.Terminal;
import org.jline.terminal.TerminalBuilder;

import nangorblast.util.NangorBlastException;
import nangorblast.view.cli.ConsoleView;
import nangorblast.view.cli.JLineInput;
import nangorblast.view.cli.KeyBindings;

/**
 * Factory pattern: membuat pasangan View + InputSource sesuai {@link UIMode}.
 * Ini satu-satunya tempat yang tahu kelas konkret CLI / GUI.
 */
public final class UIFactory {

    private UIFactory() {
    }

    public static UserInterface create(UIMode mode) throws NangorBlastException {
        return switch (mode) {
            case CLI -> createCli();
            case GUI -> throw new NangorBlastException(
                    "Mode GUI belum tersedia (bonus B01). Jalankan dengan --cli atau set ui.mode=cli.");
        };
    }

    private static UserInterface createCli() throws NangorBlastException {
        try {
            Terminal terminal = TerminalBuilder.builder()
                    .name("Nangor Blast")
                    .system(true)
                    .dumb(true) // fallback tanpa warning jika bukan terminal asli (mis. input di-pipe)
                    .build();
            return new UserInterface(new ConsoleView(terminal), new JLineInput(terminal, KeyBindings.defaults()));
        } catch (IOException e) {
            throw new NangorBlastException("Gagal membuka terminal", e);
        }
    }
}
