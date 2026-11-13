package nangorblast.model.game;

/** F09.2 - Kondisi permainan. */
public enum GameState {
    MENU,
    PLAYING,
    PAUSED,
    WIN,
    LOSE;

    public boolean isGameOver() {
        return this == WIN || this == LOSE;
    }
}
