package nangorblast.model.entity;

import nangorblast.model.game.GameContext;

/**
 * Objek yang diperbarui setiap tick game loop (Enemy, Bomb, Explosion, mekanisme map).
 *
 * <p>Konvensi waktu: semua durasi dihitung dalam TICK, bukan Thread.sleep / waktu nyata.
 * Konversi detik ke tick: {@code detik * config.ticksPerSecond()}.
 * Dengan begitu Pause (F09.5) cukup berhenti memanggil tick(), dan Restart cukup reset state.
 *
 * <p>tick() dipanggil oleh game loop sambil memegang write lock GameContext,
 * jadi implementasi tidak perlu melakukan sinkronisasi sendiri.
 */
public interface Tickable {

    void tick(GameContext context);
}
