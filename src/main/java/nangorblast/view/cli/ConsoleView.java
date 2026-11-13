package nangorblast.view.cli;

import java.io.IOException;
import java.io.PrintWriter;

import org.jline.reader.EndOfFileException;
import org.jline.reader.LineReader;
import org.jline.reader.LineReaderBuilder;
import org.jline.reader.UserInterruptException;
import org.jline.terminal.Terminal;
import org.jline.utils.InfoCmp;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import nangorblast.model.game.GameContext;
import nangorblast.model.game.GameState;
import nangorblast.view.GameView;
import nangorblast.view.MenuOption;
import nangorblast.view.PauseOption;

/** Implementasi {@link GameView} untuk terminal (CLI). */
public class ConsoleView implements GameView {

    private static final Logger log = LoggerFactory.getLogger(ConsoleView.class);

    private static final String BANNER = """
             _   _                              ____  _           _
            | \\ | | __ _ _ __   __ _  ___  _ __| __ )| | __ _ ___| |_
            |  \\| |/ _` | '_ \\ / _` |/ _ \\| '__|  _ \\| |/ _` / __| __|
            | |\\  | (_| | | | | (_| | (_) | |  | |_) | | (_| \\__ \\ |_
            |_| \\_|\\__,_|_| |_|\\__, |\\___/|_|  |____/|_|\\__,_|___/\\__|
                               |___/
            """;

    private static final String HOW_TO_PLAY = """
            ===================== HOW TO PLAY =====================
            Tujuan:
              Kalahkan seluruh Normal Enemy dan Boss Draco, lalu capai
              pintu keluar (X) sebelum waktu habis.

            Kontrol:
              W / A / S / D   bergerak (atas / kiri / bawah / kanan)
              SPACE / B       pasang bomb
              E               ganti jenis bomb (Normal / Pumped, dan Remote
                              setelah mendapat Power-Up Remote Detonator)
              Q               ledakkan semua Remote Bomb
              P               pause

            Tips:
              Reinforced Block (R) hanya bisa dihancurkan Pumped Bomb.
              Hati-hati, ledakan bomb sendiri juga melukai Deeper!
            =======================================================
            """;

    private final Terminal terminal;
    private final PrintWriter out;
    private final LineReader reader;
    private final MapRenderer renderer = new MapRenderer();

    /** Error yang terjadi di luar menu (mis. map tidak valid); ditampilkan di bawah menu berikutnya. */
    private String pendingError;

    public ConsoleView(Terminal terminal) {
        this.terminal = terminal;
        this.out = terminal.writer();
        this.reader = LineReaderBuilder.builder().terminal(terminal).build();
    }

    @Override
    public MenuOption showMainMenu() {
        clearScreen();
        out.println(BANNER);
        out.println("  1. Start Game");
        out.println("  2. How to Play");
        out.println("  3. Exit");
        out.println();
        if (pendingError != null) {
            printError(pendingError);
            pendingError = null;
        }
        while (true) {
            String line = readLine("Pilih menu [1-3]: ");
            if (line == null) {
                return MenuOption.EXIT;
            }
            switch (line.trim()) {
                case "1": return MenuOption.START_GAME;
                case "2": return MenuOption.HOW_TO_PLAY;
                case "3": return MenuOption.EXIT;
                default: printError("Pilihan tidak valid: '" + line.trim() + "'. Masukkan angka 1-3.");
            }
        }
    }

    @Override
    public void showHowToPlay() {
        clearScreen();
        out.println(HOW_TO_PLAY);
        readLine("Tekan Enter untuk kembali ke menu...");
    }

    @Override
    public void enterGameScreen() {
        clearScreen();
        terminal.puts(InfoCmp.Capability.cursor_invisible);
        terminal.flush();
    }

    /**
     * Frame disusun di dalam read lock, lalu dicetak setelah lock dilepas (I/O tidak boleh
     * memegang lock). Layar tidak di-clear setiap frame; kursor dikembalikan ke kiri atas dan
     * setiap baris ditimpa, supaya tampilan tidak berkedip.
     */
    @Override
    public void render(GameContext context) {
        String frame = context.read(() -> renderer.renderFrame(context));
        terminal.puts(InfoCmp.Capability.cursor_home);
        for (String line : frame.split("\n", -1)) {
            out.print(line);
            terminal.puts(InfoCmp.Capability.clr_eol);
            out.print("\r\n");
        }
        terminal.puts(InfoCmp.Capability.clr_eos);
        out.flush();
    }

    @Override
    public void exitGameScreen() {
        showCursor();
    }

    @Override
    public PauseOption showPauseMenu() {
        out.println();
        out.println("===== PAUSED =====");
        out.println("  1. Resume");
        out.println("  2. Restart");
        out.println("  3. Kembali ke Menu Utama");
        while (true) {
            String line = readLine("Pilih [1-3]: ");
            if (line == null) {
                return PauseOption.MAIN_MENU;
            }
            switch (line.trim()) {
                case "1": return PauseOption.RESUME;
                case "2": return PauseOption.RESTART;
                case "3": return PauseOption.MAIN_MENU;
                default: printError("Pilihan tidak valid. Masukkan angka 1-3.");
            }
        }
    }

    @Override
    public void showGameOver(GameState result, int finalScore) {
        out.println();
        out.println(result == GameState.WIN ? "*** YOU WIN! ***" : "*** GAME OVER ***");
        out.println("Score akhir: " + finalScore);
        readLine("Tekan Enter untuk kembali ke menu...");
    }

    @Override
    public void showMessage(String message) {
        out.println(message);
        out.flush();
    }

    @Override
    public void showError(String message) {
        log.warn(message);
        pendingError = message;
        printError(message);
    }

    private void printError(String message) {
        out.println("[!] " + message);
        out.flush();
    }

    @Override
    public void close() {
        showCursor();
        try {
            terminal.close();
        } catch (IOException e) {
            log.warn("Gagal menutup terminal", e);
        }
    }

    /** Membaca satu baris; mengembalikan null jika pemain menekan Ctrl+C / Ctrl+D. */
    private String readLine(String prompt) {
        try {
            return reader.readLine(prompt);
        } catch (UserInterruptException | EndOfFileException e) {
            return null;
        }
    }

    /**
     * Mengembalikan kursor ke tampilan normal. Memakai cursor_normal (cnorm), bukan
     * cursor_visible (cvvis): di tmux/screen cvvis tidak memunculkan kembali kursor yang
     * disembunyikan dengan cursor_invisible.
     */
    private void showCursor() {
        terminal.puts(InfoCmp.Capability.cursor_normal);
        terminal.flush();
    }

    private void clearScreen() {
        terminal.puts(InfoCmp.Capability.clear_screen);
        terminal.flush();
    }
}
