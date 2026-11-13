package nangorblast.util;

/**
 * Exception dasar untuk semua error yang bisa diantisipasi di Nangor Blast
 * (config salah, map tidak valid, dll). Turunkan exception kustom dari kelas ini.
 */
public class NangorBlastException extends Exception {

    public NangorBlastException(String message) {
        super(message);
    }

    public NangorBlastException(String message, Throwable cause) {
        super(message, cause);
    }
}
