package nangorblast;

import java.nio.file.Path;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import nangorblast.controller.GameController;
import nangorblast.util.GameConfig;
import nangorblast.util.NangorBlastException;
import nangorblast.view.UIFactory;
import nangorblast.view.UIMode;
import nangorblast.view.UserInterface;

/**
 * Entry point Nangor Blast.
 *
 * <pre>
 *   java -jar target/nangor-blast.jar [--cli | --gui] [--config path/ke/game.properties]
 * </pre>
 */
public final class Main {

    private static final Logger log = LoggerFactory.getLogger(Main.class);

    private Main() {
    }

    public static void main(String[] args) {
        try {
            GameConfig config = loadConfig(args);
            try (UserInterface ui = UIFactory.create(config.uiMode())) {
                new GameController(config, ui).run();
            }
        } catch (NangorBlastException e) {
            log.error("Program berhenti karena error", e);
            System.err.println("Error: " + e.getMessage());
            System.exit(1);
        }
    }

    private static GameConfig loadConfig(String[] args) throws NangorBlastException {
        Path configPath = GameConfig.DEFAULT_PATH;
        UIMode modeOverride = null;

        for (int i = 0; i < args.length; i++) {
            switch (args[i]) {
                case "--cli" -> modeOverride = UIMode.CLI;
                case "--gui" -> modeOverride = UIMode.GUI;
                case "--config" -> {
                    if (i + 1 >= args.length) {
                        throw new NangorBlastException("--config membutuhkan path file");
                    }
                    configPath = Path.of(args[++i]);
                }
                case "--help", "-h" -> {
                    System.out.println("Penggunaan: java -jar nangor-blast.jar [--cli | --gui] [--config <path>]");
                    System.exit(0);
                }
                default -> throw new NangorBlastException("Argumen tidak dikenal: " + args[i]);
            }
        }

        GameConfig config = GameConfig.load(configPath);
        return modeOverride == null ? config : config.withUiMode(modeOverride);
    }
}
