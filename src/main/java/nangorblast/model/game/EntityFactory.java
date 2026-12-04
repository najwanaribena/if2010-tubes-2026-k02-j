package nangorblast.model.game;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Random;
import java.util.Set;

import nangorblast.model.block.Block;
import nangorblast.model.block.DestructibleBlock;
import nangorblast.model.block.IndestructibleBlock;
import nangorblast.model.block.ReinforcedBlock;
import nangorblast.model.enemy.Draco;
import nangorblast.model.enemy.Enemy;
import nangorblast.model.enemy.NormalEnemy;
import nangorblast.model.entity.Position;
import nangorblast.model.map.GameMap;
import nangorblast.model.map.InvalidMapException;
import nangorblast.model.map.MapValidator;
import nangorblast.model.player.Player;
import nangorblast.model.powerup.PowerUp;
import nangorblast.model.powerup.PowerUpType;

/**
 * F00.2 - Membuat entitas permainan dari layout map (Factory pattern).
 *
 * <p>Setiap simbol pada layout diterjemahkan menjadi objek sesuai legenda F07.2.
 * Simbol baru (misalnya Power-Up yang diletakkan di map) cukup ditambahkan di {@link #create}.
 */
public class EntityFactory {

    private final Random random;
    private final int ticksPerSecond;

    public EntityFactory() {
        this(new Random());
    }

    public EntityFactory(Random random) {
        this(random, Player.DEFAULT_TICKS_PER_SECOND);
    }

    /**
     * @param ticksPerSecond jumlah tick per detik dari config, diteruskan ke Player dan Enemy
     *                       supaya durasi dalam detik (fuse, gerak, invulnerability) tetap benar
     */
    public EntityFactory(Random random, int ticksPerSecond) {
        if (ticksPerSecond <= 0) {
            throw new IllegalArgumentException("ticksPerSecond harus positif, didapat: " + ticksPerSecond);
        }
        this.random = Objects.requireNonNull(random, "random tidak boleh null");
        this.ticksPerSecond = ticksPerSecond;
    }

    /** Kumpulan entitas hasil pembacaan map. */
    public record Entities(List<Player> players, List<Enemy> enemies, List<Block> blocks, List<PowerUp> powerUps) {
        public Entities(List<Player> players, List<Enemy> enemies, List<Block> blocks) {
            this(players, enemies, blocks, new ArrayList<>());
        }
    }

    /**
     * Membuat seluruh entitas dari layout map.
     *
     * <p>Memastikan F06.3.9 terpenuhi: jika belum ada Power-Up Remote Detonator langsung
     * pada map, salah satu {@link DestructibleBlock} dijamin menyimpannya.
     *
     * @throws InvalidMapException jika map berisi simbol yang tidak dikenal
     */
    public Entities createAll(GameMap map) throws InvalidMapException {
        List<Player> players = new ArrayList<>();
        List<Enemy> enemies = new ArrayList<>();
        List<Block> blocks = new ArrayList<>();
        List<PowerUp> powerUps = new ArrayList<>();

        for (int y = 0; y < GameMap.HEIGHT; y++) {
            for (int x = 0; x < GameMap.WIDTH; x++) {
                Position pos = new Position(x, y);
                create(map.getInitialSymbol(pos), pos, players, enemies, blocks, powerUps);
            }
        }
        ensureGuaranteedRemoteDetonator(map, blocks, powerUps);
        players.forEach(player -> player.setTicksPerSecond(ticksPerSecond));
        enemies.forEach(enemy -> enemy.setTicksPerSecond(ticksPerSecond));
        return new Entities(players, enemies, blocks, powerUps);
    }

    private void ensureGuaranteedRemoteDetonator(GameMap map, List<Block> blocks, List<PowerUp> powerUps) {
        boolean alreadyPresent = powerUps.stream()
                .anyMatch(pu -> pu.getType() == PowerUpType.REMOTE_DETONATOR);
        if (alreadyPresent) {
            return;
        }

        List<Integer> allDestructibles = new ArrayList<>();
        List<Integer> reachableDestructibles = new ArrayList<>();
        Position playerSpawn = map.getPlayerSpawn();
        Set<Position> reachable = playerSpawn != null
                ? MapValidator.findReachablePositions(map, playerSpawn)
                : Set.of();

        for (int i = 0; i < blocks.size(); i++) {
            if (blocks.get(i) instanceof DestructibleBlock db) {
                if (db.getGuaranteedDrop().orElse(null) == PowerUpType.REMOTE_DETONATOR) {
                    return;
                }
                allDestructibles.add(i);
                if (reachable.contains(db.getPosition())) {
                    reachableDestructibles.add(i);
                }
            }
        }
        List<Integer> candidates = reachableDestructibles.isEmpty() ? allDestructibles : reachableDestructibles;
        if (candidates.isEmpty()) {
            return;
        }

        int chosenIndex = candidates.get(random.nextInt(candidates.size()));
        DestructibleBlock chosen = (DestructibleBlock) blocks.get(chosenIndex);
        blocks.set(chosenIndex, new DestructibleBlock(chosen.getPosition(), PowerUpType.REMOTE_DETONATOR));
    }

    private void create(char symbol, Position pos,
                        List<Player> players, List<Enemy> enemies, List<Block> blocks, List<PowerUp> powerUps)
            throws InvalidMapException {
        switch (symbol) {
            case '#' -> blocks.add(new IndestructibleBlock(pos));
            case 'D' -> blocks.add(new DestructibleBlock(pos));
            case 'R' -> blocks.add(new ReinforcedBlock(pos));
            case GameMap.NORMAL_ENEMY -> enemies.add(new NormalEnemy(pos));
            case GameMap.BOSS -> enemies.add(new Draco(pos));
            case GameMap.PLAYER -> players.add(new Player(players.size() + 1, pos));
            case '+' -> powerUps.add(PowerUp.create(PowerUpType.BOMB_UP, pos));
            case 'f' -> powerUps.add(PowerUp.create(PowerUpType.FIRE_UP, pos));
            case 's' -> powerUps.add(PowerUp.create(PowerUpType.SPEED_UP, pos));
            case 'r' -> powerUps.add(PowerUp.create(PowerUpType.REMOTE_DETONATOR, pos));
            case 'h' -> powerUps.add(PowerUp.create(PowerUpType.HEART, pos));
            case GameMap.SHIELD -> powerUps.add(PowerUp.create(PowerUpType.SHIELD, pos));
            case GameMap.PIERCE_BOMB -> powerUps.add(PowerUp.create(PowerUpType.PIERCE_BOMB, pos));
            case GameMap.DOUBLE_BOMB -> powerUps.add(PowerUp.create(PowerUpType.DOUBLE_BOMB, pos));
            case GameMap.DIAGONAL_BLAST -> powerUps.add(PowerUp.create(PowerUpType.DIAGONAL_BLAST, pos));
            case '.', GameMap.EXIT -> {
                // tile kosong, tidak ada entitas
            }
            default -> throw new InvalidMapException(
                    "Simbol tidak dikenal '" + symbol + "' pada kolom " + (pos.x() + 1) + ", baris " + (pos.y() + 1));
        }
    }
}
