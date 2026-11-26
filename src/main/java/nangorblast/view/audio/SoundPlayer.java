package nangorblast.view.audio;

/**
 * BX7 - Pemutar efek suara dan musik.
 *
 * <p>Semua method tidak blocking dan aman dipanggil dari thread mana pun, termasuk dari
 * listener event yang berjalan sambil memegang lock GameContext.
 */
public interface SoundPlayer extends AutoCloseable {

    /** Pemutar tanpa suara, dipakai jika perangkat audio tidak tersedia. */
    SoundPlayer SILENT = new SoundPlayer() {
        @Override
        public void play(Sound sound) {
        }

        @Override
        public void playMusic(Music music) {
        }

        @Override
        public void pauseMusic() {
        }

        @Override
        public void stopMusic() {
        }

        @Override
        public boolean toggleMute() {
            return false;
        }

        @Override
        public boolean isMuted() {
            return false;
        }
    };

    void play(Sound sound);

    /** Memutar {@code music} berulang. Jika lagu yang sama sedang dijeda, lagu dilanjutkan. */
    void playMusic(Music music);

    /** Menjeda musik; {@link #playMusic(Music)} dengan lagu yang sama melanjutkannya. */
    void pauseMusic();

    void stopMusic();

    /** @return true jika suara sekarang dimatikan */
    boolean toggleMute();

    boolean isMuted();

    @Override
    default void close() {
        // default: tidak ada resource
    }
}
