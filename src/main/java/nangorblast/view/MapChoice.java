package nangorblast.view;

/**
 * B03 - Pilihan sumber map yang dipilih pemain sebelum memulai permainan.
 */
public sealed interface MapChoice {

    /** Menggunakan map default (Green Garden / {@code map_a.txt}). */
    record Default() implements MapChoice {
    }

    /** Menggunakan map buatan pemain yang tersimpan dengan nama tertentu. */
    record Custom(String name) implements MapChoice {
    }

    /** Menggunakan map acak yang digenerate otomatis dan tervalidasi. */
    record Random() implements MapChoice {
    }

    /** Kembali ke menu utama. */
    record Back() implements MapChoice {
    }
}
