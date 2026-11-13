package nangorblast.util;

/** Dilempar ketika file konfigurasi tidak ditemukan atau isinya tidak valid. */
public class ConfigException extends NangorBlastException {

    public ConfigException(String message) {
        super(message);
    }

    public ConfigException(String message, Throwable cause) {
        super(message, cause);
    }
}
