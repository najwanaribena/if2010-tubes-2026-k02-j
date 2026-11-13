package nangorblast.view;

/**
 * Command beserta player yang mengirimnya (1 atau 2, persiapan B04 Local Multiplayer).
 */
public record PlayerCommand(int playerId, Command command) {
}
