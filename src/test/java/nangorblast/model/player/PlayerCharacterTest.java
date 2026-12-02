package nangorblast.model.player;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;

import org.junit.jupiter.api.Test;

import nangorblast.model.entity.Position;
import nangorblast.model.game.GameContext;
import nangorblast.model.game.GameInitializer;
import nangorblast.model.map.GameMap;

/** Pengujian unit untuk BX3 - Pilih Karakter (dan karakter rahasia BX5). */
class PlayerCharacterTest {

    @Test
    void defaultCharacterMatchesSpecification() {
        Player player = new Player(1, new Position(1, 1));

        assertEquals(PlayerCharacter.DEEPER, player.getCharacter());
        assertEquals(Player.INITIAL_SPEED, player.getSpeed(), 1e-9);
        assertTrue(player.getCharacter().canKickBombs());
    }

    @Test
    void charactersNeverChangeLivesCapacityOrRange() {
        for (PlayerCharacter character : PlayerCharacter.values()) {
            Player player = new Player(1, new Position(1, 1));
            player.setCharacter(character);

            assertEquals(Player.INITIAL_LIVES, player.getLives(), character.name());
            assertEquals(Player.INITIAL_BOMB_CAPACITY, player.getBombCapacity(), character.name());
            assertEquals(Player.INITIAL_BLAST_RANGE, player.getBlastRange(), character.name());
        }
    }

    @Test
    void speedUpIsRelativeToCharacterBaseSpeed() {
        Player player = new Player(1, new Position(1, 1));
        player.setCharacter(PlayerCharacter.MEBEL);
        assertEquals(1.25, player.getSpeed(), 1e-9);

        player.increaseSpeed();
        assertEquals(1.875, player.getSpeed(), 1e-9, "+50% dari kecepatan awal");
        player.increaseSpeed();
        player.increaseSpeed();
        assertEquals(2.5, player.getSpeed(), 1e-9, "maksimum +100% dari kecepatan awal");
    }

    @Test
    void onlyGnomeIsSecret() {
        for (PlayerCharacter character : PlayerCharacter.values()) {
            assertEquals(character == PlayerCharacter.GNOME, character.isSecret(), character.name());
        }
        assertFalse(PlayerCharacter.MEBEL.canKickBombs());
    }

    @Test
    void chosenCharacterSurvivesRestart() throws Exception {
        GameInitializer initializer = new GameInitializer(300);
        GameContext context = new GameContext();
        initializer.setCharacter(PlayerCharacter.PAMAN_FROD);

        initializer.initialize(context, GameMap.load(Path.of("config/maps/map_a.txt")));
        assertEquals(PlayerCharacter.PAMAN_FROD, context.getPlayer().getCharacter());
        assertEquals(0.8, context.getPlayer().getSpeed(), 1e-9);

        initializer.restart(context);
        assertEquals(PlayerCharacter.PAMAN_FROD, context.getPlayer().getCharacter());
    }
}
