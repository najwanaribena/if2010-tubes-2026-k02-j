package nangorblast.view.audio;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * BX7 - Mixer perangkat lunak: menjumlahkan efek suara yang sedang berbunyi dan musik latar
 * menjadi satu aliran sample.
 *
 * <p>Semua suara dikeluarkan lewat satu output line, sehingga jumlah suara yang berbunyi
 * bersamaan tidak dibatasi oleh perangkat audio. Class ini tidak thread-safe; hanya dipakai
 * oleh thread audio milik {@link AudioEngine}.
 */
final class VoiceMixer {

    static final float SFX_GAIN = 0.7f;
    static final float MUSIC_GAIN = 0.35f;
    /** Maksimal efek suara yang berbunyi bersamaan; suara paling lama dibuang lebih dulu. */
    static final int MAX_VOICES = 12;
    /** Maksimal satu efek suara yang sama berbunyi bersamaan (mis. chain reaction). */
    static final int MAX_SAME_SOUND = 3;
    /** Efek suara yang sama tidak diputar ulang lebih cepat dari jeda ini (dalam frame). */
    static final int MIN_GAP_FRAMES = AudioEngine.SAMPLE_RATE / 25;
    /** Lama fade in/out musik saat berganti lagu (dalam frame). */
    static final int FADE_FRAMES = AudioEngine.SAMPLE_RATE / 5;

    private static final class Voice {
        final Sound sound;
        final short[] data;
        final long startFrame;
        int position;

        Voice(Sound sound, short[] data, long startFrame) {
            this.sound = sound;
            this.data = data;
            this.startFrame = startFrame;
        }
    }

    private static final class Track {
        final Music music;
        final short[] data;
        int position;
        float gain;
        float target = 1f;
        boolean paused;

        Track(Music music, short[] data) {
            this.music = music;
            this.data = data;
        }
    }

    private final List<Voice> voices = new ArrayList<>();
    private final List<Track> fadingOut = new ArrayList<>();
    private Track music;
    private boolean muted;
    private long frame;

    void play(Sound sound, short[] data) {
        if (muted || data.length == 0) {
            return;
        }
        int same = 0;
        Voice oldestSame = null;
        for (Voice voice : voices) {
            if (voice.sound == sound) {
                if (frame - voice.startFrame < MIN_GAP_FRAMES) {
                    return;
                }
                same++;
                if (oldestSame == null) {
                    oldestSame = voice;
                }
            }
        }
        if (same >= MAX_SAME_SOUND) {
            voices.remove(oldestSame);
        }
        if (voices.size() >= MAX_VOICES) {
            voices.remove(0);
        }
        voices.add(new Voice(sound, data, frame));
    }

    void playMusic(Music id, short[] data) {
        if (music != null && music.music == id) {
            music.paused = false;
            music.target = 1f;
            return;
        }
        fadeOutCurrent();
        if (data.length > 0) {
            music = new Track(id, data);
        }
    }

    void pauseMusic() {
        if (music != null) {
            music.paused = true;
        }
    }

    void stopMusic() {
        fadeOutCurrent();
    }

    /** Lagu yang sedang dijeda langsung dihentikan; lagu yang sedang berbunyi di-fade out. */
    private void fadeOutCurrent() {
        if (music != null && !music.paused) {
            music.target = 0f;
            fadingOut.add(music);
        }
        music = null;
    }

    void setMuted(boolean muted) {
        this.muted = muted;
        if (muted) {
            voices.clear();
        }
    }

    Music currentMusic() {
        return music == null ? null : music.music;
    }

    int activeVoices() {
        return voices.size();
    }

    /** Mengisi {@code out[0..frames)} dengan hasil mix berikutnya. */
    void render(short[] out, int frames) {
        for (int i = 0; i < frames; i++) {
            float sum = 0f;
            for (Iterator<Voice> it = voices.iterator(); it.hasNext(); ) {
                Voice voice = it.next();
                sum += voice.data[voice.position++] * SFX_GAIN;
                if (voice.position >= voice.data.length) {
                    it.remove();
                }
            }
            if (music != null) {
                sum += nextSample(music);
            }
            for (Iterator<Track> it = fadingOut.iterator(); it.hasNext(); ) {
                Track track = it.next();
                sum += nextSample(track);
                if (track.gain <= 0f) {
                    it.remove();
                }
            }
            int value = muted ? 0 : Math.round(sum);
            out[i] = (short) Math.max(Short.MIN_VALUE, Math.min(Short.MAX_VALUE, value));
            frame++;
        }
    }

    private static float nextSample(Track track) {
        if (track.paused) {
            return 0f;
        }
        float step = 1f / FADE_FRAMES;
        if (track.gain < track.target) {
            track.gain = Math.min(track.target, track.gain + step);
        } else if (track.gain > track.target) {
            track.gain = Math.max(track.target, track.gain - step);
        }
        float sample = track.data[track.position] * track.gain * MUSIC_GAIN;
        track.position = (track.position + 1) % track.data.length;
        return sample;
    }
}
