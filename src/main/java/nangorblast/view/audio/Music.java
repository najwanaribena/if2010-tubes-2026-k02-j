package nangorblast.view.audio;

/** BX7 - Musik latar yang diputar berulang. File-nya ada di {@code resources/sounds/music/<nama>.wav}. */
public enum Music {
    MENU,
    GAME;

    String resource() {
        return "/sounds/music/" + name().toLowerCase() + ".wav";
    }
}
