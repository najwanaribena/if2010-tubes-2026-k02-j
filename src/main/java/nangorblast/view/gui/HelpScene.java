package nangorblast.view.gui;

import java.util.List;

import nangorblast.view.BoardSnapshot.Effect;
import nangorblast.view.BoardSnapshot.Item;
import nangorblast.view.BoardSnapshot.Terrain;
import nangorblast.view.audio.SoundPlayer;

/** F09.1.2 - Petunjuk permainan: tujuan, kontrol, dan arti tile. */
final class HelpScene implements RetroCanvas.Scene {

    /** Kolom: aksi, tombol Player 1, tombol Player 2 (B04). Kosong berarti tombol bersama. */
    private static final String[][] CONTROLS = {
        {"GERAK", "WASD", "PANAH"},
        {"TENDANG", "JALAN KE BOMB", ""},
        {"PASANG BOMB", "SPACE/B", "ENTER"},
        {"GANTI BOMB", "E", "R-SHIFT"},
        {"REMOTE", "Q", "R-CTRL/."},
        {"PAUSE", "P/ESC", ""},
        {"SUARA", "M", ""},
    };

    private static final int ACTION_X = 16;
    private static final int P1_X = 88;
    private static final int P2_X = 136;

    private interface Icon {
        void draw(Pixels p, int x, int y);
    }

    private record Entry(String label, Icon icon) {
    }

    private static final List<Entry> LEFT = List.of(
            new Entry("MUSUH", Sprites::enemy),
            new Entry("BOSS DRACO", Sprites::draco),
            new Entry("PINTU KELUAR", (p, x, y) -> Sprites.terrain(p, Terrain.EXIT, 0, 0, x, y, true, 0)),
            new Entry("HANCUR: PUMPED", (p, x, y) -> Sprites.terrain(p, Terrain.REINFORCED, 0, 0, x, y, false, 0)),
            new Entry("SERANGAN BOSS", (p, x, y) -> Sprites.effect(p, Effect.WARNING, x, y, 0)));

    private static final List<Entry> RIGHT = List.of(
            new Entry("+1 BOMB", (p, x, y) -> Sprites.item(p, Item.BOMB_UP, x, y, 0)),
            new Entry("+1 JANGKAUAN", (p, x, y) -> Sprites.item(p, Item.FIRE_UP, x, y, 0)),
            new Entry("+ KECEPATAN", (p, x, y) -> Sprites.item(p, Item.SPEED_UP, x, y, 0)),
            new Entry("REMOTE BOMB", (p, x, y) -> Sprites.item(p, Item.REMOTE_DETONATOR, x, y, 0)),
            new Entry("+1 NYAWA", (p, x, y) -> Sprites.item(p, Item.HEART, x, y, 0)));

    /** F02.3 - Setiap jenis bomb punya tampilan berbeda: Normal, Pumped, Remote. */
    private static final List<Entry> BOMB_TYPES = List.of(
            new Entry("NORMAL", (p, x, y) -> Sprites.item(p, Item.BOMB_NORMAL, x, y, 0)),
            new Entry("PUMPED", (p, x, y) -> Sprites.item(p, Item.BOMB_PUMPED, x, y, 0)),
            new Entry("REMOTE", (p, x, y) -> Sprites.item(p, Item.BOMB_REMOTE, x, y, 0)));

    private static final int LINE = 10;
    private static final int ROW = 18;
    private static final int BOMB_ROW = 16;

    private Runnable onBack = () -> { };
    private final Menu menu;

    HelpScene(SoundPlayer audio) {
        menu = new Menu(List.of("KEMBALI"), index -> onBack.run(), () -> onBack.run(), text -> { }, audio);
    }

    KeyHandler prepare(Runnable onBack) {
        this.onBack = onBack;
        menu.reset();
        return menu;
    }

    @Override
    public void draw(Pixels p, long time) {
        p.fill(0, 0, p.width(), p.height(), Palette.BLACK);
        p.textCentered("HOW TO PLAY", 8, Palette.YELLOW, 2);

        p.text("KALAHKAN SEMUA MUSUH DAN DRACO,", 16, 34, Palette.WHITE);
        p.text("LALU MASUK PINTU KELUAR.", 16, 34 + LINE, Palette.WHITE);

        p.text("P1", P1_X, 54, Palette.LIGHT_BLUE);
        p.text("P2", P2_X, 54, Palette.RED);
        int y = 64;
        for (String[] control : CONTROLS) {
            p.text(control[0], ACTION_X, y, Palette.WHITE);
            p.text(control[1], P1_X, y, Palette.YELLOW);
            p.text(control[2], P2_X, y, Palette.YELLOW);
            y += LINE;
        }
        drawBombTypes(p, 193, 63);

        drawColumn(p, LEFT, 16, 134);
        drawColumn(p, RIGHT, 134, 134);

        menu.draw(p, 224);
    }

    private static void drawColumn(Pixels p, List<Entry> entries, int x, int y) {
        for (Entry entry : entries) {
            entry.icon().draw(p, x, y);
            p.text(entry.label(), x + 22, y + 5, Palette.WHITE);
            y += ROW;
        }
    }

    /** Daftar jenis bomb di samping daftar kontrol, lebih rapat dari legenda utama. */
    private static void drawBombTypes(Pixels p, int x, int y) {
        for (Entry entry : BOMB_TYPES) {
            entry.icon().draw(p, x, y);
            p.text(entry.label(), x + 18, y + 6, Palette.WHITE);
            y += BOMB_ROW;
        }
    }
}
