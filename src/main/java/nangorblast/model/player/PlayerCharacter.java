package nangorblast.model.player;

/**
 * BX3 - Pilih Karakter (bonus kreativitas).
 *
 * <p><b>Penjelasan sederhana:</b> sebelum bermain, pemain memilih siapa yang dikendalikan.
 * Setiap karakter punya kelebihan dan kekurangan sendiri, jadi pilihan karakter benar-benar
 * mengubah cara bermain (bukan sekadar ganti warna baju). Ini sesuai syarat BXX: fitur
 * kreativitas harus punya interaksi yang berarti.
 *
 * <p><b>Kenapa tidak melanggar F01?</b> Spesifikasi F01 menetapkan nyawa awal 3, kapasitas
 * bomb 1, dan jangkauan ledakan 1. Nilai-nilai itu TIDAK diubah oleh karakter mana pun.
 * Yang dibedakan hanya hal yang tidak diberi angka pasti oleh spesifikasi:
 * <ul>
 *   <li><b>Kecepatan awal</b> - F01.1 hanya menyebut atribut {@code speed}, tanpa angka.
 *       Aturan Speed Up (F06.2) tetap berlaku relatif terhadap kecepatan awal karakter:
 *       +50% per Power-Up, maksimum +100%.</li>
 *   <li><b>Kemampuan menendang bomb</b> - fitur bonus B02 Bomb Kick, jadi boleh diatur sendiri.</li>
 * </ul>
 *
 * <p>Karakter {@link #GNOME} adalah karakter rahasia dari BX5 Easter Egg. Karakter ini hanya
 * muncul di layar pilih karakter setelah pemain memasukkan kode rahasia di menu utama.
 *
 * <p>Enum dipakai (bukan subclass Player) karena karakter hanya membedakan beberapa angka;
 * perilaku Player tetap sama. Menambah karakter baru cukup menambah satu baris di sini
 * (Open/Closed Principle).
 */
public enum PlayerCharacter {

    /** Tokoh utama. Statistik standar sesuai spesifikasi; bisa menendang bomb. */
    DEEPER("DEEPER", "SEIMBANG. BISA TENDANG BOMB", 1.0, true, 2, false),

    /** Lebih cepat 25%, tetapi tidak bisa menendang bomb. */
    MEBEL("MEBEL", "LINCAH, TAPI TIDAK BISA TENDANG", 1.25, false, 2, false),

    /** Lebih lambat 20%, tetapi bomb yang ia tendang meluncur dua kali lebih cepat. */
    PAMAN_FROD("PAMAN FROD", "LAMBAT, TENDANGAN SUPER KUAT", 0.8, true, 1, false),

    /** BX5 - karakter rahasia: cepat dan tendangannya kuat. */
    GNOME("GNOME", "RAHASIA! CEPAT + TENDANGAN KUAT", 1.25, true, 1, true);

    private final String displayName;
    private final String description;
    private final double baseSpeed;
    private final boolean canKickBombs;
    private final int kickStepTicks;
    private final boolean secret;

    /**
     * @param displayName   nama yang ditampilkan di layar
     * @param description   penjelasan singkat kelebihan/kekurangan karakter
     * @param baseSpeed     kecepatan awal (1.0 = kecepatan standar Player)
     * @param canKickBombs  true jika karakter bisa memakai B02 Bomb Kick
     * @param kickStepTicks berapa tick yang dibutuhkan bomb tendangan untuk maju 1 tile
     *                      (makin kecil makin cepat; 1 tick = 0,1 detik pada config bawaan)
     * @param secret        true jika karakter hanya muncul setelah Easter Egg (BX5) ditemukan
     */
    PlayerCharacter(String displayName, String description, double baseSpeed,
                    boolean canKickBombs, int kickStepTicks, boolean secret) {
        this.displayName = displayName;
        this.description = description;
        this.baseSpeed = baseSpeed;
        this.canKickBombs = canKickBombs;
        this.kickStepTicks = kickStepTicks;
        this.secret = secret;
    }

    /** Karakter yang dipakai jika pemain tidak memilih apa pun (dan di seluruh unit test). */
    public static PlayerCharacter defaultCharacter() {
        return DEEPER;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getDescription() {
        return description;
    }

    public double getBaseSpeed() {
        return baseSpeed;
    }

    public boolean canKickBombs() {
        return canKickBombs;
    }

    public int getKickStepTicks() {
        return kickStepTicks;
    }

    public boolean isSecret() {
        return secret;
    }
}
