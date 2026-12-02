package nangorblast.model.bomb;

import nangorblast.model.entity.Position;
import nangorblast.model.player.Player;

/**
 * F02.1 - Normal Bomb.
 *
 * NormalBomb merupakan jenis bomb biasa yang akan meledak otomatis
 * setelah waktu fuse habis.
 *
 * Fuse Normal Bomb berlangsung selama 3 detik.
 * Jarak ledakannya mengikuti blastRange milik Player yang memasangnya.
 *
 * <p><b>Sesuai spesifikasi F02.2.1:</b> jenis bomb default saat permainan dimulai, bisa
 * dipilih lagi kapan saja, meledak 3 detik setelah dipasang, jangkauan = blastRange Player.
 * Di layar digambar sebagai bomb hitam berhuruf "N" (F02.3 poin 10).
 */
public class NormalBomb extends Bomb {

    /**
     * Lama waktu tunggu Normal Bomb sebelum meledak, dalam detik.
     */
    public static final double FUSE_SECONDS = 3.0;

    /**
     * Membuat Normal Bomb baru.
     *
     * @param position posisi tempat bomb diletakkan
     * @param owner Player yang memasang bomb
     * @param fuseTicks waktu tunggu sebelum bomb meledak, dalam tick
     * @param explosionDurationTicks lama ledakan berlangsung, dalam tick
     */
    public NormalBomb(
            Position position,
            Player owner,
            int fuseTicks,
            int explosionDurationTicks
    ) {
        // Memanggil constructor Bomb untuk mengatur atribut dasar bomb.
        // Blast range diambil dari kemampuan Player yang memasangnya.
        super(
                position,
                owner,
                requireOwner(owner).getBlastRange(),
                fuseTicks,
                explosionDurationTicks
        );
    }

    /**
     * Mengembalikan jenis bomb ini, yaitu NORMAL.
     * Informasi ini digunakan untuk menentukan efek ledakan terhadap block.
     *
     * @return BombType.NORMAL
     */
    @Override
    public BombType getType() {
        return BombType.NORMAL;
    }
}
