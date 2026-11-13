package nangorblast.view;

import java.util.Locale;

import nangorblast.util.ConfigException;

/** Mode tampilan yang dipilih lewat config {@code ui.mode} atau argumen --cli / --gui. */
public enum UIMode {
    CLI,
    GUI;

    public static UIMode parse(String raw) throws ConfigException {
        String value = raw == null ? "" : raw.trim().toUpperCase(Locale.ROOT);
        try {
            return UIMode.valueOf(value);
        } catch (IllegalArgumentException e) {
            throw new ConfigException("ui.mode harus 'cli' atau 'gui', didapat: '" + raw + "'", e);
        }
    }
}
