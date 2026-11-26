package nangorblast.model.achievement;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import nangorblast.model.powerup.PowerUpType;

/** BX6 - Progres achievement tersimpan ke file dan dimuat lagi saat game dibuka. */
class AchievementStoreTest {

    @TempDir
    Path dir;

    @Test
    void progressSurvivesRestartOfTheGame() {
        Path file = dir.resolve("data").resolve("achievements.properties");
        try (AchievementStore store = AchievementStore.load(file)) {
            assertTrue(store.unlock(Achievement.DRAGON_SLAYER));
            store.recordBombPlaced();
            store.recordBombPlaced();
            store.recordPowerUp(PowerUpType.HEART);
        }
        assertTrue(Files.exists(file));

        try (AchievementStore reopened = AchievementStore.load(file)) {
            AchievementStore.Snapshot progress = reopened.snapshot();
            assertEquals(Set.of(Achievement.DRAGON_SLAYER), progress.unlocked());
            assertEquals(2, progress.bombsPlaced());
            assertEquals(Set.of(PowerUpType.HEART), progress.powerUpsCollected());
            assertFalse(reopened.unlock(Achievement.DRAGON_SLAYER), "achievement hanya terbuka sekali");
        }
    }

    @Test
    void resetClearsFile() {
        Path file = dir.resolve("achievements.properties");
        try (AchievementStore store = AchievementStore.load(file)) {
            store.unlock(Achievement.OOPS);
            store.recordBombPlaced();
            store.reset();
        }
        try (AchievementStore reopened = AchievementStore.load(file)) {
            AchievementStore.Snapshot progress = reopened.snapshot();
            assertTrue(progress.unlocked().isEmpty());
            assertEquals(0, progress.bombsPlaced());
        }
    }

    @Test
    void unknownNamesAreSkipped() throws IOException {
        Path file = dir.resolve("achievements.properties");
        Files.writeString(file, "unlocked=OOPS,ACHIEVEMENT_LAMA\nbombs.placed=7\npowerups.collected=HEART,X\n");
        try (AchievementStore store = AchievementStore.load(file)) {
            AchievementStore.Snapshot progress = store.snapshot();
            assertEquals(Set.of(Achievement.OOPS), progress.unlocked());
            assertEquals(7, progress.bombsPlaced());
            assertEquals(Set.of(PowerUpType.HEART), progress.powerUpsCollected());
        }
    }

    @Test
    void brokenFileStartsEmptyInsteadOfCrashing() throws IOException {
        Path file = dir.resolve("achievements.properties");
        Files.writeString(file, "unlocked=OOPS\nbombs.placed=banyak\n");
        try (AchievementStore store = AchievementStore.load(file)) {
            assertTrue(store.snapshot().unlocked().isEmpty());
            assertEquals(0, store.snapshot().bombsPlaced());
        }
    }
}
