package nangorblast.model.leaderboard;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import nangorblast.model.game.Difficulty;

/** Pengujian unit untuk BX4 - {@link LeaderboardStore}. */
class LeaderboardStoreTest {

    @Test
    void sortsDescendingByScoreWithWinBeforeLoseOnTie() {
        LeaderboardStore store = LeaderboardStore.inMemory();

        assertEquals(1, store.record("Budi", 800, false));
        assertEquals(1, store.record("Arya", 1500, true));
        assertEquals(2, store.record("Citra", 800, true));

        List<LeaderboardEntry> top = store.topEntries();
        assertEquals(3, top.size());
        assertEquals(new LeaderboardEntry("ARYA", 1500, true), top.get(0));
        assertEquals(new LeaderboardEntry("CITRA", 800, true), top.get(1));
        assertEquals(new LeaderboardEntry("BUDI", 800, false), top.get(2));
    }

    @Test
    void keepsOnlyTopTenAndReturnsNegativeOneWhenNotRanked() {
        LeaderboardStore store = LeaderboardStore.inMemory();
        for (int i = 1; i <= 10; i++) {
            store.record("P" + i, i * 100, true);
        }

        assertEquals(LeaderboardStore.MAX_ENTRIES, store.topEntries().size());
        assertEquals(1000, store.topEntries().get(0).score());
        assertEquals(100, store.topEntries().get(9).score());

        // Skor lebih rendah dari peringkat 10 tidak masuk leaderboard
        assertEquals(-1, store.record("LOW", 50, false));
        assertEquals(LeaderboardStore.MAX_ENTRIES, store.topEntries().size());

        // Skor tinggi baru menggeser peringkat terakhir
        assertEquals(1, store.record("CHAMP", 2500, true));
        assertEquals("CHAMP", store.topEntries().get(0).playerName());
        assertEquals(200, store.topEntries().get(9).score());
    }

    @Test
    void persistsToFileReloadsAndResets(@TempDir Path dir) {
        Path file = dir.resolve("data").resolve("leaderboard.txt");
        LeaderboardStore store = LeaderboardStore.load(file);
        store.record("Arya", 1200, true);
        store.record("Deeper", 600, false);

        LeaderboardStore reloaded = LeaderboardStore.load(file);
        assertEquals(2, reloaded.topEntries().size());
        assertEquals(new LeaderboardEntry("ARYA", 1200, true), reloaded.topEntries().get(0));
        assertEquals(new LeaderboardEntry("DEEPER", 600, false), reloaded.topEntries().get(1));

        reloaded.reset();
        assertTrue(reloaded.topEntries().isEmpty());
        assertTrue(LeaderboardStore.load(file).topEntries().isEmpty());
    }

    @Test
    void ignoresCorruptedLinesOnLoad(@TempDir Path dir) throws IOException {
        Path file = dir.resolve("leaderboard.txt");
        Files.write(file, List.of(
                "ARYA|900|WIN",
                "BARIS_RUSAK",
                "NEGATIF|-10|LOSE",
                "BUKAN_ANGKA|abc|WIN",
                "",
                "JENN|450|LOSE"
        ), StandardCharsets.UTF_8);

        LeaderboardStore store = LeaderboardStore.load(file);
        assertEquals(2, store.topEntries().size());
        assertEquals("ARYA", store.topEntries().get(0).playerName());
        assertTrue(store.topEntries().get(0).win());
        assertEquals("JENN", store.topEntries().get(1).playerName());
        assertFalse(store.topEntries().get(1).win());
    }

    @Test
    void storesDifficultyAndReadsOldLinesAsNormal(@TempDir Path dir) throws IOException {
        Path file = dir.resolve("leaderboard.txt");
        Files.write(file, List.of("LAMA|300|WIN", "ANEH|200|LOSE|SUPER"), StandardCharsets.UTF_8);

        LeaderboardStore store = LeaderboardStore.load(file);
        store.record("Arya", 900, true, Difficulty.HARD);

        List<LeaderboardEntry> top = LeaderboardStore.load(file).topEntries();
        assertEquals(new LeaderboardEntry("ARYA", 900, true, Difficulty.HARD), top.get(0));
        assertEquals(Difficulty.NORMAL, top.get(1).difficulty());
        assertEquals(Difficulty.NORMAL, top.get(2).difficulty());
    }

    @Test
    void normalizesPlayerNamesSafely() {
        assertEquals("ARYA_1", LeaderboardStore.normalizeName("  arya_1  "));
        assertEquals("PRO PLAYER", LeaderboardStore.normalizeName("pro   player|!"));
        assertEquals("ABCDEFGHIJKL", LeaderboardStore.normalizeName("abcdefghijklmnopqrstuvwxyz"));
        assertEquals("PLAYER", LeaderboardStore.normalizeName("   "));
        assertEquals("PLAYER", LeaderboardStore.normalizeName(null));
    }
}
