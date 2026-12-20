package quoridian.ai;

import quoridian.engine.model.BoardState;

/** Scores a position from one player's point of view (higher = better for that player). */
public interface Evaluator {

    /** Score of a proven win. Terminal scores are WIN + remaining depth (faster win = better). */
    double WIN = 100_000;

    /** Score of "side to move is one step from the goal" - almost surely a win, not yet terminal. */
    double IMMINENT = 50_000;

    /**
     * @param state position
     * @param me    player index (0 = P1, 1 = P2) whose point of view is used
     */
    double evaluate(BoardState state, int me);
}
