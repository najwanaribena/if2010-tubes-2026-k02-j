package nangorblast.model.enemy.behavior;

/** F05.2 - Dua jenis perilaku Normal Enemy. */
public enum BehaviorType {
    /** Selalu mengikuti jalur patrol. */
    PATROL,
    /** Patrol, tetapi mengejar player yang masuk jarak deteksi 3 tile. */
    CHASE
}
