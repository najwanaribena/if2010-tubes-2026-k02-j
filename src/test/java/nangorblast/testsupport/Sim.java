package nangorblast.testsupport;

import java.util.List;

import nangorblast.model.block.Block;
import nangorblast.model.bomb.Bomb;
import nangorblast.model.bomb.Explosion;
import nangorblast.model.enemy.Enemy;
import nangorblast.model.entity.Position;
import nangorblast.model.game.GameContext;
import nangorblast.model.game.EntityFactory;
import nangorblast.model.game.GameState;
import nangorblast.model.map.GameMap;
import nangorblast.model.map.InvalidMapException;

/**
 * Bantuan untuk test F01-F03: map kecil tanpa enemy dan simulasi tick tanpa thread.
 *
 * <p>Urutan {@link #step} meniru GameLoop: enemy, bomb, explosion, hapus yang tidak aktif,
 * lalu tick bertambah. Dengan begitu test deterministik dan tidak perlu menunggu waktu nyata.
 *
 * <pre>
 *   x: 0123456789ABCD
 * y=1  #P...D.R.....#   D = Destructible (5,1), R = Reinforced (7,1)
 * y=2  #.##.#.#.##..#
 * y=3  #............#
 * </pre>
 */
public final class Sim {

    public static final List<String> ROWS = List.of(
            "##############",
            "#P...D.R.....#",
            "#.##.#.#.##..#",
            "#............#",
            "#.##.#.#.##..#",
            "#............#",
            "#.##.#.#.##..#",
            "#............#",
            "#.##.#.#.##X.#",
            "##############");

    private Sim() {
    }

    /**
     * Permainan baru di {@link #ROWS}: 1 player di (1,1), tanpa enemy.
     *
     * <p>Sengaja tidak lewat GameInitializer, karena map tanpa enemy dan boss ini tidak lolos
     * validasi F00.3. Isi context mengikuti GameInitializer.initialize.
     */
    public static GameContext newGame() {
        try {
            GameMap map = new GameMap(ROWS);
            EntityFactory.Entities entities = new EntityFactory().createAll(map);
            GameContext context = new GameContext();
            context.setCurrentMap(map);
            context.getPlayers().addAll(entities.players());
            context.getEnemies().addAll(entities.enemies());
            context.getBlocks().addAll(entities.blocks());
            context.getPowerUps().addAll(entities.powerUps());
            context.setTimerSeconds(300);
            context.setGameState(GameState.PLAYING);
            return context;
        } catch (InvalidMapException e) {
            throw new IllegalStateException(e);
        }
    }

    /** Menjalankan {@code ticks} tick permainan. */
    public static void step(GameContext context, int ticks) {
        for (int i = 0; i < ticks; i++) {
            for (Enemy enemy : List.copyOf(context.getEnemies())) {
                if (enemy.isActive()) {
                    enemy.tick(context);
                }
            }
            for (Bomb bomb : List.copyOf(context.getBombs())) {
                if (bomb.isActive()) {
                    bomb.tick(context);
                }
            }
            for (Explosion explosion : List.copyOf(context.getExplosions())) {
                if (explosion.isActive()) {
                    explosion.tick(context);
                }
            }
            context.getBombs().removeIf(bomb -> !bomb.isActive());
            context.getExplosions().removeIf(explosion -> !explosion.isActive());
            context.incrementTick();
        }
    }

    /** Block (aktif atau tidak) pada koordinat tertentu, atau null. */
    public static Block blockAt(GameContext context, int x, int y) {
        Position pos = new Position(x, y);
        return context.getBlocks().stream()
                .filter(block -> block.getPosition().equals(pos))
                .findFirst()
                .orElse(null);
    }
}
