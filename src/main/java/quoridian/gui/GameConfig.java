package quoridian.gui;

import quoridian.ai.AILevel;

/**
 * (Dev C) The options chosen in the main menu.
 *
 * @param mode        Human vs Human or Human vs Computer
 * @param level       AI difficulty (ignored in Human vs Human)
 * @param humanPlayer index of the human in Human vs Computer: 0 = P1 (moves first, bottom),
 *                    1 = P2 (moves second, top)
 */
public record GameConfig(Mode mode, AILevel level, int humanPlayer) {

    /** The two game modes required by the project spec. */
    public enum Mode {
        HUMAN_VS_HUMAN,
        HUMAN_VS_COMPUTER
    }

    public static GameConfig humanVsHuman() {
        return new GameConfig(Mode.HUMAN_VS_HUMAN, AILevel.EASY, 0);
    }

    public static GameConfig humanVsComputer(AILevel level, int humanPlayer) {
        return new GameConfig(Mode.HUMAN_VS_COMPUTER, level, humanPlayer);
    }

    public boolean vsComputer() {
        return mode == Mode.HUMAN_VS_COMPUTER;
    }

    /** Index (0/1) of the computer player; only meaningful when {@link #vsComputer()}. */
    public int aiPlayer() {
        return 1 - humanPlayer;
    }
}
