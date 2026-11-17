package nangorblast.model.enemy;

/** F05.3.1 - Tahapan siklus serangan boss. */
public enum BossState {
    /** Menunggu dan memilih serangan berikutnya. */
    IDLE,
    /** Peringatan '!' selama 1 detik sebelum serangan aktif. */
    WARNING,
    /** Serangan sedang aktif dan bisa melukai player. */
    ATTACKING,
    /** Jeda 5 detik setelah serangan; 4 detik pertama bisa rentan. */
    COOLDOWN
}
