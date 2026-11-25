package nangorblast.model.bomb;

import nangorblast.model.entity.Position;
import nangorblast.model.game.GameContext;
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

    /**
     * Remote Bomb tidak mengurangi fuse secara otomatis.
     *
     * Method ini sengaja dikosongkan karena Remote Bomb hanya
     * akan meledak ketika Player pemiliknya memanggil detonate().
     *
     * @param context kondisi game yang sedang berjalan
     */
    @Override
    public void tick(GameContext context) {
        // Sengaja kosong: Remote Bomb menunggu perintah detonate dari Player.
    }
}
