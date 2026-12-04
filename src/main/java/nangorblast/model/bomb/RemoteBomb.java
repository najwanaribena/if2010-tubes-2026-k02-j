package nangorblast.model.bomb;

import nangorblast.model.entity.Position;
import nangorblast.model.player.Player;

/**
 * F02.3 - Remote Bomb.
 *
 * RemoteBomb merupakan jenis bomb yang tidak meledak secara otomatis
 * berdasarkan waktu tertentu.
 *
 * Bomb ini hanya akan meledak ketika Player pemiliknya menggunakan
 * perintah detonate.
 *
 * Jarak ledakannya mengikuti blastRange milik Player yang memasangnya.
 *
 * <p><b>Sesuai spesifikasi F02.2.3:</b> hanya bisa dipakai setelah punya Remote Detonator
 * (dicek di Player.placeBomb), tidak meledak karena fuse (fuse = -1), diledakkan lewat
 * perintah DETONATE / tombol Q (Player.detonate), jangkauan = blastRange Player, memberi
 * 1 damage ke boss yang rentan (BossEnemy.damageFrom), dan memakai 1 kapasitas bomb.
 */
public class RemoteBomb extends Bomb {

    /**
     * Membuat Remote Bomb baru.
     *
     * @param position posisi tempat bomb diletakkan
     * @param owner Player yang memasang bomb
     * @param explosionDurationTicks lama ledakan berlangsung, dalam tick
     */
    public RemoteBomb(
            Position position,
            Player owner,
            int explosionDurationTicks
    ) {
        // Memanggil constructor Bomb untuk mengatur atribut dasar bomb.
        super(
                position,
                owner,

                // Jarak ledakan mengikuti kemampuan Player pemiliknya.
                requireOwner(owner).getBlastRange(),

                // Nilai -1 menandakan bomb tidak memiliki fuse otomatis.
                -1,

                explosionDurationTicks
        );
    }

    /**
     * Mengembalikan jenis bomb ini, yaitu REMOTE.
     *
     * Informasi ini digunakan untuk membedakan Remote Bomb
     * dari jenis bomb lainnya.
     *
     * @return BombType.REMOTE
     */
    @Override
    public BombType getType() {
        return BombType.REMOTE;
    }

    /*
     * Catatan: Remote Bomb sengaja TIDAK meng-override tick().
     *
     * Bomb.tick() sudah melewati hitung mundur untuk bomb dengan fuse -1, sehingga
     * Remote Bomb tetap tidak meledak sendiri (F02.2.3 poin 2). Dengan memakai tick()
     * milik Bomb, Remote Bomb tetap bisa meluncur ketika ditendang (bonus B02 Bomb Kick).
     */
}
