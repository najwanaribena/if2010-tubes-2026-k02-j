package nangorblast.view.gui;

import java.awt.event.KeyEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import nangorblast.model.bomb.BombType;
import nangorblast.model.map.GameMap;
import nangorblast.model.player.Player;
import nangorblast.view.BoardSnapshot;
import nangorblast.view.BoardSnapshot.Actor;
import nangorblast.view.BoardSnapshot.BossStatus;
import nangorblast.view.BoardSnapshot.Item;
import nangorblast.view.BoardSnapshot.PlayerStatus;
import nangorblast.view.PauseOption;
import nangorblast.view.audio.SoundPlayer;

/**
 * F09.3 Print Map - board dan status (waktu, skor, nyawa, jenis bomb), ditambah kotak
 * pause (F09.5) atau hasil akhir (F09.4) di atasnya.
 */
final class GameScene implements RetroCanvas.Scene {

    private static final int BOARD_X = 16;
    private static final int BOARD_Y = 50;
    private static final int LEFT = BOARD_X;
    private static final int RIGHT = BOARD_X + GameMap.WIDTH * Sprites.TILE;

    private final SoundPlayer audio;
    private BoardSnapshot snapshot;
    private RetroCanvas.Scene overlay;

    GameScene(SoundPlayer audio) {
        this.audio = audio;
    }

    void update(BoardSnapshot snapshot) {
        this.snapshot = snapshot;
    }

    void hideOverlay() {
        overlay = null;
    }

    /** F09.5 - P atau Esc juga melanjutkan permainan. */
    KeyHandler showPause(Consumer<PauseOption> onChoose) {
        Menu menu = new Menu(List.of("RESUME", "RESTART", "MAIN MENU"),
                index -> onChoose.accept(PauseOption.values()[index]),
                () -> onChoose.accept(PauseOption.RESUME), text -> { }, audio);
        overlay = (p, time) -> {
            Box box = box(p, 128, 82);
            p.textCentered("PAUSED", box.y + 12, Palette.WHITE, 2);
            menu.draw(p, box.y + 40);
        };
        return (e, repeat) -> {
            if (e.getKeyCode() == KeyEvent.VK_P && !repeat) {
                menu.choose(0);
            } else {
                menu.keyPressed(e, repeat);
            }
        };
    }

    /** F09.4 / F08.6 - hasil WIN atau LOSE beserta skor akhir. */
    KeyHandler showGameOver(boolean win, int finalScore, Runnable onDone) {
        Menu menu = new Menu(List.of("MAIN MENU"), index -> onDone.run(), onDone, text -> { }, audio);
        overlay = (p, time) -> {
            Box box = box(p, 152, 76);
            p.textCentered(win ? "YOU WIN" : "GAME OVER", box.y + 12, win ? Palette.YELLOW : Palette.RED, 2);
            p.textCentered(String.format("SCORE %06d", finalScore), box.y + 38, Palette.WHITE, 1);
            menu.draw(p, box.y + 60);
        };
        return menu;
    }

    @Override
    public void draw(Pixels p, long time) {
        p.fill(0, 0, p.width(), p.height(), Palette.BLACK);
        BoardSnapshot s = snapshot;
        if (s == null) {
            p.textCentered("LOADING", 116, Palette.GRAY, 1);
            return;
        }
        drawStatus(p, s);
        drawBoard(p, s, time);
        drawActivePowerUps(p, s);
        if (overlay != null) {
            overlay.draw(p, time);
        }
    }

    private void drawStatus(Pixels p, BoardSnapshot s) {
        int t = Math.max(0, s.timerSeconds());
        String time = String.format("TIME %d:%02d", t / 60, t % 60);
        p.text(time, LEFT, 18, t <= 30 ? Palette.RED : Palette.WHITE);
        p.textCentered(String.format("SCORE %06d", s.score()), 18, Palette.WHITE, 1);

        String boss = s.bosses().stream()
                .map(b -> b.name().toUpperCase() + " " + (b.active() ? b.health() : "-"))
                .findFirst().orElse("");
        p.textCentered("ENEMY " + s.normalEnemiesLeft(), 32, Palette.WHITE, 1);

        List<PlayerStatus> players = s.players();
        if (players.size() > 1) {
            // B04: baris atas TIME | SCORE | BOSS, baris bawah P1 | ENEMY | P2
            p.textRight(boss, RIGHT, 18, Palette.WHITE);
            for (PlayerStatus player : players) {
                drawCoopPlayer(p, player);
            }
            return;
        }

        PlayerStatus player = players.get(0);
        p.textRight("LIVES " + player.lives(), RIGHT, 18, Palette.WHITE);
        String bombs = "BOMB " + player.selectedBomb();
        p.text(bombs, LEFT, 32, Palette.YELLOW);
        // F02.3 poin 3 & 10 - selain teks, tampilkan juga gambar bomb yang sedang dipilih
        // supaya pemain langsung tahu bentuk bomb yang akan muncul di map.
        Sprites.typedBomb(p, itemOf(player.selectedBomb()),
                LEFT + BitmapFont.width(bombs, 1) + 3, 28, 0);
        p.textRight(boss, RIGHT, 32, Palette.WHITE);
    }

    /**
     * B04 - Status satu pemain di mode co-op: P1 rata kiri, P2 rata kanan. Isinya label pemain
     * (biru/merah, sama dengan How to Play), sisa nyawa, dan gambar bomb yang sedang dipilih
     * (warna dan bentuk gambar menandai jenisnya). Pemain yang sudah kehabisan nyawa ditampilkan abu-abu.
     */
    private static void drawCoopPlayer(Pixels p, PlayerStatus player) {
        boolean out = player.lives() <= 0;
        String label = "P" + player.id();
        String lives = " LIVES " + player.lives();
        int labelColor = out ? Palette.GRAY : (player.id() == 1 ? Palette.LIGHT_BLUE : Palette.RED);
        int textColor = out ? Palette.GRAY : Palette.WHITE;
        int width = BitmapFont.width(label + lives, 1);
        boolean left = player.id() == 1;
        int x = left ? LEFT : RIGHT - width;
        p.text(label, x, 32, labelColor);
        // +1 karena width() tidak menghitung jarak setelah huruf terakhir
        p.text(lives, x + BitmapFont.width(label, 1) + 1, 32, textColor);
        if (!out) {
            int iconX = left ? x + width + 3 : x - Sprites.TILE - 3;
            Sprites.typedBomb(p, itemOf(player.selectedBomb()), iconX, 28, 0);
        }
    }

    private void drawBoard(Pixels p, BoardSnapshot s, long time) {
        for (int y = 0; y < GameMap.HEIGHT; y++) {
            for (int x = 0; x < GameMap.WIDTH; x++) {
                int px = BOARD_X + x * Sprites.TILE;
                int py = BOARD_Y + y * Sprites.TILE;
                Sprites.terrain(p, s.terrainAt(x, y), x, y, px, py, s.exitOpen(), time);
                Sprites.item(p, s.itemAt(x, y), px, py, time);
                Sprites.effect(p, s.effectAt(x, y), px, py, time);
            }
        }
        for (int y = 0; y < GameMap.HEIGHT; y++) {
            for (int x = 0; x < GameMap.WIDTH; x++) {
                drawActor(p, s, x, y, time);
            }
        }
        for (BossStatus boss : s.bosses()) {
            if (boss.active() && boss.position() != null) {
                Sprites.healthBar(p, BOARD_X + boss.position().x() * Sprites.TILE,
                        BOARD_Y + boss.position().y() * Sprites.TILE, boss.health(), boss.maxHealth());
            }
        }
    }

    /** Satu ikon Power-Up aktif di HUD; {@code level} 0 berarti tanpa angka. */
    private record ActivePowerUp(Item item, int level) {
    }

    private static final int POWER_UP_Y = BOARD_Y + GameMap.HEIGHT * Sprites.TILE + 6;
    private static final int POWER_UP_ICON = 10;
    private static final int POWER_UP_GAP = 3;

    /**
     * F06 &amp; BX1 - Power-Up yang sedang aktif, di bawah papan. Satu pemain rata kiri; di mode
     * co-op P1 rata kiri dan P2 rata kanan, sama seperti baris HUD di atas.
     */
    private static void drawActivePowerUps(Pixels p, BoardSnapshot s) {
        List<PlayerStatus> players = s.players();
        for (PlayerStatus player : players) {
            List<ActivePowerUp> active = activePowerUps(player);
            int width = 0;
            for (ActivePowerUp powerUp : active) {
                width += entryWidth(powerUp) + POWER_UP_GAP;
            }
            int x = player.id() == 2 ? RIGHT - Math.max(0, width - POWER_UP_GAP) : LEFT;
            for (ActivePowerUp powerUp : active) {
                Sprites.hudItem(p, powerUp.item(), x, POWER_UP_Y);
                if (powerUp.level() > 0) {
                    p.text(String.valueOf(powerUp.level()), x + POWER_UP_ICON + 1, POWER_UP_Y + 2, Palette.WHITE);
                }
                x += entryWidth(powerUp) + POWER_UP_GAP;
            }
        }
    }

    private static int entryWidth(ActivePowerUp powerUp) {
        return POWER_UP_ICON + (powerUp.level() > 0 ? 1 + BitmapFont.width(String.valueOf(powerUp.level()), 1) : 0);
    }

    private static List<ActivePowerUp> activePowerUps(PlayerStatus player) {
        List<ActivePowerUp> active = new ArrayList<>();
        int bombUps = player.bombCapacity() - Player.INITIAL_BOMB_CAPACITY;
        int fireUps = player.blastRange() - Player.INITIAL_BLAST_RANGE;
        if (bombUps > 0) {
            active.add(new ActivePowerUp(Item.BOMB_UP, bombUps));
        }
        if (fireUps > 0) {
            active.add(new ActivePowerUp(Item.FIRE_UP, fireUps));
        }
        if (player.speedLevel() > 0) {
            active.add(new ActivePowerUp(Item.SPEED_UP, player.speedLevel()));
        }
        if (player.remoteUnlocked()) {
            active.add(new ActivePowerUp(Item.REMOTE_DETONATOR, 0));
        }
        if (player.shielded()) {
            active.add(new ActivePowerUp(Item.SHIELD, 0));
        }
        if (player.pierceLevel() > 0) {
            active.add(new ActivePowerUp(Item.PIERCE_BOMB, player.pierceLevel()));
        }
        if (player.doubleBomb()) {
            active.add(new ActivePowerUp(Item.DOUBLE_BOMB, 0));
        }
        if (player.diagonalBlast()) {
            active.add(new ActivePowerUp(Item.DIAGONAL_BLAST, 0));
        }
        return active;
    }

    private void drawActor(Pixels p, BoardSnapshot s, int x, int y, long time) {
        Actor actor = s.actorAt(x, y);
        if (actor == Actor.NONE) {
            return;
        }
        PlayerStatus player = null;
        if (actor == Actor.PLAYER_1 || actor == Actor.PLAYER_2) {
            int id = actor == Actor.PLAYER_2 ? 2 : 1;
            player = s.players().stream().filter(pl -> pl.id() == id).findFirst().orElse(null);
        }
        Sprites.actor(p, actor, BOARD_X + x * Sprites.TILE, BOARD_Y + y * Sprites.TILE,
                player == null ? null : player.facing(), player != null && player.invulnerable(),
                player == null ? null : player.character(), time);
        // BX1 Shield: bingkai cyan di sekeliling player yang sedang memegang Shield.
        if (player != null && player.shielded()) {
            p.frame(BOARD_X + x * Sprites.TILE, BOARD_Y + y * Sprites.TILE,
                    Sprites.TILE, Sprites.TILE, Palette.CYAN);
        }
    }

    private static Item itemOf(BombType type) {
        return switch (type) {
            case NORMAL -> Item.BOMB_NORMAL;
            case PUMPED -> Item.BOMB_PUMPED;
            case REMOTE -> Item.BOMB_REMOTE;
        };
    }

    private record Box(int x, int y) {
    }

    /** Meredupkan layar lalu menggambar kotak dialog di tengah. */
    private static Box box(Pixels p, int w, int h) {
        p.dither(0, 0, p.width(), p.height(), Palette.BLACK);
        int x = (p.width() - w) / 2;
        int y = (p.height() - h) / 2;
        p.fill(x, y, w, h, Palette.BLACK);
        p.frame(x, y, w, h, Palette.WHITE);
        p.frame(x + 2, y + 2, w - 4, h - 4, Palette.DARK_GRAY);
        return new Box(x, y);
    }
}
