package nangorblast.view.audio;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Semua file suara ada di classpath dan bisa dibaca dalam format {@link AudioEngine#FORMAT}. */
class AudioEngineTest {

    @Test
    void everySoundEffectLoads() throws Exception {
        for (Sound sound : Sound.values()) {
            short[] data = AudioEngine.load(sound.resource());
            assertTrue(data.length > 0, sound + " kosong");
            assertTrue(data.length < AudioEngine.SAMPLE_RATE * 10, sound + " terlalu panjang untuk efek suara");
        }
    }

    @Test
    void everyMusicTrackLoads() throws Exception {
        for (Music music : Music.values()) {
            short[] data = AudioEngine.load(music.resource());
            assertTrue(data.length > AudioEngine.SAMPLE_RATE * 5, music + " terlalu pendek untuk musik");
        }
    }
}
