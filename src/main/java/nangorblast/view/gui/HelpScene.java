package nangorblast.view.gui;

import java.util.List;

import nangorblast.view.BoardSnapshot.Effect;
import nangorblast.view.BoardSnapshot.Item;
import nangorblast.view.BoardSnapshot.Terrain;
import nangorblast.view.audio.SoundPlayer;

/** F09.1.2 - Petunjuk permainan dalam tiga halaman: kontrol, isi map, dan Power-Up bonus (BX1). */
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

    private static final int ACTION_X = 36;
    private static final int P1_X = 108;
    private static final int P2_X = 156;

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

    private static final int LINE = 14;
    private static final int ROW = 22;

    /** BX1 - Penjelasan Power-Up tambahan. Ikon, nama, lalu 1-2 baris penjelasan. */
    private record BonusEntry(Item item, String name, String line1, String line2) {
    }

    private static final List<BonusEntry> BONUS = List.of(
            new BonusEntry(Item.SHIELD, "SHIELD",
                    "TAHAN 1X DAMAGE, LALU HILANG.", "BINGKAI CYAN = SHIELD AKTIF."),
            new BonusEntry(Item.PIERCE_BOMB, "PIERCE BOMB",
                    "LV1: API MENEMBUS BLOCK.", "LV2: API SAMPAI UJUNG MAP."),
            new BonusEntry(Item.DOUBLE_BOMB, "DOUBLE BOMB",
                    "PASANG 2 BOMB: DI KAKI DAN", "DI DEPAN, PAKAI 2 SLOT."),
            new BonusEntry(Item.DIAGONAL_BLAST, "DIAGONAL BLAST",
                    "LEDAKAN MENYEBAR 8 ARAH.", ""));

    private static final int BONUS_ROW = 34;

    /** Halaman: 0 kontrol, 1 isi map, 2 Power-Up bonus (BX1). */
    private static final int PAGE_COUNT = 3;

    private Runnable onBack = () -> { };
    private final List<Menu> menus;
    private int page;

    /** Meneruskan tombol ke menu halaman yang sedang tampil. */
    private final KeyHandler pageHandler = (e, repeat) -> currentMenu().keyPressed(e, repeat);

    HelpScene(SoundPlayer audio) {
        // Enter lanjut ke halaman berikutnya; Esc mundur satu halaman (dari halaman 1 ke menu utama).
        menus = List.of(
                new Menu(List.of("LANJUT"), index -> showPage(1), () -> onBack.run(), text -> { }, audio),
                new Menu(List.of("LANJUT"), index -> showPage(2), () -> showPage(0), text -> { }, audio),
                new Menu(List.of("SELESAI"), index -> onBack.run(), () -> showPage(1), text -> { }, audio));
    }

    KeyHandler prepare(Runnable onBack) {
        this.onBack = onBack;
        showPage(0);
        return pageHandler;
    }

    private Menu currentMenu() {
        return menus.get(page);
    }

    private void showPage(int index) {
        page = index;
        menus.get(page).reset();
    }

    @Override
    public void draw(Pixels p, long time) {
        p.fill(0, 0, p.width(), p.height(), Palette.BLACK);
        switch (page) {
            case 0 -> drawControlsPage(p);
            case 1 -> drawMapPage(p);
            default -> drawBonusPage(p);
        }
        menus.get(page).draw(p, 210);
        p.textCentered((page + 1) + "/" + PAGE_COUNT + "   ESC KEMBALI", 226, Palette.GRAY, 1);
    }

    /** Halaman 1: tujuan permainan dan tombol Player 1 dan Player 2. */
    private void drawControlsPage(Pixels p) {
        p.textCentered("HOW TO PLAY", 8, Palette.YELLOW, 2);
        p.textCentered("KALAHKAN SEMUA MUSUH DAN DRACO,", 36, Palette.WHITE, 1);
        p.textCentered("LALU MASUK PINTU KELUAR.", 36 + 11, Palette.WHITE, 1);

        p.text("P1", P1_X, 72, Palette.LIGHT_BLUE);
        p.text("P2", P2_X, 72, Palette.RED);
        int y = 86;
        for (String[] control : CONTROLS) {
            p.text(control[0], ACTION_X, y, Palette.WHITE);
            p.text(control[1], P1_X, y, Palette.YELLOW);
            p.text(control[2], P2_X, y, Palette.YELLOW);
            y += LINE;
        }
    }

    /** Halaman 2: jenis bomb, isi map, dan Power-Up dasar. */
    private void drawMapPage(Pixels p) {
        p.textCentered("ISI MAP", 8, Palette.YELLOW, 2);

        p.text("JENIS BOMB", 16, 34, Palette.GRAY);
        int x = 16;
        for (Entry entry : BOMB_TYPES) {
            entry.icon().draw(p, x, 46);
            p.text(entry.label(), x + 20, 52, Palette.WHITE);
            x += 82;
        }

        p.text("DI MAP", 16, 78, Palette.GRAY);
        p.text("POWER-UP", 134, 78, Palette.GRAY);
        drawColumn(p, LEFT, 16, 90);
        drawColumn(p, RIGHT, 134, 90);
    }

    /** Halaman 3 (BX1): Power-Up tambahan. */
    private void drawBonusPage(Pixels p) {
        p.textCentered("POWER-UP BONUS", 8, Palette.YELLOW, 2);
        int y = 40;
        for (BonusEntry entry : BONUS) {
            Sprites.item(p, entry.item(), 16, y, 0);
            p.text(entry.name(), 40, y, Palette.YELLOW);
            p.text(entry.line1(), 40, y + 10, Palette.WHITE);
            p.text(entry.line2(), 40, y + 20, Palette.WHITE);
            y += BONUS_ROW;
        }
    }

    private static void drawColumn(Pixels p, List<Entry> entries, int x, int y) {
        for (Entry entry : entries) {
            entry.icon().draw(p, x, y);
            p.text(entry.label(), x + 22, y + 5, Palette.WHITE);
            y += ROW;
        }
    }
}
