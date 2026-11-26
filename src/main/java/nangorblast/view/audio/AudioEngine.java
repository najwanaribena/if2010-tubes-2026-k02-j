package nangorblast.view.audio;

import java.io.BufferedInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.EnumMap;
import java.util.Map;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.function.Consumer;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.LineUnavailableException;
import javax.sound.sampled.SourceDataLine;
import javax.sound.sampled.UnsupportedAudioFileException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * BX7 - Pemutar suara berbasis Java Sound.
 *
 * <p>Seluruh file WAV dimuat sekali saat start. Thread {@code audio} terus mengisi satu
 * {@link SourceDataLine} dengan hasil {@link VoiceMixer}. Method publik hanya memasukkan
 * perintah ke antrean, jadi tidak pernah blocking.
 *
 * <p>Jika perangkat audio tidak tersedia, {@link #open()} mengembalikan {@link SoundPlayer#SILENT}
 * dan permainan tetap berjalan tanpa suara. Audio juga bisa dimatikan sepenuhnya dengan
 * {@code -Dnangorblast.audio=off}.
 */
public final class AudioEngine implements SoundPlayer {

    static final int SAMPLE_RATE = 22050;
    /** Format semua file WAV: PCM 16-bit signed little-endian, mono, 22050 Hz. */
    public static final AudioFormat FORMAT = new AudioFormat(SAMPLE_RATE, 16, 1, true, false);

    private static final Logger log = LoggerFactory.getLogger(AudioEngine.class);
    private static final int CHUNK_FRAMES = 512;
    private static final int LINE_BUFFER_CHUNKS = 4;

    private final Map<Sound, short[]> sounds;
    private final Map<Music, short[]> tracks;
    private final SourceDataLine line;
    private final VoiceMixer mixer = new VoiceMixer();
    private final Queue<Consumer<VoiceMixer>> pending = new ConcurrentLinkedQueue<>();
    private final Thread thread;
    private volatile boolean running = true;
    private volatile boolean muted;

    private AudioEngine(Map<Sound, short[]> sounds, Map<Music, short[]> tracks, SourceDataLine line) {
        this.sounds = sounds;
        this.tracks = tracks;
        this.line = line;
        this.thread = new Thread(this::run, "audio");
        thread.setDaemon(true);
    }

    /** Membuka perangkat audio; mengembalikan {@link SoundPlayer#SILENT} jika gagal. */
    public static SoundPlayer open() {
        if ("off".equalsIgnoreCase(System.getProperty("nangorblast.audio"))) {
            log.info("Audio dimatikan lewat -Dnangorblast.audio=off");
            return SILENT;
        }
        Map<Sound, short[]> sounds = new EnumMap<>(Sound.class);
        for (Sound sound : Sound.values()) {
            loadInto(sounds, sound, sound.resource());
        }
        Map<Music, short[]> tracks = new EnumMap<>(Music.class);
        for (Music music : Music.values()) {
            loadInto(tracks, music, music.resource());
        }
        try {
            SourceDataLine line = AudioSystem.getSourceDataLine(FORMAT);
            line.open(FORMAT, CHUNK_FRAMES * FORMAT.getFrameSize() * LINE_BUFFER_CHUNKS);
            line.start();
            AudioEngine engine = new AudioEngine(sounds, tracks, line);
            engine.thread.start();
            log.info("Audio siap: {} efek suara, {} musik", sounds.size(), tracks.size());
            return engine;
        } catch (LineUnavailableException | IllegalArgumentException | SecurityException e) {
            log.warn("Perangkat audio tidak tersedia, permainan berjalan tanpa suara: {}", e.toString());
            return SILENT;
        }
    }

    private static <K> void loadInto(Map<K, short[]> target, K key, String resource) {
        try {
            target.put(key, load(resource));
        } catch (IOException | UnsupportedAudioFileException | IllegalArgumentException e) {
            log.warn("Gagal memuat {}: {}", resource, e.toString());
        }
    }

    /** Membaca WAV dari classpath dan mengubahnya ke {@link #FORMAT}. */
    static short[] load(String resource) throws IOException, UnsupportedAudioFileException {
        InputStream raw = AudioEngine.class.getResourceAsStream(resource);
        if (raw == null) {
            throw new IOException("file tidak ditemukan");
        }
        try (AudioInputStream source = AudioSystem.getAudioInputStream(new BufferedInputStream(raw));
             AudioInputStream pcm = source.getFormat().matches(FORMAT)
                     ? source : AudioSystem.getAudioInputStream(FORMAT, source)) {
            byte[] bytes = pcm.readAllBytes();
            short[] samples = new short[bytes.length / 2];
            ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer().get(samples);
            return samples;
        }
    }

    // ---- SoundPlayer ----

    @Override
    public void play(Sound sound) {
        short[] data = sounds.get(sound);
        if (data != null && !muted) {
            pending.add(m -> m.play(sound, data));
        }
    }

    @Override
    public void playMusic(Music music) {
        short[] data = tracks.get(music);
        if (data != null) {
            pending.add(m -> m.playMusic(music, data));
        }
    }

    @Override
    public void pauseMusic() {
        pending.add(VoiceMixer::pauseMusic);
    }

    @Override
    public void stopMusic() {
        pending.add(VoiceMixer::stopMusic);
    }

    @Override
    public boolean toggleMute() {
        boolean now = !muted;
        muted = now;
        pending.add(m -> m.setMuted(now));
        log.info("Suara {}", now ? "dimatikan" : "dinyalakan");
        return now;
    }

    @Override
    public boolean isMuted() {
        return muted;
    }

    @Override
    public void close() {
        running = false;
        thread.interrupt();
        try {
            thread.join(500);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        line.stop();
        line.close();
    }

    // ---- thread audio ----

    private void run() {
        short[] samples = new short[CHUNK_FRAMES];
        byte[] bytes = new byte[CHUNK_FRAMES * 2];
        ByteBuffer buffer = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN);
        while (running) {
            try {
                for (Consumer<VoiceMixer> command; (command = pending.poll()) != null; ) {
                    command.accept(mixer);
                }
                mixer.render(samples, CHUNK_FRAMES);
                buffer.clear();
                buffer.asShortBuffer().put(samples);
                // write() menunggu sampai ada ruang di buffer line, jadi loop ini mengikuti laju audio
                line.write(bytes, 0, bytes.length);
            } catch (RuntimeException e) {
                log.error("Error di thread audio, suara dihentikan", e);
                return;
            }
        }
    }
}
