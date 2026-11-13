package nangorblast.model.map;

import nangorblast.util.NangorBlastException;

/** F00.3 - Dilempar ketika map gagal validasi; permainan tidak boleh dimulai. */
public class InvalidMapException extends NangorBlastException {

    public InvalidMapException(String message) {
        super(message);
    }

    public InvalidMapException(String message, Throwable cause) {
        super(message, cause);
    }
}
