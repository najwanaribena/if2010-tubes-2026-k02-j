package nangorblast.view.audio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import nangorblast.controller.CommandHandler;
import nangorblast.model.bomb.BombType;
import nangorblast.model.bomb.Explosion;
import nangorblast.model.enemy.NormalEnemy;
import nangorblast.model.entity.Direction;
import nangorblast.model.entity.Position;
import nangorblast.model.event.GameEvent;
import nangorblast.model.game.GameContext;
import nangorblast.model.player.Player;
import nangorblast.model.powerup.PowerUp;
import nangorblast.model.powerup.PowerUpType;
import nangorblast.testsupport.Sim;
import nangorblast.view.Command;
import nangorblast.view.PlayerCommand;

/** BX7 - Event dari model menghasilkan efek suara yang sesuai. */
class GameSoundsTest {

    /** Pemutar palsu yang hanya mencatat suara yang diminta. */
    private static final class RecordingPlayer implements SoundPlayer {
        final List<Sound> played = new ArrayList<>();

        @Override
        public void play(Sound sound) {
            played.add(sound);
        }

        @Override
        public void playMusic(Music music) {
        }

        @Override
        public void pauseMusic() {
        }

        @Override
        public void stopMusic() {
        }

        @Override
        public boolean toggleMute() {
            return false;
        }

        @Override
        public boolean isMuted() {
            return false;
        }
    }

    private final RecordingPlayer audio = new RecordingPlayer();
    private GameContext context;
    private Player player;

    @BeforeEach
    void setUp() {
        context = Sim.newGame();
        player = context.getPlayer();
        GameSounds.subscribe(context, audio);
    }

    @Test
    void bombPlacedThenExplodesAndHurtsPlayerStandingOnIt() {
        assertTrue(player.placeBomb(context));
        Sim.step(context, 40);
        assertEquals(List.of(Sound.BOMB_PLACE, Sound.EXPLOSION, Sound.PLAYER_HURT), audio.played);
    }

    @Test
    void pumpedBombHasBigExplosion() {
        player.switchBombType();
        assertEquals(BombType.PUMPED, player.getSelectedBombType());
        assertTrue(player.placeBomb(context));
        Sim.step(context, 60);
        assertTrue(audio.played.contains(Sound.EXPLOSION_BIG));
    }

    @Test
    void switchingBombTypeClicks() {
        new CommandHandler().handle(new PlayerCommand(1, Command.SWITCH_BOMB_TYPE), context);
        assertEquals(List.of(Sound.BOMB_SWITCH), audio.played);
    }

    @Test
    void collectingPowerUpAndHeartSoundDifferent() {
        context.getPowerUps().add(PowerUp.create(PowerUpType.FIRE_UP, new Position(2, 1)));
        context.getPowerUps().add(PowerUp.create(PowerUpType.HEART, new Position(3, 1)));
        player.move(Direction.RIGHT, context);
        Sim.step(context, 20);
        player.move(Direction.RIGHT, context);
        assertEquals(List.of(Sound.POWER_UP, Sound.LIFE_UP), audio.played);
    }

    @Test
    void losingLastLifePlaysDeathOnly() {
        for (int i = 0; i < Player.INITIAL_LIVES; i++) {
            player.takeDamage(null, context);
            Sim.step(context, 100);
        }
        assertEquals(List.of(Sound.PLAYER_HURT, Sound.PLAYER_HURT, Sound.PLAYER_DIE), audio.played);
    }

    @Test
    void defeatingLastEnemyOpensExit() {
        NormalEnemy first = new NormalEnemy(new Position(12, 3));
        NormalEnemy last = new NormalEnemy(new Position(12, 5));
        context.getEnemies().addAll(List.of(first, last));

        first.hitByExplosion(new Explosion(first.getPosition(), player, BombType.NORMAL, 1, 5), context);
        assertEquals(List.of(Sound.ENEMY_DEFEAT), audio.played);

        last.hitByExplosion(new Explosion(last.getPosition(), player, BombType.NORMAL, 1, 5), context);
        assertEquals(List.of(Sound.ENEMY_DEFEAT, Sound.ENEMY_DEFEAT, Sound.EXIT_OPEN), audio.played);
    }

    @Test
    void timerTicksOnlyInLastTenSeconds() {
        for (int seconds : new int[] {11, 10, 1, 0}) {
            context.getEventBus().publish(new GameEvent.TimerTicked(seconds));
        }
        assertEquals(List.of(Sound.TIMER_TICK, Sound.TIMER_TICK), audio.played);
    }
}
