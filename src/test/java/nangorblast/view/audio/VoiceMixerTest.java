package nangorblast.view.audio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;

import org.junit.jupiter.api.Test;

class VoiceMixerTest {

    private final VoiceMixer mixer = new VoiceMixer();

    private static short[] constant(int value, int length) {
        short[] data = new short[length];
        Arrays.fill(data, (short) value);
        return data;
    }

    private short[] render(int frames) {
        short[] out = new short[frames];
        mixer.render(out, frames);
        return out;
    }

    @Test
    void soundIsMixedWithGainAndRemovedWhenFinished() {
        mixer.play(Sound.BOMB_PLACE, constant(1000, 4));
        short[] out = render(6);
        assertEquals(Math.round(1000 * VoiceMixer.SFX_GAIN), out[0]);
        assertEquals(Math.round(1000 * VoiceMixer.SFX_GAIN), out[3]);
        assertEquals(0, out[4]);
        assertEquals(0, mixer.activeVoices());
    }

    @Test
    void overlappingSoundsAreSummedAndClipped() {
        mixer.play(Sound.EXPLOSION, constant(30000, 10));
        mixer.play(Sound.BOMB_PLACE, constant(30000, 10));
        assertEquals(Short.MAX_VALUE, render(1)[0]);
    }

    @Test
    void sameSoundIsIgnoredWithinMinimumGap() {
        short[] data = constant(100, VoiceMixer.MIN_GAP_FRAMES * 10);
        mixer.play(Sound.EXPLOSION, data);
        mixer.play(Sound.EXPLOSION, data);
        assertEquals(1, mixer.activeVoices());

        render(VoiceMixer.MIN_GAP_FRAMES);
        mixer.play(Sound.EXPLOSION, data);
        assertEquals(2, mixer.activeVoices());
    }

    @Test
    void sameSoundIsLimitedAndOldestIsReplaced() {
        short[] data = constant(100, VoiceMixer.MIN_GAP_FRAMES * 20);
        for (int i = 0; i < VoiceMixer.MAX_SAME_SOUND + 2; i++) {
            mixer.play(Sound.EXPLOSION, data);
            render(VoiceMixer.MIN_GAP_FRAMES);
        }
        assertEquals(VoiceMixer.MAX_SAME_SOUND, mixer.activeVoices());
    }

    @Test
    void totalVoicesAreLimited() {
        short[] data = constant(1, 1000);
        for (Sound sound : Sound.values()) {
            mixer.play(sound, data);
        }
        assertEquals(Math.min(Sound.values().length, VoiceMixer.MAX_VOICES), mixer.activeVoices());
    }

    @Test
    void muteSilencesOutputAndIgnoresNewSounds() {
        mixer.playMusic(Music.GAME, constant(1000, 100));
        mixer.play(Sound.EXPLOSION, constant(1000, 100));
        mixer.setMuted(true);
        mixer.play(Sound.BOMB_PLACE, constant(1000, 100));
        assertEquals(0, mixer.activeVoices());
        assertTrue(Arrays.equals(new short[50], render(50)));

        mixer.setMuted(false);
        render(VoiceMixer.FADE_FRAMES);
        assertTrue(render(1)[0] > 0, "musik tetap berjalan setelah unmute");
    }

    @Test
    void musicFadesInAndLoops() {
        short[] track = constant(1000, 7);
        mixer.playMusic(Music.MENU, track);
        short[] out = render(VoiceMixer.FADE_FRAMES + 20);
        assertTrue(out[0] < out[VoiceMixer.FADE_FRAMES / 2], "fade in");
        int full = Math.round(1000 * VoiceMixer.MUSIC_GAIN);
        assertEquals(full, out[VoiceMixer.FADE_FRAMES + 19]);
        assertEquals(Music.MENU, mixer.currentMusic());
    }

    @Test
    void pausedMusicResumesFromSamePosition() {
        short[] ramp = new short[VoiceMixer.FADE_FRAMES * 4];
        for (int i = 0; i < ramp.length; i++) {
            ramp[i] = (short) i;
        }
        mixer.playMusic(Music.GAME, ramp);
        render(VoiceMixer.FADE_FRAMES + 10);
        mixer.pauseMusic();
        assertTrue(Arrays.equals(new short[30], render(30)));

        mixer.playMusic(Music.GAME, ramp);
        short next = render(1)[0];
        int expected = Math.round((VoiceMixer.FADE_FRAMES + 10) * VoiceMixer.MUSIC_GAIN);
        assertEquals(expected, next, "lanjut dari sample ke-" + (VoiceMixer.FADE_FRAMES + 10));
    }

    @Test
    void switchingMusicFadesOutOldTrack() {
        mixer.playMusic(Music.MENU, constant(1000, 100));
        render(VoiceMixer.FADE_FRAMES);
        mixer.playMusic(Music.GAME, constant(-1000, 100));
        assertEquals(Music.GAME, mixer.currentMusic());
        render(VoiceMixer.FADE_FRAMES + 1);
        int full = Math.round(-1000 * VoiceMixer.MUSIC_GAIN);
        assertEquals(full, render(1)[0], "lagu lama sudah selesai fade out");
    }

    @Test
    void stoppingPausedMusicIsImmediate() {
        mixer.playMusic(Music.GAME, constant(1000, 100));
        render(VoiceMixer.FADE_FRAMES);
        mixer.pauseMusic();
        mixer.stopMusic();
        assertNull(mixer.currentMusic());
        assertTrue(Arrays.equals(new short[10], render(10)));
    }
}
