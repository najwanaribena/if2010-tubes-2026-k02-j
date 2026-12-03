package nangorblast.model.leaderboard;

import java.util.Objects;

/**
 * BX4 - Satu entri skor pada Leaderboard mode 1 player.
 *
 * <p>Urutan peringkat: skor tertinggi terlebih dahulu; jika skor sama, hasil {@code WIN}
 * berada di atas {@code LOSE}.
 */
public record LeaderboardEntry(String playerName, int score, boolean win)
        implements Comparable<LeaderboardEntry> {

    public LeaderboardEntry {
        Objects.requireNonNull(playerName, "playerName tidak boleh null");
        if (playerName.isBlank()) {
            throw new IllegalArgumentException("playerName tidak boleh kosong");
        }
        if (score < 0) {
            throw new IllegalArgumentException("score tidak boleh negatif: " + score);
        }
    }

    @Override
    public int compareTo(LeaderboardEntry other) {
        int byScore = Integer.compare(other.score, this.score);
        if (byScore != 0) {
            return byScore;
        }
        return Boolean.compare(other.win, this.win);
    }
}
