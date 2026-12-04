package nangorblast.view.gui;

import nangorblast.model.entity.Direction;

/**
 * Latar "Perjalanan": DEEPER berjalan di tengah, sementara awan, bukit, dan tanah ASCII bergeser
 * dengan kecepatan berbeda (parallax).
 */
final class JourneyBackdrop implements MenuBackdrop {

    private static final int HORIZON_Y = 154;
    private static final int GROUND_Y = 198;
    private static final int SCALE = 2;
    private static final AsciiArt.Ridge HILLS = new AsciiArt.Ridge('/', '\\', '_', '\0', '\0', Palette.LIGHT_GRAY,
            ".:/-", Palette.DARK_GRAY, Palette.GRAY, 0.15, 0.45, false);

    @Override
    public void draw(Pixels p, long time, int[]... keepClear) {
        int horizonRow = HORIZON_Y / AsciiArt.CELL_H;
        int groundRow = GROUND_Y / AsciiArt.CELL_H;
        AsciiArt.clouds(p, time / 1500.0, horizonRow, Palette.GRAY, keepClear);
        AsciiArt.ridge(p, time / 420.0, horizonRow, Math.max(1, groundRow - horizonRow - 3), 0.09, 0,
                groundRow - 1, HILLS, keepClear);
        AsciiArt.ground(p, time / 110.0, groundRow, Palette.LIGHT_GRAY, Palette.LIGHT_GRAY, Palette.GRAY);

        int size = Sprites.TILE * SCALE;
        int bob = (int) (time / 180 % 2);
        AsciiArt.scaled(p, (p.width() - size) / 2, GROUND_Y - size + 2 - bob, SCALE,
                c -> Sprites.player(c, 0, 0, Palette.BLUE, Direction.RIGHT, false, time));
    }
}
