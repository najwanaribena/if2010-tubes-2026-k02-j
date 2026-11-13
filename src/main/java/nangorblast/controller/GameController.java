package nangorblast.controller;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import nangorblast.model.game.GameContext;
import nangorblast.model.game.GameState;
import nangorblast.util.GameConfig;
import nangorblast.view.GameView;
import nangorblast.view.InputSource;
import nangorblast.view.UserInterface;

/**
 * F09 - Game Flow.
 *
 * <p>Mengatur alur menu utama dan siklus permainan. Controller hanya berkomunikasi
 * dengan View lewat interface {@link GameView} / {@link InputSource}, sehingga
 * sama untuk mode CLI maupun GUI.
 */
public class GameController {

    private static final Logger log = LoggerFactory.getLogger(GameController.class);

    private final GameConfig config;
    private final GameView view;
    private final InputSource input;
    private final GameContext context = new GameContext();

    public GameController(GameConfig config, UserInterface ui) {
        this.config = config;
        this.view = ui.view();
        this.input = ui.input();
    }

    /** F09.1 - Loop menu utama sampai pemain memilih Exit. */
    public void run() {
        log.info("Nangor Blast dimulai (mode {})", config.uiMode());
        while (true) {
            context.write(() -> context.setGameState(GameState.MENU));
            switch (view.showMainMenu()) {
                case START_GAME -> startGame();
                case HOW_TO_PLAY -> view.showHowToPlay();
                case EXIT -> {
                    log.info("Keluar dari permainan");
                    return;
                }
            }
        }
    }

    private void startGame() {
        // TODO F00: inisialisasi -> muat & validasi map, buat entitas,
        //      score 0, timer config.timerSeconds(), state PLAYING.
        // TODO F09.3: jalankan game loop:
        //      - input.start(commandQueue::offer)           thread "input"
        //      - ScheduledExecutorService: enemy-loop, bomb-map-loop, render
        //      - cek WIN/LOSE tiap siklus (F09.4), pause (F09.5)
        view.showError("Start Game belum diimplementasikan (F00 & F09.3).");
    }
}
