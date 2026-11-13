package nangorblast.view;

/**
 * Aksi abstrak dari pemain. Controller hanya mengenal Command, tidak pernah tahu
 * tombol apa yang ditekan atau dari UI mana (CLI / GUI) input berasal.
 */
public enum Command {
    MOVE_UP,
    MOVE_DOWN,
    MOVE_LEFT,
    MOVE_RIGHT,
    PLACE_BOMB,
    /** F02.3.2 - ganti jenis bomb untuk pemasangan berikutnya. */
    SWITCH_BOMB_TYPE,
    /** F02.3.3 - ledakkan seluruh Remote Bomb milik player. */
    DETONATE,
    /** F09.5 - jeda permainan. */
    PAUSE
}
