package nangorblast.view.gui;

/**
 * Animasi latar menu utama. Setiap kali menu utama muncul, {@link TitleScene} memilih salah satu
 * secara acak.
 *
 * <p>Semua latar bergaya sama: dunia dari karakter ASCII abu-abu di atas hitam, dengan satu
 * elemen berwarna sebagai pusat perhatian. Posisi dihitung dari waktu, jadi tidak ada state.
 */
interface MenuBackdrop {

    /**
     * @param keepClear area teks (x, y, lebar, tinggi) yang tidak boleh tertimpa elemen latar
     */
    void draw(Pixels p, long time, int[]... keepClear);
}
