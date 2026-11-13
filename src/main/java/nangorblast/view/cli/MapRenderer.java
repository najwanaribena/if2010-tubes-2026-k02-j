package nangorblast.view.cli;

import java.util.Arrays;
import java.util.List;
import java.util.StringJoiner;

import nangorblast.model.block.Block;
import nangorblast.model.block.DestructibleBlock;
import nangorblast.model.block.ReinforcedBlock;
import nangorblast.model.bomb.Bomb;
import nangorblast.model.bomb.Explosion;
import nangorblast.model.enemy.BossEnemy;
import nangorblast.model.enemy.Enemy;
import nangorblast.model.entity.Entity;
import nangorblast.model.entity.Position;
import nangorblast.model.game.GameContext;
import nangorblast.model.map.GameMap;
import nangorblast.model.player.Player;
import nangorblast.model.powerup.PowerUp;

/**
 * F09.3 Print Map - menyusun tampilan teks permainan dari GameContext.
 *
 * <p>Simbol mengikuti legenda F07.2. Bomb tidak punya simbol di legenda, jadi memakai 'O'.
 * Method di kelas ini tidak mengambil lock; pemanggil wajib membungkusnya dengan
 * {@code context.read(...)}.
 */
public class MapRenderer {

    static final char FLOOR = '.';
    static final char EXIT = 'X';
    static final char INDESTRUCTIBLE = '#';
    static final char DESTRUCTIBLE = 'D';
    static final char REINFORCED = 'R';
    static final char BOMB = 'O';
    static final char EXPLOSION = '*';
    static final char WARNING = '!';
    static final char ENEMY = 'E';
    static final char BOSS = 'B';
    static final char PLAYER = 'P';

    private static final String CONTROLS = "WASD move | Space/B bomb | E switch | Q detonate | P pause";

    /** Map, status bar, dan petunjuk tombol. */
    public String renderFrame(GameContext context) {
        return renderMap(context) + "\n\n" + renderStatus(context) + "\n" + CONTROLS;
    }

    /** Grid 14 x 10, satu baris per baris map. */
    public String renderMap(GameContext context) {
        char[][] grid = new char[GameMap.HEIGHT][GameMap.WIDTH];
        for (char[] row : grid) {
            Arrays.fill(row, FLOOR);
        }

        GameMap map = context.getCurrentMap();
        if (map != null && map.getExitPosition() != null) {
            put(grid, map.getExitPosition(), EXIT);
        }
        for (Block block : active(context.getBlocks())) {
            put(grid, block.getPosition(), symbolOf(block));
        }
        for (PowerUp powerUp : active(context.getPowerUps())) {
            put(grid, powerUp.getPosition(), symbolOf(powerUp));
        }
        for (Bomb bomb : active(context.getBombs())) {
            put(grid, bomb.getPosition(), BOMB);
        }
        for (Explosion explosion : active(context.getExplosions())) {
            explosion.getAffectedTiles().forEach(tile -> put(grid, tile, EXPLOSION));
        }
        for (Enemy enemy : active(context.getEnemies())) {
            if (enemy instanceof BossEnemy boss) {
                boss.getWarningTiles().forEach(tile -> put(grid, tile, WARNING));
            }
        }
        for (Enemy enemy : active(context.getEnemies())) {
            put(grid, enemy.getPosition(), enemy.isBoss() ? BOSS : ENEMY);
        }
        for (Player player : context.getPlayers()) {
            if (player.isActive() && player.isAlive()) {
                put(grid, player.getPosition(), PLAYER);
            }
        }

        StringJoiner lines = new StringJoiner("\n");
        for (char[] row : grid) {
            lines.add(new String(row));
        }
        return lines.toString();
    }

    /** Nyawa dan jenis bomb tiap player, skor, dan sisa waktu. */
    public String renderStatus(GameContext context) {
        StringJoiner status = new StringJoiner(" | ");
        List<Player> players = context.getPlayers();
        for (Player player : players) {
            String prefix = players.size() > 1 ? "P" + player.getId() + " " : "";
            status.add(prefix + "Lives: " + player.getLives());
            status.add(prefix + "Bomb: " + player.getSelectedBombType());
        }
        status.add("Score: " + context.getScore());
        status.add("Time: " + context.getTimerSeconds());
        return status.toString();
    }

    private static char symbolOf(Block block) {
        if (block instanceof ReinforcedBlock) {
            return REINFORCED;
        }
        if (block instanceof DestructibleBlock) {
            return DESTRUCTIBLE;
        }
        return INDESTRUCTIBLE;
    }

    private static char symbolOf(PowerUp powerUp) {
        return switch (powerUp.getType()) {
            case BOMB_UP -> '+';
            case FIRE_UP -> 'f';
            case SPEED_UP -> 's';
            case REMOTE_DETONATOR -> 'r';
            case HEART -> 'h';
        };
    }

    private static <T extends Entity> List<T> active(List<T> entities) {
        return entities.stream().filter(Entity::isActive).toList();
    }

    private static void put(char[][] grid, Position pos, char symbol) {
        if (pos.x() >= 0 && pos.x() < GameMap.WIDTH && pos.y() >= 0 && pos.y() < GameMap.HEIGHT) {
            grid[pos.y()][pos.x()] = symbol;
        }
    }
}
