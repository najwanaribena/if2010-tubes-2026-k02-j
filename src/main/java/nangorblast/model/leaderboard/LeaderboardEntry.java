package nangorblast.model.leaderboard;

import java.util.Objects;

import nangorblast.model.game.Difficulty;

/**
 * BX4 - Satu entri skor pada Leaderboard mode 1 player.
 *
 * <p>Urutan peringkat: skor tertinggi terlebih dahulu; jika skor sama, hasil {@code WIN}
 * berada di atas {@code LOSE}.
 * Tingkat kesulitan (BX2) ikut dicatat supaya skor EASY dan HARD bisa dibedakan.
 */
public record LeaderboardEntry(String playerName, int score, boolean win, Difficulty difficulty)
        implements Comparable<LeaderboardEntry> {

    public LeaderboardEntry {
        if (difficulty == null) {
            difficulty = Difficulty.defaultDifficulty();
        }
        Objects.requireNonNull(playerName, "playerName tidak boleh null");
        if (playerName.isBlank()) {
            throw new IllegalArgumentException("playerName tidak boleh kosong");
        }
        if (score < 0) {
            throw new IllegalArgumentException("score tidak boleh negatif: " + score);
        }
    }

    /** Entri pada tingkat kesulitan bawaan (NORMAL). */
    public LeaderboardEntry(String playerName, int score, boolean win) {
        this(playerName, score, win, Difficulty.defaultDifficulty());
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
