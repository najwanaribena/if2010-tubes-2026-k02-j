package nangorblast.model.entity;

/**
 * Objek yang bisa menerima damage dari enemy (kontak Normal Enemy, serangan boss).
 *
 * <p>Enemy tidak bergantung langsung ke detail Player. Enemy cukup memanggil
 * {@link #takeDamage(Entity)}; aturan nyawa, respawn, dan invulnerable 1,5 detik
 * (F01.2.2, F01.2.4) diurus oleh kelas yang mengimplementasikan interface ini.
 *
 * <p>Catatan integrasi F01: {@code Player} perlu ditambah {@code implements Damageable}.
 * Selama belum, enemy tetap berjalan normal tetapi tidak bisa melukai player.
 */
public interface Damageable {

    /**
     * Memberi satu damage.
     *
     * @param source entitas penyebab damage (enemy atau boss)
     * @return true jika damage benar-benar diterapkan, false jika ditolak
     *         (misalnya sedang invulnerable atau sudah tidak hidup)
     */
    boolean takeDamage(Entity source);
}
