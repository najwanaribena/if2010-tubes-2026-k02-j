package nangorblast.model.bomb;

import nangorblast.model.entity.Position;
import nangorblast.model.player.Player;

/**
 * F02.2 - Pumped Bomb.
 *
 * PumpedBomb merupakan jenis bomb dengan daya ledak lebih besar
 * dibandingkan Normal Bomb.
 *
 * Fuse berlangsung selama 4,5 detik.
 * Jarak ledakannya bertambah 2 tile dari blastRange milik Player,
 * tetapi jarak maksimalnya dibatasi sampai 7 tile.
 *
 * <p><b>Sesuai spesifikasi F02.2.2:</b> tersedia sejak awal (poin 1), dipilih sebelum
 * dipasang (poin 2), meledak 4,5 detik (poin 3), jangkauan +2 dari Normal Bomb (poin 4),
 * maksimum 7 tile (poin 5), bisa menghancurkan Reinforced Block (poin 6, dicek di
 * ReinforcedBlock.canBeDestroyedBy), memberi 2 damage ke boss rentan (poin 7, di
 * BossEnemy.damageFrom), dan memakai 1 kapasitas bomb (poin 8).
 * Di layar digambar sebagai bomb merah berhuruf "P" yang berdenyut (F02.3 poin 10).
 */
public class PumpedBomb extends Bomb {

    /**
     * Lama waktu tunggu Pumped Bomb sebelum meledak, dalam detik.
     */
    public static final double FUSE_SECONDS = 4.5;

    /**
     * Tambahan jarak ledakan dibandingkan blastRange milik Player.
     */
    public static final int EXTRA_BLAST_RANGE = 2;

    /**
     * Batas maksimal jarak ledakan Pumped Bomb.
     */
    public static final int MAX_BLAST_RANGE = 7;

    /**
     * Membuat Pumped Bomb baru.
     *
     * @param position posisi tempat bomb diletakkan
     * @param owner Player yang memasang bomb
     * @param fuseTicks waktu tunggu sebelum bomb meledak, dalam tick
     * @param explosionDurationTicks lama ledakan berlangsung, dalam tick
     */
    public PumpedBomb(
            Position position,
            Player owner,
            int fuseTicks,
            int explosionDurationTicks
    ) {
        // Memanggil constructor Bomb untuk mengatur atribut dasar bomb.
        super(
                position,
                owner,

                // Jarak ledakan bertambah 2 tile dari kemampuan Player.
                // Math.min memastikan jarak ledakan tidak melebihi 7 tile.
                Math.min(requireOwner(owner).getBlastRange() + EXTRA_BLAST_RANGE, MAX_BLAST_RANGE),

                fuseTicks,
                explosionDurationTicks
        );
    }

    /**
     * Mengembalikan jenis bomb ini, yaitu PUMPED.
     * Informasi ini digunakan untuk menentukan efek ledakan,
     * misalnya kemampuan menghancurkan Reinforced Block.
     *
     * @return BombType.PUMPED
     */
    @Override
    public BombType getType() {
        return BombType.PUMPED;
    }
}
