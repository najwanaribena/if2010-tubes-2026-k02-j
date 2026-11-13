package nangorblast.model.game;

import java.util.List;
import java.util.Optional;

import nangorblast.model.enemy.Enemy;
import nangorblast.model.entity.Position;
import nangorblast.model.map.GameMap;
import nangorblast.model.player.Player;

/**
 * F09.4 - Kondisi akhir permainan.
 *
 * <ul>
 *   <li>LOSE: seluruh player kehabisan nyawa, atau timer mencapai 0.</li>
 *   <li>WIN: seluruh Normal Enemy dan Boss dikalahkan, dan ada player hidup di pintu keluar.</li>
 * </ul>
 * LOSE diperiksa lebih dulu, jadi player yang mencapai exit tepat saat timer habis tetap kalah.
 * Pemanggil wajib memegang read lock GameContext.
 */
public final class GameRules {

    private GameRules() {
    }

    /** @return WIN atau LOSE jika permainan sudah berakhir, kosong jika masih berjalan */
    public static Optional<GameState> evaluate(GameContext context) {
        List<Player> players = context.getPlayers();
        boolean allPlayersDead = players.stream().noneMatch(Player::isAlive);
        if (allPlayersDead || context.getTimerSeconds() <= 0) {
            return Optional.of(GameState.LOSE);
        }

        boolean enemiesCleared = context.getEnemies().stream().noneMatch(Enemy::isActive);
        if (enemiesCleared && playerAtExit(context)) {
            return Optional.of(GameState.WIN);
        }
        return Optional.empty();
    }

    private static boolean playerAtExit(GameContext context) {
        GameMap map = context.getCurrentMap();
        Position exit = map == null ? null : map.getExitPosition();
        if (exit == null) {
            return false;
        }
        return context.getPlayers().stream()
                .anyMatch(player -> player.isAlive() && player.getPosition().equals(exit));
    }
}
