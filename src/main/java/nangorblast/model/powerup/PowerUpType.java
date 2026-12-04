package nangorblast.model.powerup;

/** F06.2 - Jenis Power-Up (simbol sesuai legenda F07.2). */
public enum PowerUpType {
    BOMB_UP,
    FIRE_UP,
    SPEED_UP,
    REMOTE_DETONATOR,
    HEART,
    /** BX1 - Menahan satu kali damage. */
    SHIELD,
    /** BX1 - Ledakan menembus block (level 1), lalu sampai ujung map (level 2). */
    PIERCE_BOMB,
    /** BX1 - Satu tombol memasang dua bomb: di bawah kaki dan satu tile di depan. */
    DOUBLE_BOMB,
    /** BX1 - Ledakan juga menyebar ke empat arah diagonal. */
    DIAGONAL_BLAST
}
