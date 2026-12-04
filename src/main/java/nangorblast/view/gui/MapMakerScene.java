package nangorblast.view.gui;

import java.awt.event.KeyEvent;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import nangorblast.model.entity.Direction;
import nangorblast.model.map.CustomMapStore;
import nangorblast.model.map.GameMap;
import nangorblast.model.map.InvalidMapException;
import nangorblast.model.map.MapDraft;
import nangorblast.model.map.MapValidator;
import nangorblast.model.player.PlayerCharacter;
import nangorblast.view.BoardSnapshot.Actor;
import nangorblast.view.BoardSnapshot.Item;
import nangorblast.view.BoardSnapshot.Terrain;
import nangorblast.view.MapMakerActions;
import nangorblast.view.audio.Sound;
import nangorblast.view.audio.SoundPlayer;

/**
 * B03 - Editor interaktif Map Maker (14 x 10 Green Garden).
 *
 * <p>Dikendalikan penuh lewat keyboard. Pemain dapat membuat map baru dari kosong, memodifikasi
 * map default atau map custom tersimpan, menghasilkan map acak untuk diedit, memvalidasi sesuai
 * F00.3, serta menyimpan dan menghapus map.
 */
final class MapMakerScene implements RetroCanvas.Scene {

    private static final Logger log = LoggerFactory.getLogger(MapMakerScene.class);

    private static final int PALETTE_X = 11;
    private static final int PALETTE_Y = 12;
    private static final int PALETTE_SLOT = 18;
    /** Jumlah slot yang muat dalam satu baris; sisanya digeser mengikuti tool yang dipilih. */
    private static final int PALETTE_VISIBLE = 13;
    private static final int BOARD_X = 16;
    private static final int BOARD_Y = 40;
    private static final int MAX_STATUS_CHARS = 36;
    private static final int MAX_LOAD_VISIBLE = 7;

    private record Brush(char symbol, String label) {
    }

    private static final List<Brush> BRUSHES = List.of(
            new Brush(GameMap.FLOOR, "LANTAI"),
            new Brush(GameMap.INDESTRUCTIBLE, "DINDING"),
            new Brush(GameMap.DESTRUCTIBLE, "DESTRUCTIBLE"),
            new Brush(GameMap.REINFORCED, "REINFORCED"),
            new Brush(GameMap.PLAYER, "PLAYER"),
            new Brush(GameMap.NORMAL_ENEMY, "ENEMY"),
            new Brush(GameMap.BOSS, "BOSS DRACO"),
            new Brush(GameMap.EXIT, "EXIT"),
            new Brush(GameMap.BOMB_UP, "BOMB UP"),
            new Brush(GameMap.FIRE_UP, "FIRE UP"),
            new Brush(GameMap.SPEED_UP, "SPEED UP"),
            new Brush(GameMap.REMOTE_DETONATOR, "REMOTE DETONATOR"),
            new Brush(GameMap.HEART, "HEART"),
            new Brush(GameMap.SHIELD, "SHIELD"),
            new Brush(GameMap.PIERCE_BOMB, "PIERCE BOMB"),
            new Brush(GameMap.DOUBLE_BOMB, "DOUBLE BOMB"),
            new Brush(GameMap.DIAGONAL_BLAST, "DIAGONAL BLAST")
    );

    private enum Mode { EDIT, SAVE_DIALOG, LOAD_DIALOG }

    private final SoundPlayer audio;
    private MapMakerActions actions;
    private Runnable onExit = () -> { };

    private MapDraft draft = MapDraft.blank();
    private String currentName = "";
    private int cursorX = 1;
    private int cursorY = 1;
    private int brushIndex = 2; // mulai di Destructible Block ('D')

    private Mode mode = Mode.EDIT;
    private final StringBuilder nameInput = new StringBuilder();
    private List<String> loadEntries = List.of();
    private int loadIndex;
    private int loadScroll;

    private String statusMessage;
    private boolean statusError;
    private boolean draftValid;

    private final KeyHandler keyHandler = new KeyHandler() {
        @Override
        public void keyPressed(KeyEvent e, boolean repeat) {
            MapMakerScene.this.keyPressed(e, repeat);
        }

        @Override
        public boolean handlesTextInput() {
            return mode == Mode.SAVE_DIALOG;
        }
    };

    MapMakerScene(SoundPlayer audio) {
        this.audio = audio;
    }

    KeyHandler prepare(MapMakerActions actions, Runnable onExit) {
        this.actions = actions;
        this.onExit = onExit;
        this.mode = Mode.EDIT;
        this.currentName = "";
        this.cursorX = 1;
        this.cursorY = 1;
        this.brushIndex = 2;
        this.statusMessage = null;
        this.statusError = false;
        try {
            this.draft = MapDraft.from(actions.loadDefaultMap());
            setStatus("TEMPLATE DEFAULT DIMUAT", false);
        } catch (InvalidMapException e) {
            this.draft = MapDraft.blank();
            setStatus("DRAFT BARU SIAP DIEDIT", false);
        }
        refreshDraftValidity();
        return keyHandler;
    }

    // ---- input keyboard ----

    private void keyPressed(KeyEvent e, boolean repeat) {
        switch (mode) {
            case EDIT -> handleEditKey(e, repeat);
            case SAVE_DIALOG -> handleSaveKey(e, repeat);
            case LOAD_DIALOG -> handleLoadKey(e, repeat);
        }
    }

    private void handleEditKey(KeyEvent e, boolean repeat) {
        int code = e.getKeyCode();
        switch (code) {
            case KeyEvent.VK_UP, KeyEvent.VK_W, KeyEvent.VK_KP_UP -> moveCursor(0, -1);
            case KeyEvent.VK_DOWN, KeyEvent.VK_S, KeyEvent.VK_KP_DOWN -> moveCursor(0, 1);
            case KeyEvent.VK_LEFT, KeyEvent.VK_A, KeyEvent.VK_KP_LEFT -> moveCursor(-1, 0);
            case KeyEvent.VK_RIGHT, KeyEvent.VK_D, KeyEvent.VK_KP_RIGHT -> moveCursor(1, 0);
            case KeyEvent.VK_Q, KeyEvent.VK_OPEN_BRACKET -> selectBrush(brushIndex - 1);
            case KeyEvent.VK_E, KeyEvent.VK_CLOSE_BRACKET -> selectBrush(brushIndex + 1);
            case KeyEvent.VK_SPACE -> placeAt(cursorX, cursorY, BRUSHES.get(brushIndex).symbol(), true);
            case KeyEvent.VK_BACK_SPACE, KeyEvent.VK_DELETE -> placeAt(cursorX, cursorY, GameMap.FLOOR, true);
            case KeyEvent.VK_V -> {
                if (!repeat) {
                    runValidationFeedback();
                }
            }
            case KeyEvent.VK_G -> {
                if (!repeat) {
                    draft = MapDraft.from(actions.generateRandomMap());
                    refreshDraftValidity();
                    audio.play(Sound.POWER_UP);
                    setStatus("MAP ACAK VALID DIBUAT!", false);
                }
            }
            case KeyEvent.VK_N -> {
                if (!repeat) {
                    draft = MapDraft.blank();
                    currentName = "";
                    refreshDraftValidity();
                    audio.play(Sound.MENU_SELECT);
                    setStatus("MAP KOSONG BARU DIBUAT", false);
                }
            }
            case KeyEvent.VK_L -> {
                if (!repeat) {
                    openLoadDialog();
                }
            }
            case KeyEvent.VK_ENTER -> {
                if (!repeat) {
                    openSaveDialog();
                }
            }
            case KeyEvent.VK_ESCAPE -> {
                if (!repeat) {
                    audio.play(Sound.MENU_SELECT);
                    onExit.run();
                }
            }
            default -> {
                int digit = digitOf(code);
                if (!repeat && digit >= 1 && digit <= 9) {
                    selectBrush(digit - 1);
                }
            }
        }
    }

    private void handleSaveKey(KeyEvent e, boolean repeat) {
        int code = e.getKeyCode();
        if (code == KeyEvent.VK_ESCAPE) {
            if (!repeat) {
                audio.play(Sound.MENU_SELECT);
                mode = Mode.EDIT;
            }
            return;
        }
        if (code == KeyEvent.VK_ENTER) {
            if (!repeat) {
                commitSave();
            }
            return;
        }
        if (code == KeyEvent.VK_BACK_SPACE) {
            if (nameInput.length() > 0) {
                nameInput.deleteCharAt(nameInput.length() - 1);
                audio.play(Sound.MENU_MOVE);
            }
            return;
        }
        char ch = e.getKeyChar();
        if (isValidNameChar(ch) && nameInput.length() < CustomMapStore.MAX_NAME_LENGTH) {
            char normalized = ch == ' ' ? '_' : Character.toUpperCase(ch);
            nameInput.append(normalized);
            audio.play(Sound.MENU_MOVE);
        }
    }

    private void handleLoadKey(KeyEvent e, boolean repeat) {
        switch (e.getKeyCode()) {
            case KeyEvent.VK_UP, KeyEvent.VK_W, KeyEvent.VK_KP_UP -> moveLoadCursor(-1);
            case KeyEvent.VK_DOWN, KeyEvent.VK_S, KeyEvent.VK_KP_DOWN -> moveLoadCursor(1);
            case KeyEvent.VK_ENTER, KeyEvent.VK_SPACE -> {
                if (!repeat) {
                    commitLoad();
                }
            }
            case KeyEvent.VK_DELETE, KeyEvent.VK_BACK_SPACE -> {
                if (!repeat) {
                    deleteSelectedCustom();
                }
            }
            case KeyEvent.VK_ESCAPE -> {
                if (!repeat) {
                    audio.play(Sound.MENU_SELECT);
                    mode = Mode.EDIT;
                }
            }
            default -> {
                // abaikan
            }
        }
    }

    // ---- aksi editor ----

    private void moveCursor(int dx, int dy) {
        cursorX = Math.floorMod(cursorX + dx, GameMap.WIDTH);
        cursorY = Math.floorMod(cursorY + dy, GameMap.HEIGHT);
        audio.play(Sound.MENU_MOVE);
    }

    private void selectBrush(int index) {
        brushIndex = Math.floorMod(index, BRUSHES.size());
        audio.play(Sound.MENU_MOVE);
    }

    private void placeAt(int x, int y, char symbol, boolean playSound) {
        char before = draft.get(x, y);
        draft.place(x, y, symbol);
        statusMessage = null;
        if (before != symbol) {
            refreshDraftValidity();
            if (playSound) {
                audio.play(Sound.MENU_SELECT);
            }
        }
    }

    private void refreshDraftValidity() {
        draftValid = actions != null && actions.validate(draft).isEmpty();
    }

    private void runValidationFeedback() {
        Optional<String> error = actions.validate(draft);
        if (error.isEmpty()) {
            audio.play(Sound.POWER_UP);
            setStatus("MAP VALID! SIAP DISIMPAN DAN DIMAINKAN.", false);
        } else {
            audio.play(Sound.PLAYER_HURT);
            setStatus(error.get(), true);
        }
    }

    private void openSaveDialog() {
        Optional<String> error = actions.validate(draft);
        if (error.isPresent()) {
            audio.play(Sound.PLAYER_HURT);
            setStatus("GAGAL SIMPAN: " + error.get(), true);
            return;
        }
        nameInput.setLength(0);
        if (!currentName.isBlank()) {
            nameInput.append(currentName);
        } else {
            nameInput.append(suggestNextName());
        }
        mode = Mode.SAVE_DIALOG;
        audio.play(Sound.MENU_SELECT);
    }

    private void commitSave() {
        String raw = nameInput.toString().trim();
        try {
            GameMap validated = draft.buildValidated();
            String savedName = actions.saveCustomMap(raw, validated);
            currentName = savedName;
            mode = Mode.EDIT;
            audio.play(Sound.POWER_UP);
            setStatus("TERSIMPAN: " + savedName + ".TXT", false);
        } catch (InvalidMapException e) {
            audio.play(Sound.PLAYER_HURT);
            setStatus(e.getMessage(), true);
            mode = Mode.EDIT;
        } catch (IOException e) {
            log.error("Gagal menyimpan map custom", e);
            audio.play(Sound.PLAYER_HURT);
            setStatus("GAGAL MENULIS FILE MAP: " + e.getMessage(), true);
            mode = Mode.EDIT;
        }
    }

    private void openLoadDialog() {
        refreshLoadEntries();
        loadIndex = 0;
        loadScroll = 0;
        mode = Mode.LOAD_DIALOG;
        audio.play(Sound.MENU_SELECT);
    }

    private void refreshLoadEntries() {
        List<String> entries = new ArrayList<>();
        entries.add("DEFAULT MAP (MAP_A)");
        entries.addAll(actions.listCustomMaps());
        this.loadEntries = entries;
        if (loadIndex >= loadEntries.size()) {
            loadIndex = Math.max(0, loadEntries.size() - 1);
        }
        if (loadIndex < loadScroll) {
            loadScroll = loadIndex;
        }
    }

    private void moveLoadCursor(int delta) {
        if (loadEntries.size() <= 1) {
            return;
        }
        loadIndex = Math.floorMod(loadIndex + delta, loadEntries.size());
        if (loadIndex < loadScroll) {
            loadScroll = loadIndex;
        } else if (loadIndex >= loadScroll + MAX_LOAD_VISIBLE) {
            loadScroll = loadIndex - MAX_LOAD_VISIBLE + 1;
        }
        audio.play(Sound.MENU_MOVE);
    }

    private void commitLoad() {
        try {
            if (loadIndex == 0) {
                draft = MapDraft.from(actions.loadDefaultMap());
                currentName = "";
                refreshDraftValidity();
                setStatus("MAP DEFAULT DIMUAT KE EDITOR", false);
            } else {
                String name = loadEntries.get(loadIndex);
                draft = MapDraft.from(actions.loadCustomMap(name));
                currentName = name;
                refreshDraftValidity();
                setStatus("MAP '" + name + "' DIMUAT", false);
            }
            mode = Mode.EDIT;
            audio.play(Sound.MENU_SELECT);
        } catch (InvalidMapException e) {
            audio.play(Sound.PLAYER_HURT);
            setStatus("GAGAL MUAT: " + e.getMessage(), true);
            mode = Mode.EDIT;
        }
    }

    private void deleteSelectedCustom() {
        if (loadIndex == 0 || loadIndex >= loadEntries.size()) {
            audio.play(Sound.PLAYER_HURT);
            return;
        }
        String name = loadEntries.get(loadIndex);
        try {
            if (actions.deleteCustomMap(name)) {
                if (name.equalsIgnoreCase(currentName)) {
                    currentName = "";
                }
                refreshLoadEntries();
                audio.play(Sound.MENU_SELECT);
                setStatus("MAP '" + name + "' DIHAPUS.", false);
            }
        } catch (InvalidMapException | IOException e) {
            log.warn("Gagal menghapus map custom {}", name, e);
            audio.play(Sound.PLAYER_HURT);
            setStatus("GAGAL HAPUS: " + e.getMessage(), true);
        }
    }

    private String suggestNextName() {
        List<String> existing = actions.listCustomMaps();
        for (int n = 1; n <= 99; n++) {
            String candidate = "CUSTOM_" + n;
            boolean used = existing.stream().anyMatch(name -> name.equalsIgnoreCase(candidate));
            if (!used) {
                return candidate;
            }
        }
        return "CUSTOM_MAP";
    }

    private void setStatus(String message, boolean error) {
        this.statusMessage = message == null ? null : message.toUpperCase();
        this.statusError = error;
    }

    // ---- rendering ----

    @Override
    public void draw(Pixels p, long time) {
        p.fill(0, 0, p.width(), p.height(), Palette.BLACK);
        drawTopBar(p);
        drawPaletteBar(p, time);
        drawToolInfo(p);
        drawBoard(p, time);
        drawFooter(p);

        if (mode == Mode.SAVE_DIALOG) {
            drawSaveDialog(p, time);
        } else if (mode == Mode.LOAD_DIALOG) {
            drawLoadDialog(p);
        }
    }

    private void drawTopBar(Pixels p) {
        String title = currentName.isEmpty() ? "MAP MAKER" : "EDIT:" + currentName;
        if (title.length() > 14) {
            title = title.substring(0, 14);
        }
        p.text(title, 4, 3, Palette.YELLOW);

        int pCount = draft.count(GameMap.PLAYER);
        int eCount = draft.count(GameMap.NORMAL_ENEMY);
        int bCount = draft.count(GameMap.BOSS);
        int xCount = draft.count(GameMap.EXIT);
        int dCount = draft.count(GameMap.DESTRUCTIBLE);

        String pLabel = "P:" + pCount + "/" + MapValidator.REQUIRED_PLAYERS;
        String eLabel = "E:" + eCount + "/" + MapValidator.REQUIRED_NORMAL_ENEMIES;
        String bLabel = "B:" + bCount + "/" + MapValidator.REQUIRED_BOSSES;
        String xLabel = "X:" + xCount + "/" + MapValidator.REQUIRED_EXITS;
        String dLabel = "D:" + dCount;

        int gap = 4;
        int totalW = BitmapFont.width(pLabel, 1) + BitmapFont.width(eLabel, 1)
                + BitmapFont.width(bLabel, 1) + BitmapFont.width(xLabel, 1)
                + BitmapFont.width(dLabel, 1) + gap * 4;
        int cx = p.width() - 4 - totalW;
        cx = drawCounter(p, cx, pLabel, pCount == MapValidator.REQUIRED_PLAYERS, gap);
        cx = drawCounter(p, cx, eLabel, eCount == MapValidator.REQUIRED_NORMAL_ENEMIES, gap);
        cx = drawCounter(p, cx, bLabel, bCount == MapValidator.REQUIRED_BOSSES, gap);
        cx = drawCounter(p, cx, xLabel, xCount == MapValidator.REQUIRED_EXITS, gap);
        drawCounter(p, cx, dLabel, dCount >= 1, gap);
    }

    private static int drawCounter(Pixels p, int x, String label, boolean ok, int gap) {
        p.text(label, x, 3, ok ? Palette.LIGHT_GREEN : Palette.RED);
        return x + BitmapFont.width(label, 1) + gap;
    }

    private void drawPaletteBar(Pixels p, long time) {
        int visible = Math.min(PALETTE_VISIBLE, BRUSHES.size());
        int first = Math.max(0, Math.min(brushIndex - visible / 2, BRUSHES.size() - visible));
        if (first > 0) {
            p.text("<", PALETTE_X - 8, PALETTE_Y + 6, Palette.YELLOW);
        }
        if (first + visible < BRUSHES.size()) {
            p.text(">", PALETTE_X + visible * PALETTE_SLOT + 3, PALETTE_Y + 6, Palette.YELLOW);
        }
        for (int i = first; i < first + visible; i++) {
            int sx = PALETTE_X + (i - first) * PALETTE_SLOT;
            boolean active = i == brushIndex;
            p.fill(sx, PALETTE_Y, PALETTE_SLOT, PALETTE_SLOT, active ? Palette.DARK_BROWN : Palette.BLACK);
            drawSymbolSprite(p, BRUSHES.get(i).symbol(), 0, 0, sx + 1, PALETTE_Y + 1, time);
            p.frame(sx, PALETTE_Y, PALETTE_SLOT, PALETTE_SLOT, active ? Palette.YELLOW : Palette.DARK_GRAY);
        }
    }

    private void drawToolInfo(Pixels p) {
        p.text("TOOL: " + BRUSHES.get(brushIndex).label(), BOARD_X, 31, Palette.CYAN);
        String right = "R:" + draft.count(GameMap.REINFORCED) + " POS:" + (cursorX + 1) + "," + (cursorY + 1);
        p.textRight(right, BOARD_X + GameMap.WIDTH * Sprites.TILE, 31, Palette.GRAY);
    }

    private void drawBoard(Pixels p, long time) {
        p.frame(BOARD_X - 1, BOARD_Y - 1, GameMap.WIDTH * Sprites.TILE + 2,
                GameMap.HEIGHT * Sprites.TILE + 2, Palette.DARK_GRAY);

        for (int y = 0; y < GameMap.HEIGHT; y++) {
            for (int x = 0; x < GameMap.WIDTH; x++) {
                int px = BOARD_X + x * Sprites.TILE;
                int py = BOARD_Y + y * Sprites.TILE;
                drawSymbolSprite(p, draft.get(x, y), x, y, px, py, time);
            }
        }

        // Kursor berkedip pada tile aktif
        int cx = BOARD_X + cursorX * Sprites.TILE;
        int cy = BOARD_Y + cursorY * Sprites.TILE;
        int frameColor = (time / 220 % 2 == 0) ? Palette.YELLOW : Palette.WHITE;
        p.frame(cx, cy, Sprites.TILE, Sprites.TILE, frameColor);
        p.frame(cx + 1, cy + 1, Sprites.TILE - 2, Sprites.TILE - 2, Palette.BLACK);
    }

    private void drawFooter(Pixels p) {
        if (statusMessage != null) {
            List<String> lines = Pixels.wrap(statusMessage, MAX_STATUS_CHARS);
            if (lines.size() == 1) {
                p.textCentered(lines.get(0), 203, statusError ? Palette.RED : Palette.LIGHT_GREEN, 1);
            } else {
                // Pesan error panjang tampil di kotak ringkas agar daftar shortcut tetap terbaca
                int boxH = Math.min(3, lines.size()) * 9 + 6;
                int boxY = BOARD_Y + GameMap.HEIGHT * Sprites.TILE - boxH;
                p.fill(BOARD_X, boxY, GameMap.WIDTH * Sprites.TILE, boxH, Palette.BLACK);
                p.frame(BOARD_X, boxY, GameMap.WIDTH * Sprites.TILE, boxH,
                        statusError ? Palette.RED : Palette.LIGHT_GREEN);
                for (int i = 0; i < Math.min(3, lines.size()); i++) {
                    p.textCentered(lines.get(i), boxY + 4 + i * 9,
                            statusError ? Palette.RED : Palette.LIGHT_GREEN, 1);
                }
                p.textCentered(draftValid ? "STATUS: MAP VALID (SIAP SIMPAN)" : "STATUS: BELUM VALID (TEKAN V)",
                        203, draftValid ? Palette.LIGHT_GREEN : Palette.ORANGE, 1);
            }
        } else {
            p.textCentered(draftValid ? "STATUS: MAP VALID (SIAP SIMPAN)" : "STATUS: BELUM VALID (TEKAN V)",
                    203, draftValid ? Palette.LIGHT_GREEN : Palette.ORANGE, 1);
        }

        // Seluruh shortcut key selalu tampil di bagian bawah layar
        drawShortcutsRow(p, 213,
                "WASD", "(GERAK)", "SPC", "(ISI)", "DEL", "(HAPUS)", "QE", "(TOOL)");
        drawShortcutsRow(p, 222,
                "1-9", "(TOOL)", "V", "(VALIDASI)", "G", "(GENERATE)", "N", "(BARU)");
        drawShortcutsRow(p, 231,
                "L", "(MUAT)", "ENTER", "(SIMPAN)", "ESC", "(MENU)");
    }

    /** Menggambar satu baris shortcut dengan tombol berwarna kuning dan keterangan abu-abu terang. */
    private static void drawShortcutsRow(Pixels p, int y, String... pairs) {
        int gap = 4;
        int totalW = 0;
        for (int i = 0; i < pairs.length; i += 2) {
            if (i > 0) {
                totalW += gap;
            }
            totalW += BitmapFont.width(pairs[i] + pairs[i + 1], 1);
        }
        int x = (p.width() - totalW) / 2;
        for (int i = 0; i < pairs.length; i += 2) {
            String key = pairs[i];
            String desc = pairs[i + 1];
            p.text(key, x, y, Palette.YELLOW);
            x += key.length() * BitmapFont.ADVANCE;
            p.text(desc, x, y, Palette.LIGHT_GRAY);
            x += desc.length() * BitmapFont.ADVANCE - 1 + gap;
        }
    }

    private void drawSaveDialog(Pixels p, long time) {
        p.dither(0, 0, p.width(), p.height(), Palette.BLACK);
        int w = 204;
        int h = 84;
        int x = (p.width() - w) / 2;
        int y = (p.height() - h) / 2;
        p.fill(x, y, w, h, Palette.BLACK);
        p.frame(x, y, w, h, Palette.WHITE);
        p.frame(x + 2, y + 2, w - 4, h - 4, Palette.DARK_GRAY);

        p.textCentered("SIMPAN MAP CUSTOM", y + 10, Palette.YELLOW, 1);
        p.textCentered("NAMA FILE (A-Z, 0-9, -, _):", y + 23, Palette.LIGHT_GRAY, 1);

        int fieldX = x + 16;
        int fieldY = y + 36;
        int fieldW = w - 32;
        p.fill(fieldX, fieldY, fieldW, 16, Palette.DARK_GRAY);
        p.frame(fieldX, fieldY, fieldW, 16, Palette.YELLOW);

        String shown = nameInput.toString();
        boolean blink = (time / 350 % 2 == 0);
        String withCaret = blink && shown.length() < CustomMapStore.MAX_NAME_LENGTH ? shown + "_" : shown;
        p.text(withCaret, fieldX + 6, fieldY + 5, Palette.WHITE);

        p.textCentered("ENTER: SIMPAN    ESC: BATAL", y + 62, Palette.GRAY, 1);
    }

    private void drawLoadDialog(Pixels p) {
        p.dither(0, 0, p.width(), p.height(), Palette.BLACK);
        int w = 212;
        int h = 148;
        int x = (p.width() - w) / 2;
        int y = (p.height() - h) / 2;
        p.fill(x, y, w, h, Palette.BLACK);
        p.frame(x, y, w, h, Palette.WHITE);
        p.frame(x + 2, y + 2, w - 4, h - 4, Palette.DARK_GRAY);

        p.textCentered("MUAT / KELOLA MAP", y + 10, Palette.YELLOW, 1);

        int listX = x + 18;
        int listY = y + 28;
        int end = Math.min(loadEntries.size(), loadScroll + MAX_LOAD_VISIBLE);
        for (int i = loadScroll; i < end; i++) {
            int rowY = listY + (i - loadScroll) * 14;
            boolean active = i == loadIndex;
            if (active) {
                p.text(">", listX - 10, rowY, Palette.YELLOW);
            }
            String label = loadEntries.get(i);
            if (label.length() > 26) {
                label = label.substring(0, 26);
            }
            int color = active ? Palette.YELLOW : (i == 0 ? Palette.CYAN : Palette.WHITE);
            p.text(label, listX, rowY, color);
        }

        p.textCentered("ENTER:MUAT  DEL:HAPUS  ESC:BATAL", y + h - 16, Palette.GRAY, 1);
    }

    private static void drawSymbolSprite(Pixels p, char symbol, int gx, int gy, int px, int py, long time) {
        switch (symbol) {
            case GameMap.INDESTRUCTIBLE -> Sprites.terrain(p, Terrain.INDESTRUCTIBLE, gx, gy, px, py, false, time);
            case GameMap.DESTRUCTIBLE -> Sprites.terrain(p, Terrain.DESTRUCTIBLE, gx, gy, px, py, false, time);
            case GameMap.REINFORCED -> Sprites.terrain(p, Terrain.REINFORCED, gx, gy, px, py, false, time);
            case GameMap.EXIT -> Sprites.terrain(p, Terrain.EXIT, gx, gy, px, py, true, time);
            case GameMap.PLAYER -> {
                Sprites.terrain(p, Terrain.FLOOR, gx, gy, px, py, false, time);
                Sprites.actor(p, Actor.PLAYER_1, px, py, Direction.DOWN, false,
                        PlayerCharacter.defaultCharacter(), time);
            }
            case GameMap.NORMAL_ENEMY -> {
                Sprites.terrain(p, Terrain.FLOOR, gx, gy, px, py, false, time);
                Sprites.actor(p, Actor.ENEMY, px, py, null, false, null, time);
            }
            case GameMap.BOSS -> {
                Sprites.terrain(p, Terrain.FLOOR, gx, gy, px, py, false, time);
                Sprites.actor(p, Actor.BOSS, px, py, null, false, null, time);
            }
            case GameMap.BOMB_UP -> {
                Sprites.terrain(p, Terrain.FLOOR, gx, gy, px, py, false, time);
                Sprites.item(p, Item.BOMB_UP, px, py, time);
            }
            case GameMap.FIRE_UP -> {
                Sprites.terrain(p, Terrain.FLOOR, gx, gy, px, py, false, time);
                Sprites.item(p, Item.FIRE_UP, px, py, time);
            }
            case GameMap.SPEED_UP -> {
                Sprites.terrain(p, Terrain.FLOOR, gx, gy, px, py, false, time);
                Sprites.item(p, Item.SPEED_UP, px, py, time);
            }
            case GameMap.REMOTE_DETONATOR -> {
                Sprites.terrain(p, Terrain.FLOOR, gx, gy, px, py, false, time);
                Sprites.item(p, Item.REMOTE_DETONATOR, px, py, time);
            }
            case GameMap.HEART -> {
                Sprites.terrain(p, Terrain.FLOOR, gx, gy, px, py, false, time);
                Sprites.item(p, Item.HEART, px, py, time);
            }
            case GameMap.SHIELD -> {
                Sprites.terrain(p, Terrain.FLOOR, gx, gy, px, py, false, time);
                Sprites.item(p, Item.SHIELD, px, py, time);
            }
            case GameMap.PIERCE_BOMB -> {
                Sprites.terrain(p, Terrain.FLOOR, gx, gy, px, py, false, time);
                Sprites.item(p, Item.PIERCE_BOMB, px, py, time);
            }
            case GameMap.DOUBLE_BOMB -> {
                Sprites.terrain(p, Terrain.FLOOR, gx, gy, px, py, false, time);
                Sprites.item(p, Item.DOUBLE_BOMB, px, py, time);
            }
            case GameMap.DIAGONAL_BLAST -> {
                Sprites.terrain(p, Terrain.FLOOR, gx, gy, px, py, false, time);
                Sprites.item(p, Item.DIAGONAL_BLAST, px, py, time);
            }
            default -> Sprites.terrain(p, Terrain.FLOOR, gx, gy, px, py, false, time);
        }
    }

    private static boolean isValidNameChar(char ch) {
        return (ch >= 'a' && ch <= 'z')
                || (ch >= 'A' && ch <= 'Z')
                || (ch >= '0' && ch <= '9')
                || ch == '_' || ch == '-' || ch == ' ';
    }

    private static int digitOf(int keyCode) {
        if (keyCode >= KeyEvent.VK_0 && keyCode <= KeyEvent.VK_9) {
            return keyCode - KeyEvent.VK_0;
        }
        if (keyCode >= KeyEvent.VK_NUMPAD0 && keyCode <= KeyEvent.VK_NUMPAD9) {
            return keyCode - KeyEvent.VK_NUMPAD0;
        }
        return -1;
    }
}
