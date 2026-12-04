package nangorblast.view;

/** B04 - Mode permainan yang dipilih setelah Start Game: 1 pemain atau 2 pemain (co-op). */
public enum PlayerMode {
    ONE_PLAYER(1),
    TWO_PLAYER(2);

    private final int playerCount;

    PlayerMode(int playerCount) {
        this.playerCount = playerCount;
    }

    /** Jumlah pemain untuk {@code GameInitializer#setPlayerCount(int)}. */
    public int playerCount() {
        return playerCount;
    }
}
