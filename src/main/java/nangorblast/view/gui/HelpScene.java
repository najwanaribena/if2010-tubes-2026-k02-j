package nangorblast.view.gui;

import java.util.List;

import nangorblast.view.BoardSnapshot.Effect;
import nangorblast.view.BoardSnapshot.Item;
import nangorblast.view.BoardSnapshot.Terrain;

/** F09.1.2 - Petunjuk permainan: tujuan, kontrol, dan arti tile. */
final class HelpScene implements RetroCanvas.Scene {

    private static final String[][] CONTROLS = {
        {"WASD", "GERAK"},
        {"SPACE/B", "PASANG BOMB"},
        {"E", "GANTI JENIS BOMB"},
        {"Q", "LEDAKKAN REMOTE BOMB"},
        {"P/ESC", "PAUSE"},
    };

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

    private static final int LINE = 10;
    private static final int ROW = 18;

    private Runnable onBack = () -> { };
    private final Menu menu = new Menu(List.of("KEMBALI"), index -> onBack.run(), () -> onBack.run(), text -> { });

    KeyHandler prepare(Runnable onBack) {
        this.onBack = onBack;
        menu.reset();
        return menu;
    }

    @Override
    public void draw(Pixels p, long time) {
        p.fill(0, 0, p.width(), p.height(), Palette.BLACK);
        p.textCentered("HOW TO PLAY", 8, Palette.YELLOW, 2);

        p.text("KALAHKAN SEMUA MUSUH DAN DRACO,", 16, 30, Palette.WHITE);
        p.text("LALU MASUK PINTU KELUAR.", 16, 30 + LINE, Palette.WHITE);

        int y = 56;
        for (String[] control : CONTROLS) {
            p.text(control[0], 16, y, Palette.YELLOW);
            p.text(control[1], 72, y, Palette.WHITE);
            y += LINE;
        }

        drawColumn(p, LEFT, 16, 112);
        drawColumn(p, RIGHT, 134, 112);

        menu.draw(p, 208);
    }

    private static void drawColumn(Pixels p, List<Entry> entries, int x, int y) {
        for (Entry entry : entries) {
            entry.icon().draw(p, x, y);
            p.text(entry.label(), x + 22, y + 5, Palette.WHITE);
            y += ROW;
        }
    }
}
