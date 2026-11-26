package nangorblast.view.audio;

/** BX7 - Efek suara. File-nya ada di {@code resources/sounds/sfx/<nama>.wav}. */
public enum Sound {
    MENU_MOVE,
    MENU_SELECT,
    PAUSE,
    BOMB_PLACE,
    BOMB_SWITCH,
    EXPLOSION,
    EXPLOSION_BIG,
    POWER_UP,
    LIFE_UP,
    PLAYER_HURT,
    PLAYER_DIE,
    ENEMY_HIT,
    ENEMY_DEFEAT,
    BOSS_WARNING,
    BOSS_ATTACK,
    BOSS_PHASE,
    BOSS_DEFEAT,
    TIMER_TICK,
    EXIT_OPEN,
    WIN,
    LOSE,
    /** BX6 - Achievement terbuka. */
    ACHIEVEMENT;

    String resource() {
        return "/sounds/sfx/" + name().toLowerCase() + ".wav";
    }
}
