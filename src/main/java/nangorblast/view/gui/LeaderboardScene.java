package nangorblast.view.gui;

import java.awt.event.KeyEvent;
import java.util.List;
import java.util.function.Consumer;

import nangorblast.model.leaderboard.LeaderboardEntry;
import nangorblast.model.leaderboard.LeaderboardStore;
import nangorblast.view.audio.Sound;
import nangorblast.view.audio.SoundPlayer;

/**
 * BX4 - Layar Leaderboard yang menampilkan Top 10 skor tertinggi mode 1 player.
 *
 * <p>Dapat dibuka dari menu utama (dengan opsi reset lewat tombol R) maupun otomatis setelah
 * match selesai (menang atau kalah), dengan sorotan kuning pada run yang baru saja selesai.
 */
final class LeaderboardScene implements RetroCanvas.Scene {

    private static final int TABLE_Y = 55;
    private static final int ROW_HEIGHT = 14;
    private static final int UNRANKED_Y = 200;
    private static final int COL_NAME = 42;
    private static final int COL_LEVEL = 120;
    private static final int COL_RESULT = 164;

    private final SoundPlayer audio;
    private final Menu confirm;
    private List<LeaderboardEntry> entries = List.of();
    private LeaderboardEntry currentRun;
    private int highlightRank = -1;
    private boolean postMatch;
    private Consumer<Boolean> onDone = reset -> { };
    private boolean confirming;

    LeaderboardScene(SoundPlayer audio) {
        this.audio = audio;
        this.confirm = new Menu(List.of("TIDAK", "YA, RESET"),
                index -> {
                    if (index == 1) {
                        onDone.accept(true);
                    } else {
                        closeConfirm();
                    }
                },
                this::closeConfirm, text -> { }, audio);
    }

    /** Mode menu utama: {@code onDone} menerima true jika reset, false jika kembali ke menu. */
    KeyHandler prepare(List<LeaderboardEntry> entries, Consumer<Boolean> onDone) {
        this.entries = List.copyOf(entries);
        this.currentRun = null;
        this.highlightRank = -1;
        this.postMatch = false;
        this.onDone = onDone;
        this.confirming = false;
        return this::keyPressed;
    }

    /** Mode pasca-match: menyorot skor run saat ini dengan warna kuning. */
    KeyHandler preparePostMatch(List<LeaderboardEntry> entries, LeaderboardEntry currentRun,
                                int rank, Runnable onDone) {
        this.entries = List.copyOf(entries);
        this.currentRun = currentRun;
        this.highlightRank = rank;
        this.postMatch = true;
        this.onDone = ignored -> onDone.run();
        this.confirming = false;
        return this::keyPressed;
    }

    private void keyPressed(KeyEvent e, boolean repeat) {
        if (confirming) {
            confirm.keyPressed(e, repeat);
            return;
        }
        switch (e.getKeyCode()) {
            case KeyEvent.VK_ESCAPE, KeyEvent.VK_ENTER, KeyEvent.VK_SPACE, KeyEvent.VK_BACK_SPACE -> {
                if (!repeat) {
                    audio.play(Sound.MENU_SELECT);
                    onDone.accept(false);
                }
            }
            case KeyEvent.VK_R -> {
                if (!repeat && !postMatch && !entries.isEmpty()) {
                    audio.play(Sound.MENU_SELECT);
                    confirm.reset();
                    confirming = true;
                }
            }
            default -> {
                // abaikan tombol lain
            }
        }
    }

    private void closeConfirm() {
        confirming = false;
    }

    @Override
    public void draw(Pixels p, long time) {
        p.fill(0, 0, p.width(), p.height(), Palette.BLACK);
        p.textCentered("LEADERBOARD", 8, Palette.YELLOW, 2);

        if (postMatch) {
            if (highlightRank >= 1) {
                p.textCentered("SKOR ANDA: PERINGKAT #" + highlightRank + "!", 26, Palette.YELLOW, 1);
            } else {
                p.textCentered("SKOR ANDA BELUM MASUK TOP " + LeaderboardStore.MAX_ENTRIES, 26, Palette.LIGHT_GRAY, 1);
            }
        } else {
            p.textCentered("TOP " + LeaderboardStore.MAX_ENTRIES + " SKOR 1 PLAYER DI MAP DEFAULT", 26, Palette.GRAY, 1);
        }

        p.text("#", 18, 39, Palette.GRAY);
        p.text("NAMA", COL_NAME, 39, Palette.GRAY);
        p.text("LEVEL", COL_LEVEL, 39, Palette.GRAY);
        p.text("HASIL", COL_RESULT, 39, Palette.GRAY);
        p.textRight("SKOR", 242, 39, Palette.GRAY);
        p.fill(12, 49, 232, 1, Palette.DARK_GRAY);

        if (entries.isEmpty()) {
            p.textCentered("BELUM ADA SKOR TERSIMPAN", 108, Palette.WHITE, 1);
            p.textCentered("MAIN 1 PLAYER DI MAP DEFAULT", 124, Palette.GRAY, 1);
        } else {
            int max = Math.min(LeaderboardStore.MAX_ENTRIES, entries.size());
            for (int i = 0; i < max; i++) {
                boolean highlighted = postMatch && (i + 1) == highlightRank;
                drawRow(p, (i + 1) + ".", entries.get(i), TABLE_Y + i * ROW_HEIGHT, i, highlighted);
            }
        }

        if (postMatch && currentRun != null && highlightRank < 1) {
            p.fill(12, UNRANKED_Y - 6, 232, 1, Palette.DARK_GRAY);
            drawRow(p, "--", currentRun, UNRANKED_Y, -1, true);
        }

        String footer;
        if (postMatch) {
            footer = "ENTER/ESC: MENU UTAMA";
        } else {
            footer = entries.isEmpty() ? "ESC/ENTER: KEMBALI" : "ESC/ENTER: KEMBALI   R: RESET";
        }
        p.textCentered(footer, 224, Palette.GRAY, 1);

        if (confirming) {
            drawConfirm(p);
        }
    }

    private void drawRow(Pixels p, String rankText, LeaderboardEntry entry, int y, int index, boolean highlighted) {
        if (highlighted) {
            p.fill(8, y - 3, 240, 13, Palette.DARK_BROWN);
            p.frame(8, y - 3, 240, 13, Palette.YELLOW);
            p.text(">", 11, y, Palette.YELLOW);
            p.text(rankText, 18, y, Palette.YELLOW);
            p.text(entry.playerName(), COL_NAME, y, Palette.YELLOW);
            p.text(entry.difficulty().getLabel(), COL_LEVEL, y, Palette.YELLOW);
            p.text(entry.win() ? "WIN" : "LOSE", COL_RESULT, y, Palette.YELLOW);
            p.textRight(String.format("%06d", entry.score()), 242, y, Palette.YELLOW);
            return;
        }

        int rankColor;
        if (postMatch) {
            rankColor = Palette.LIGHT_GRAY;
        } else {
            rankColor = switch (index) {
                case 0 -> Palette.YELLOW;
                case 1 -> Palette.WHITE;
                case 2 -> Palette.ORANGE;
                default -> Palette.LIGHT_GRAY;
            };
        }
        p.text(rankText, 18, y, rankColor);
        p.text(entry.playerName(), COL_NAME, y, rankColor);
        p.text(entry.difficulty().getLabel(), COL_LEVEL, y, rankColor);
        p.text(entry.win() ? "WIN" : "LOSE", COL_RESULT, y, entry.win() ? Palette.LIGHT_GREEN : Palette.RED);
        p.textRight(String.format("%06d", entry.score()), 242, y, rankColor);
    }

    private void drawConfirm(Pixels p) {
        p.dither(0, 0, p.width(), p.height(), Palette.BLACK);
        int w = 176;
        int h = 66;
        int x = (p.width() - w) / 2;
        int y = (p.height() - h) / 2;
        p.fill(x, y, w, h, Palette.BLACK);
        p.frame(x, y, w, h, Palette.WHITE);
        p.frame(x + 2, y + 2, w - 4, h - 4, Palette.DARK_GRAY);
        p.textCentered("RESET SEMUA SKOR?", y + 10, Palette.RED, 1);
        confirm.draw(p, y + 30);
    }
}
