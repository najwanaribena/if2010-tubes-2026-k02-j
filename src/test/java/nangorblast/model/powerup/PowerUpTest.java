package nangorblast.model.powerup;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Optional;
import java.util.Random;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import nangorblast.model.entity.Position;
import nangorblast.model.player.Player;

/**
 * Pengujian unit untuk F06 - Power-Up.
 */
class PowerUpTest {

    private Player player;
    private Position defaultPos;

    @BeforeEach
    void setUp() {
        defaultPos = new Position(1, 1);
        player = new Player(1, defaultPos);
    }

    @Test
    void bombUpIncreasesCapacityUpToMax() {
        assertEquals(Player.INITIAL_BOMB_CAPACITY, player.getBombCapacity());

        PowerUp bombUp1 = new BombUp(defaultPos);
        bombUp1.applyTo(player);
        assertEquals(2, player.getBombCapacity());

        PowerUp bombUp2 = new BombUp(defaultPos);
        bombUp2.applyTo(player);
        assertEquals(3, player.getBombCapacity());

        // Kapasitas maksimum adalah 3 (MAX_BOMB_CAPACITY), tidak boleh bertambah lagi
        PowerUp bombUp3 = new BombUp(defaultPos);
        bombUp3.applyTo(player);
        assertEquals(Player.MAX_BOMB_CAPACITY, player.getBombCapacity());
    }

    @Test
    void fireUpIncreasesBlastRangeUpToMax() {
        assertEquals(Player.INITIAL_BLAST_RANGE, player.getBlastRange());

        PowerUp fireUp = new FireUp(defaultPos);
        fireUp.applyTo(player);
        assertEquals(2, player.getBlastRange());

        for (int i = 0; i < 10; i++) {
            new FireUp(defaultPos).applyTo(player);
        }
        // Maksimum blast range adalah 5
        assertEquals(Player.MAX_BLAST_RANGE, player.getBlastRange());
    }

    @Test
    void speedUpIncreasesSpeedUpToMax() {
        assertEquals(Player.INITIAL_SPEED, player.getSpeed(), 0.001);

        // +50% dari kecepatan awal: 1.0 + 0.5 = 1.5
        new SpeedUp(defaultPos).applyTo(player);
        assertEquals(1.5, player.getSpeed(), 0.001);

        // Maksimum +100%: 1.5 + 0.5 = 2.0
        new SpeedUp(defaultPos).applyTo(player);
        assertEquals(Player.MAX_SPEED, player.getSpeed(), 0.001);

        // Tidak boleh melebihi MAX_SPEED (2.0)
        new SpeedUp(defaultPos).applyTo(player);
        assertEquals(Player.MAX_SPEED, player.getSpeed(), 0.001);
    }

    @Test
    void remoteDetonatorUnlocksRemoteBomb() {
        assertFalse(player.isRemoteUnlocked());

        new RemoteDetonator(defaultPos).applyTo(player);
        assertTrue(player.isRemoteUnlocked());

        // Aplikasi kedua kali tetap true
        new RemoteDetonator(defaultPos).applyTo(player);
        assertTrue(player.isRemoteUnlocked());
    }

    @Test
    void heartAddsLifeUpToMax() {
        assertEquals(Player.INITIAL_LIVES, player.getLives());

        new Heart(defaultPos).applyTo(player);
        assertEquals(4, player.getLives());

        new Heart(defaultPos).applyTo(player);
        assertEquals(5, player.getLives());

        // Maksimum nyawa adalah 5, tidak boleh bertambah lagi
        new Heart(defaultPos).applyTo(player);
        assertEquals(Player.MAX_LIVES, player.getLives());
    }

    @Test
    void factoryCreateInstantiatesCorrectSubclasses() {
        Position pos = new Position(3, 4);

        PowerUp pu1 = PowerUp.create(PowerUpType.BOMB_UP, pos);
        assertInstanceOf(BombUp.class, pu1);
        assertEquals(PowerUpType.BOMB_UP, pu1.getType());
        assertEquals(pos, pu1.getPosition());
        assertTrue(pu1.isActive());

        PowerUp pu2 = PowerUp.create(PowerUpType.FIRE_UP, pos);
        assertInstanceOf(FireUp.class, pu2);
        assertEquals(PowerUpType.FIRE_UP, pu2.getType());

        PowerUp pu3 = PowerUp.create(PowerUpType.SPEED_UP, pos);
        assertInstanceOf(SpeedUp.class, pu3);
        assertEquals(PowerUpType.SPEED_UP, pu3.getType());

        PowerUp pu4 = PowerUp.create(PowerUpType.REMOTE_DETONATOR, pos);
        assertInstanceOf(RemoteDetonator.class, pu4);
        assertEquals(PowerUpType.REMOTE_DETONATOR, pu4.getType());

        PowerUp pu5 = PowerUp.create(PowerUpType.HEART, pos);
        assertInstanceOf(Heart.class, pu5);
        assertEquals(PowerUpType.HEART, pu5.getType());
    }

    @Test
    void randomSelectsValidPowerUp() {
        Random random = new Random(42);
        Position pos = new Position(2, 2);

        for (int i = 0; i < 50; i++) {
            PowerUp pu = PowerUp.random(pos, random);
            assertNotNull(pu);
            assertEquals(pos, pu.getPosition());
            assertTrue(pu.isActive());
            assertNotNull(pu.getType());
        }
    }

    @Test
    void trySpawnFromBlockRespectsDropChance() {
        Position pos = new Position(5, 5);

        // Simulasi nilai random < 0.30 (harus spawn)
        Random lucky = new Random() {
            @Override
            public double nextDouble() {
                return 0.25;
            }
        };
        Optional<PowerUp> spawned = PowerUp.trySpawnFromBlock(pos, lucky);
        assertTrue(spawned.isPresent());
        assertEquals(pos, spawned.get().getPosition());

        // Simulasi nilai random >= 0.30 (tidak spawn)
        Random unlucky = new Random() {
            @Override
            public double nextDouble() {
                return 0.35;
            }
        };
        Optional<PowerUp> notSpawned = PowerUp.trySpawnFromBlock(pos, unlucky);
        assertTrue(notSpawned.isEmpty());
    }

    @Test
    void collectIfPresentAppliesAndDeactivatesPowerUp() {
        Position playerPos = new Position(2, 3);
        player.setPosition(playerPos);

        PowerUp onTile = new BombUp(playerPos);
        PowerUp otherTile = new FireUp(new Position(4, 4));
        List<PowerUp> list = List.of(onTile, otherTile);

        PowerUp collected = PowerUp.collectIfPresent(player, list);

        assertNotNull(collected);
        assertEquals(onTile, collected);
        assertFalse(onTile.isActive(), "Power-Up yang diambil harus menjadi nonaktif (F06.3.2)");
        assertEquals(2, player.getBombCapacity(), "Efek Bomb Up harus diterapkan ke player");

        assertTrue(otherTile.isActive(), "Power-Up di tile lain tidak boleh terpengaruh");
    }

    @Test
    void collectIfPresentIgnoresInactivePowerUp() {
        Position playerPos = new Position(2, 3);
        player.setPosition(playerPos);

        PowerUp inactive = new Heart(playerPos);
        inactive.setActive(false);

        PowerUp collected = PowerUp.collectIfPresent(player, List.of(inactive));

        assertNull(collected);
        assertEquals(Player.INITIAL_LIVES, player.getLives(), "Power-Up nonaktif tidak boleh diterapkan");
    }

    @Test
    void effectsPersistAcrossDamageAndRespawn() {
        // Player mengambil berbagai Power-Up
        new BombUp(defaultPos).applyTo(player);
        new FireUp(defaultPos).applyTo(player);
        new SpeedUp(defaultPos).applyTo(player);
        new RemoteDetonator(defaultPos).applyTo(player);

        assertEquals(2, player.getBombCapacity());
        assertEquals(2, player.getBlastRange());
        assertEquals(1.5, player.getSpeed(), 0.001);
        assertTrue(player.isRemoteUnlocked());

        // Simulasi respawn player (F01.2.4 & F06.3.5): posisi dipindah ke spawn, tapi stat tidak di-reset
        player.setPosition(defaultPos);

        assertEquals(2, player.getBombCapacity(), "Kapasitas bom tidak boleh hilang saat respawn");
        assertEquals(2, player.getBlastRange(), "Jangkauan ledakan tidak boleh hilang saat respawn");
        assertEquals(1.5, player.getSpeed(), 0.001, "Kecepatan tidak boleh hilang saat respawn");
        assertTrue(player.isRemoteUnlocked(), "Remote bomb tetap terbuka saat respawn");
    }
}
