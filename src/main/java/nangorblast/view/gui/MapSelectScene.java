package nangorblast.view.gui;

import java.awt.event.KeyEvent;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Function;

import nangorblast.model.map.GameMap;
import nangorblast.view.MapChoice;
import nangorblast.view.audio.Sound;
import nangorblast.view.audio.SoundPlayer;

/**
 * B03 - Layar pemilihan map sebelum memulai permainan.
 *
 * <p>Pemain dapat memilih:
 * <ul>
 *   <li><b>Default Map</b> (Green Garden / {@code map_a.txt})</li>
 *   <li><b>Custom Map</b> (memilih dari daftar map buatan pemain di {@code config/maps/custom/})</li>
 *   <li><b>Random Map</b> (map acak valid yang digenerate otomatis)</li>
 * </ul>
 * Dilengkapi pratinjau minimap langsung untuk map default maupun setiap map custom.
 */
final class MapSelectScene implements RetroCanvas.Scene {

    private static final int MAX_VISIBLE_CUSTOM = 7;
    private static final int MAX_MSG_CHARS = 38;
    private static final String[] MODE_LABELS = {"DEFAULT MAP", "CUSTOM MAP", "RANDOM MAP", "KEMBALI"};

    private final SoundPlayer audio;
    private GameMap defaultPreview;
    private List<String> customMaps = List.of();
    private Function<String, GameMap> customLoader = name -> null;
    private final Map<String, GameMap> previewCache = new HashMap<>();
    private Consumer<MapChoice> onChoose = choice -> { };

    private boolean choosingCustom;
    private int modeIndex;
    private int customIndex;
    private int scrollOffset;
    private String message;

    MapSelectScene(SoundPlayer audio) {
        this.audio = audio;
    }

    KeyHandler prepare(GameMap defaultPreview, List<String> customMaps,
                       Function<String, GameMap> customLoader, Consumer<MapChoice> onChoose) {
        this.defaultPreview = defaultPreview;
        this.customMaps = List.copyOf(customMaps);
        this.customLoader = customLoader;
        this.previewCache.clear();
        this.onChoose = onChoose;
        this.choosingCustom = false;
        this.modeIndex = 0;
        this.customIndex = 0;
        this.scrollOffset = 0;
        this.message = null;
        return this::keyPressed;
    }

    private void keyPressed(KeyEvent e, boolean repeat) {
        if (choosingCustom) {
            handleCustomListKey(e, repeat);
        } else {
            handleModeKey(e, repeat);
        }
    }

    private void handleModeKey(KeyEvent e, boolean repeat) {
        int code = e.getKeyCode();
        switch (code) {
            case KeyEvent.VK_UP, KeyEvent.VK_W, KeyEvent.VK_KP_UP -> moveMode(-1);
            case KeyEvent.VK_DOWN, KeyEvent.VK_S, KeyEvent.VK_KP_DOWN -> moveMode(1);
            case KeyEvent.VK_ENTER, KeyEvent.VK_SPACE -> {
                if (!repeat) {
                    confirmMode(modeIndex);
                }
            }
            case KeyEvent.VK_ESCAPE -> {
                if (!repeat) {
                    audio.play(Sound.MENU_SELECT);
                    onChoose.accept(new MapChoice.Back());
                }
            }
            case KeyEvent.VK_1, KeyEvent.VK_NUMPAD1 -> {
                if (!repeat) {
                    confirmMode(0);
                }
            }
            case KeyEvent.VK_2, KeyEvent.VK_NUMPAD2 -> {
                if (!repeat) {
                    confirmMode(1);
                }
            }
            case KeyEvent.VK_3, KeyEvent.VK_NUMPAD3 -> {
                if (!repeat) {
                    confirmMode(2);
                }
            }
            case KeyEvent.VK_4, KeyEvent.VK_NUMPAD4 -> {
                if (!repeat) {
                    confirmMode(3);
                }
            }
            default -> {
                // abaikan tombol lain
            }
        }
    }

    private void moveMode(int delta) {
        modeIndex = Math.floorMod(modeIndex + delta, MODE_LABELS.length);
        message = null;
        audio.play(Sound.MENU_MOVE);
    }

    private void confirmMode(int index) {
        modeIndex = index;
        switch (index) {
            case 0 -> {
                audio.play(Sound.MENU_SELECT);
                onChoose.accept(new MapChoice.Default());
            }
            case 1 -> {
                if (customMaps.isEmpty()) {
                    audio.play(Sound.PLAYER_HURT);
                    message = "BELUM ADA MAP CUSTOM. BUAT DULU DI MAP MAKER!";
                } else {
                    audio.play(Sound.MENU_SELECT);
                    choosingCustom = true;
                    customIndex = 0;
                    scrollOffset = 0;
                    message = null;
                }
            }
            case 2 -> {
                audio.play(Sound.MENU_SELECT);
                onChoose.accept(new MapChoice.Random());
            }
            case 3 -> {
                audio.play(Sound.MENU_SELECT);
                onChoose.accept(new MapChoice.Back());
            }
            default -> {
                // tidak mungkin
            }
        }
    }

    private void handleCustomListKey(KeyEvent e, boolean repeat) {
        switch (e.getKeyCode()) {
            case KeyEvent.VK_UP, KeyEvent.VK_W, KeyEvent.VK_KP_UP -> moveCustom(-1);
            case KeyEvent.VK_DOWN, KeyEvent.VK_S, KeyEvent.VK_KP_DOWN -> moveCustom(1);
            case KeyEvent.VK_ENTER, KeyEvent.VK_SPACE -> {
                if (!repeat && !customMaps.isEmpty()) {
                    audio.play(Sound.MENU_SELECT);
                    onChoose.accept(new MapChoice.Custom(customMaps.get(customIndex)));
                }
            }
            case KeyEvent.VK_ESCAPE, KeyEvent.VK_BACK_SPACE -> {
                if (!repeat) {
                    audio.play(Sound.MENU_SELECT);
                    choosingCustom = false;
                    message = null;
                }
            }
            default -> {
                // abaikan
            }
        }
    }

    private void moveCustom(int delta) {
        if (customMaps.size() <= 1) {
            return;
        }
        customIndex = Math.floorMod(customIndex + delta, customMaps.size());
        if (customIndex < scrollOffset) {
            scrollOffset = customIndex;
        } else if (customIndex >= scrollOffset + MAX_VISIBLE_CUSTOM) {
            scrollOffset = customIndex - MAX_VISIBLE_CUSTOM + 1;
        }
        audio.play(Sound.MENU_MOVE);
    }

    @Override
    public void draw(Pixels p, long time) {
        p.fill(0, 0, p.width(), p.height(), Palette.BLACK);
        if (choosingCustom) {
            drawCustomPicker(p, time);
        } else {
            drawModeSelect(p, time);
        }
    }

    private void drawModeSelect(Pixels p, long time) {
        p.textCentered("PILIH MAP", 10, Palette.YELLOW, 2);
        p.textCentered("TENTUKAN ARENA PERMAINAN", 29, Palette.GRAY, 1);

        int listX = 64;
        int y = 48;
        for (int i = 0; i < MODE_LABELS.length; i++) {
            boolean active = i == modeIndex;
            String label = MODE_LABELS[i];
            if (i == 1) {
                label = "CUSTOM MAP (" + customMaps.size() + ")";
            }
            if (active) {
                p.text(">", listX - 10, y, Palette.YELLOW);
            }
            p.text(label, listX, y, active ? Palette.YELLOW : Palette.WHITE);
            y += Menu.LINE_HEIGHT;
        }

        drawModePreviewCard(p, time);

        if (message != null) {
            int my = 192;
            for (String line : Pixels.wrap(message, MAX_MSG_CHARS)) {
                p.textCentered(line, my, Palette.RED, 1);
                my += BitmapFont.LINE_HEIGHT;
            }
        }

        p.textCentered("ENTER: PILIH   ESC: KEMBALI", 226, Palette.GRAY, 1);
    }

    private void drawModePreviewCard(Pixels p, long time) {
        int cardX = 20;
        int cardY = 114;
        int cardW = 216;
        int cardH = 68;
        p.frame(cardX, cardY, cardW, cardH, Palette.DARK_GRAY);

        int miniX = cardX + 10;
        int miniY = cardY + 9;
        int textX = miniX + 78;

        switch (modeIndex) {
            case 0 -> {
                drawMiniMap(p, defaultPreview, miniX, miniY, 5);
                p.text("GREEN GARDEN", textX, cardY + 14, Palette.YELLOW);
                p.text("MAP STANDAR", textX, cardY + 28, Palette.WHITE);
                p.text("BOSS: DRACO", textX, cardY + 40, Palette.LIGHT_GRAY);
                p.text("14X10 RESMI", textX, cardY + 52, Palette.GRAY);
            }
            case 1 -> {
                GameMap first = customMaps.isEmpty() ? null : loadPreview(customMaps.get(0));
                drawMiniMap(p, first, miniX, miniY, 5);
                p.text("MAP BUATANMU", textX, cardY + 14, Palette.YELLOW);
                p.text("TERSIMPAN: " + customMaps.size(), textX, cardY + 28, Palette.WHITE);
                p.text(customMaps.isEmpty() ? "BUAT DI EDITOR" : "PILIH DI DAFTAR", textX, cardY + 40,
                        Palette.LIGHT_GRAY);
                p.text("TERVALIDASI", textX, cardY + 52, Palette.LIGHT_GREEN);
            }
            case 2 -> {
                drawRandomPlaceholder(p, miniX, miniY, 5, time);
                p.text("MAP ACAK", textX, cardY + 14, Palette.YELLOW);
                p.text("LAYOUT BARU", textX, cardY + 28, Palette.WHITE);
                p.text("TIAP SESI", textX, cardY + 40, Palette.LIGHT_GRAY);
                p.text("DIJAMIN VALID", textX, cardY + 52, Palette.LIGHT_GREEN);
            }
            default -> {
                p.textCentered("KEMBALI KE MENU UTAMA", cardY + 30, Palette.GRAY, 1);
            }
        }
    }

    private void drawCustomPicker(Pixels p, long time) {
        p.textCentered("CUSTOM MAPS", 10, Palette.YELLOW, 2);
        p.textCentered(customMaps.size() + " MAP TERSIMPAN", 29, Palette.GRAY, 1);

        int listX = 18;
        int listY = 48;
        int end = Math.min(customMaps.size(), scrollOffset + MAX_VISIBLE_CUSTOM);
        if (scrollOffset > 0) {
            p.text("...", listX, listY - 10, Palette.GRAY);
        }
        for (int i = scrollOffset; i < end; i++) {
            int rowY = listY + (i - scrollOffset) * 16;
            boolean active = i == customIndex;
            if (active) {
                p.text(">", listX - 10, rowY, Palette.YELLOW);
            }
            String name = customMaps.get(i);
            if (name.length() > 16) {
                name = name.substring(0, 16);
            }
            p.text(name, listX, rowY, active ? Palette.YELLOW : Palette.WHITE);
        }
        if (end < customMaps.size()) {
            p.text("...", listX, listY + MAX_VISIBLE_CUSTOM * 16, Palette.GRAY);
        }

        // Pratinjau minimap di sisi kanan (14*6 = 84px, 10*6 = 60px)
        int previewX = 148;
        int previewY = 52;
        p.frame(previewX - 3, previewY - 3, GameMap.WIDTH * 6 + 6, GameMap.HEIGHT * 6 + 6, Palette.DARK_GRAY);
        String selectedName = customMaps.get(customIndex);
        GameMap preview = loadPreview(selectedName);
        drawMiniMap(p, preview, previewX, previewY, 6);

        p.text("NAMA:", previewX - 2, previewY + 68, Palette.GRAY);
        String display = selectedName.length() > 14 ? selectedName.substring(0, 14) : selectedName;
        p.text(display, previewX - 2, previewY + 79, Palette.WHITE);
        if (preview != null) {
            p.text("D:" + preview.countSymbols(GameMap.DESTRUCTIBLE)
                    + " R:" + preview.countSymbols(GameMap.REINFORCED),
                    previewX - 2, previewY + 92, Palette.LIGHT_GRAY);
            p.text("VALID F00.3", previewX - 2, previewY + 104, Palette.LIGHT_GREEN);
        } else {
            p.text("INVALID!", previewX - 2, previewY + 92, Palette.RED);
        }

        p.textCentered("ENTER: MAIN   ESC: KEMBALI", 226, Palette.GRAY, 1);
    }

    private GameMap loadPreview(String name) {
        return previewCache.computeIfAbsent(name, customLoader);
    }

    /** Menggambar minimap 14x10 dengan ukuran tiap tile {@code cell}x{@code cell} pixel. */
    static void drawMiniMap(Pixels p, GameMap map, int originX, int originY, int cell) {
        int w = GameMap.WIDTH * cell;
        int h = GameMap.HEIGHT * cell;
        p.fill(originX, originY, w, h, Palette.DARK_GRAY);
        if (map == null) {
            p.text("?", originX + w / 2 - 2, originY + h / 2 - 3, Palette.GRAY);
            return;
        }
        for (int y = 0; y < GameMap.HEIGHT; y++) {
            for (int x = 0; x < GameMap.WIDTH; x++) {
                char c = map.getInitialSymbol(x, y);
                p.fill(originX + x * cell, originY + y * cell, cell, cell, colorOf(c));
            }
        }
    }

    private static void drawRandomPlaceholder(Pixels p, int originX, int originY, int cell, long time) {
        int w = GameMap.WIDTH * cell;
        int h = GameMap.HEIGHT * cell;
        p.fill(originX, originY, w, h, Palette.DARK_GREEN);
        p.frame(originX, originY, w, h, Palette.GRAY);
        int phase = (int) (time / 400 % 4);
        int qColor = phase % 2 == 0 ? Palette.YELLOW : Palette.WHITE;
        p.text("?", originX + (w - BitmapFont.width("?", 2)) / 2, originY + (h - BitmapFont.GLYPH_H * 2) / 2,
                qColor, 2);
    }

    private static int colorOf(char symbol) {
        return switch (symbol) {
            case GameMap.INDESTRUCTIBLE -> Palette.LIGHT_GRAY;
            case GameMap.DESTRUCTIBLE -> Palette.BROWN;
            case GameMap.REINFORCED -> Palette.SAND;
            case GameMap.PLAYER -> Palette.LIGHT_BLUE;
            case GameMap.NORMAL_ENEMY -> Palette.LIGHT_PURPLE;
            case GameMap.BOSS -> Palette.RED;
            case GameMap.EXIT -> Palette.CYAN;
            case GameMap.BOMB_UP, GameMap.FIRE_UP, GameMap.SPEED_UP,
                    GameMap.REMOTE_DETONATOR, GameMap.HEART, GameMap.SHIELD, GameMap.PIERCE_BOMB,
                    GameMap.DOUBLE_BOMB, GameMap.DIAGONAL_BLAST -> Palette.YELLOW;
            default -> Palette.DARK_GREEN;
        };
    }
}
