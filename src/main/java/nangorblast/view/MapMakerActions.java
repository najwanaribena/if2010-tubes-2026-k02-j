package nangorblast.view;

import java.io.IOException;
import java.util.List;
import java.util.Optional;

import nangorblast.model.map.GameMap;
import nangorblast.model.map.InvalidMapException;
import nangorblast.model.map.MapDraft;

/**
 * B03 - Kontrak aksi model yang disediakan Controller untuk layar Map Maker.
 *
 * <p>Memisahkan tampilan Map Maker dari penyimpanan disk dan generator acak sehingga
 * View tidak mengakses filesystem atau konfigurasi secara langsung.
 */
public interface MapMakerActions {

    /** Memuat map default (mis. {@code map_a.txt}) sebagai dasar pengeditan. */
    GameMap loadDefaultMap() throws InvalidMapException;

    /** Daftar nama map custom yang tersimpan di repository. */
    List<String> listCustomMaps();

    /** Memuat map custom tersimpan berdasarkan nama. */
    GameMap loadCustomMap(String name) throws InvalidMapException;

    /** Memvalidasi lalu menyimpan map custom ke folder penyimpanan. */
    String saveCustomMap(String name, GameMap map) throws InvalidMapException, IOException;

    /** Menghapus map custom tersimpan berdasarkan nama. */
    boolean deleteCustomMap(String name) throws InvalidMapException, IOException;

    /** Menghasilkan map acak valid untuk diedit lebih lanjut. */
    GameMap generateRandomMap();

    /** Memvalidasi draft saat ini; kosong jika valid, atau pesan kesalahan F00.3. */
    Optional<String> validate(MapDraft draft);
}
