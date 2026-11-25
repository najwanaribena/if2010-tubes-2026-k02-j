package nangorblast.model.enemy.attack;

import java.util.List;

import nangorblast.model.entity.Direction;
import nangorblast.model.entity.Position;

/**
 * Hasil perencanaan satu serangan boss: dikunci saat Warning dimulai (F05.3.1 poin 5).
 *
 * @param pattern         pola serangan
 * @param direction       arah hadap boss selama serangan
 * @param target          posisi player saat Warning dimulai
 * @param tiles           tile yang diberi peringatan lalu terkena serangan
 * @param durationSeconds durasi serangan aktif (setelah warning)
 */
public record AttackPlan(AttackPattern pattern, Direction direction, Position target,
                         List<Position> tiles, double durationSeconds) {

    public AttackPlan {
        tiles = List.copyOf(tiles);
    }
}
